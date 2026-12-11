package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.BundledQuranRepository
import com.example.data.local.CachedReciterEntity
import com.example.data.local.ReciterCacheDao
import com.example.model.RecitationSource
import com.example.model.Reciter
import com.example.model.SurahTiming
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class ReciterCatalogRepository(
  private val context: Context,
  private val mp3QuranApi: Mp3QuranApi,
  private val quranComApi: QuranComApi,
  private val reciterCacheDao: ReciterCacheDao,
  private val bundledQuranRepository: BundledQuranRepository,
) {

  fun observeReciters(): Flow<List<Reciter>> =
    reciterCacheDao.observeAll().map { cached ->
      val bundled =
        BundledQuranRepository.bundledReciter(
          displayName = context.getString(R.string.reciter_alghamdi_name),
          riwayah = context.getString(R.string.reciter_alghamdi_riwayah),
        )
      listOf(bundled) + cached.map { it.toDomain() }
    }

  suspend fun getReciterById(id: String): Reciter? {
    if (id == BundledQuranRepository.ALGHAMDI_ID) {
      return BundledQuranRepository.bundledReciter(
        displayName = context.getString(R.string.reciter_alghamdi_name),
        riwayah = context.getString(R.string.reciter_alghamdi_riwayah),
      )
    }
    return reciterCacheDao.getById(id)?.toDomain()
  }

  suspend fun refreshCatalog(languageTag: String): Result<Unit> = runCatching {
    val mp3Lang = mapToMp3QuranLanguage(languageTag)
    val qcomLang = if (languageTag == "in") "id" else languageTag

    coroutineScope {
      val mp3RecitersDeferred = async {
        runCatching { mp3QuranApi.getReciters(mp3Lang) }.getOrNull()
      }
      val mp3TimingReadsDeferred = async {
        runCatching { mp3QuranApi.getTimingReads() }.getOrElse { emptyList() }
      }
      val quranComDeferred = async {
        runCatching { quranComApi.getChapterReciters(qcomLang) }.getOrNull()
      }

      val mp3Res = mp3RecitersDeferred.await()
      val timingReads = mp3TimingReadsDeferred.await()
      val qcomRes = quranComDeferred.await()

      if (mp3Res == null && qcomRes == null) {
        error("Failed to fetch reciters from trusted sources")
      }

      val timingReadByFolder = HashMap<String, Int>()
      timingReads.forEach { read ->
        val folder = read.folderUrl?.trimEnd('/')?.lowercase()
        if (!folder.isNullOrBlank()) {
          timingReadByFolder[folder] = read.id
        }
      }

      val now = System.currentTimeMillis()
      val entities = mutableListOf<CachedReciterEntity>()

      mp3Res?.reciters?.forEach { reciterDto ->
        reciterDto.moshaf.forEach { moshaf ->
          val normalizedServer = moshaf.server.trimEnd('/').lowercase()
          val readId = timingReadByFolder[normalizedServer]
          val surahIds = moshaf.surahList.split(",").mapNotNull { it.trim().toIntOrNull() }
          if (surahIds.isNotEmpty()) {
            entities.add(
              CachedReciterEntity(
                id = "mp3quran_${reciterDto.id}_${moshaf.id}",
                remoteId = reciterDto.id,
                name = reciterDto.name,
                riwayah = moshaf.name,
                sourceKey = RecitationSource.MP3QURAN.key,
                serverUrl = moshaf.server,
                surahIdsCsv = surahIds.joinToString(","),
                supportsAyahSync = readId != null,
                timingReadId = readId,
                cachedAtMillis = now,
              )
            )
          }
        }
      }

      val all114Csv = (1..114).joinToString(",")
      qcomRes?.reciters?.forEach { dto ->
        val display = dto.translatedName?.name?.takeIf { it.isNotBlank() } ?: dto.name
        val stylePart = listOfNotNull(dto.qirat?.name, dto.style?.name).joinToString(" • ")
        entities.add(
          CachedReciterEntity(
            id = "qurancom_${dto.id}",
            remoteId = dto.id,
            name = display,
            riwayah = stylePart.ifBlank { "Hafs" },
            sourceKey = RecitationSource.QURAN_COM.key,
            serverUrl = "https://api.quran.com/api/v4/chapter_recitations/${dto.id}/",
            surahIdsCsv = all114Csv,
            supportsAyahSync = true,
            timingReadId = dto.id,
            cachedAtMillis = now,
          )
        )
      }

      if (entities.isNotEmpty()) {
        reciterCacheDao.upsertAll(entities)
      }
    }
  }

  suspend fun resolveAudioAndTiming(
    reciter: Reciter,
    surahId: Int,
    localAudioPath: String?,
    localTimingPath: String?,
  ): Pair<String?, SurahTiming?> =
    withContext(Dispatchers.IO) {
      if (reciter.isBundled) {
        val timing = bundledQuranRepository.getBundledTimingForSurah(surahId)
        val padded = surahId.toString().padStart(3, '0')
        val assetPath = "audio/$padded.amr"
        val hasBundledAsset =
          runCatching { context.assets.openFd(assetPath).close(); true }.getOrDefault(false)
        val uri =
          if (hasBundledAsset) "asset:///$assetPath"
          else "https://raw.githubusercontent.com/tareqalrawdhi-pixel/sawtiyat-alghamdi/main/$assetPath"
        return@withContext uri to timing
      }

      // Check local downloaded file first
      val localAudioUri =
        localAudioPath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0 }?.toURI()?.toString()
      val localTiming = localTimingPath?.let { parseTimingFile(File(it), surahId) }

      if (localAudioUri != null) {
        if (localTiming != null || !reciter.supportsAyahSync) {
          return@withContext localAudioUri to localTiming
        }
      }

      // Otherwise resolve from trusted remote APIs
      when (reciter.source) {
        RecitationSource.MP3QURAN -> {
          val audioUri = localAudioUri ?: reciter.buildAudioUrl(surahId)
          val timing =
            localTiming
              ?: reciter.timingReadId?.let { readId ->
                runCatching {
                  val list = mp3QuranApi.getAyahTimings(surah = surahId, readId = readId)
                  val filtered = list.filter { it.ayah > 0 }.sortedBy { it.ayah }
                  if (filtered.isEmpty()) null
                  else
                    SurahTiming(
                      surahId = surahId,
                      durationMs = filtered.last().endTime,
                      startsMs = filtered.map { it.startTime },
                      endsMs = filtered.map { it.endTime },
                    )
                }
                  .getOrNull()
              }
          audioUri to timing
        }
        RecitationSource.QURAN_COM -> {
          val fetched =
            runCatching {
              quranComApi.getChapterRecitation(reciterId = reciter.remoteId, chapterNumber = surahId, segments = true)
            }
              .getOrNull()
              ?.audioFile
          val audioUri = localAudioUri ?: fetched?.audioUrl?.takeIf { it.isNotBlank() }
          val timing =
            localTiming
              ?: fetched?.timestamps?.takeIf { it.isNotEmpty() }?.let { tsList ->
                val sorted =
                  tsList.sortedBy { it.verseKey.substringAfter(":").toIntOrNull() ?: 0 }
                SurahTiming(
                  surahId = surahId,
                  durationMs = sorted.last().timestampTo,
                  startsMs = sorted.map { it.timestampFrom },
                  endsMs = sorted.map { it.timestampTo },
                )
              }
          audioUri to timing
        }
        RecitationSource.BUNDLED_ALGHAMDI -> reciter.buildAudioUrl(surahId) to null
      }
    }

  private fun parseTimingFile(file: File, surahId: Int): SurahTiming? {
    if (!file.exists()) return null
    return runCatching {
      val root = JSONObject(file.readText())
      val startsArr = root.getJSONArray("startsMs")
      val endsArr = root.getJSONArray("endsMs")
      val starts = List(startsArr.length()) { startsArr.getLong(it) }
      val ends = List(endsArr.length()) { endsArr.getLong(it) }
      SurahTiming(
        surahId = surahId,
        durationMs = root.optLong("durationMs", ends.lastOrNull() ?: 0L),
        startsMs = starts,
        endsMs = ends,
      )
    }
      .getOrNull()
  }

  fun serializeTiming(timing: SurahTiming): String {
    val root = JSONObject()
    root.put("surahId", timing.surahId)
    root.put("durationMs", timing.durationMs)
    root.put("startsMs", JSONArray(timing.startsMs))
    root.put("endsMs", JSONArray(timing.endsMs))
    return root.toString()
  }

  private fun mapToMp3QuranLanguage(tag: String): String =
    when (tag) {
      "ar" -> "ar"
      "en" -> "eng"
      "fr" -> "fr"
      "es" -> "es"
      "de" -> "de"
      "tr" -> "tr"
      "in", "id" -> "id"
      "ur" -> "ur"
      "bn" -> "bn"
      "ms" -> "ms"
      else -> "eng"
    }

  private fun CachedReciterEntity.toDomain(): Reciter =
    Reciter(
      id = id,
      remoteId = remoteId,
      name = name,
      riwayah = riwayah,
      source = RecitationSource.fromKey(sourceKey),
      serverUrl = serverUrl,
      surahIds = surahIdsCsv.split(",").mapNotNull { it.trim().toIntOrNull() },
      supportsAyahSync = supportsAyahSync,
      timingReadId = timingReadId,
    )
}
