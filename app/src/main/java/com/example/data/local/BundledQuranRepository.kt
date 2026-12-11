package com.example.data.local

import android.content.Context
import com.example.model.Ayah
import com.example.model.RecitationSource
import com.example.model.Reciter
import com.example.model.Surah
import com.example.model.SurahTiming
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject

class BundledQuranRepository(private val context: Context) {

  private val mutex = Mutex()
  @Volatile private var cachedSurahs: List<Surah>? = null
  @Volatile private var cachedTimings: Map<Int, SurahTiming>? = null

  companion object {
    const val ALGHAMDI_ID = "bundled_saad_alghamdi"

    fun bundledReciter(displayName: String, riwayah: String): Reciter =
      Reciter(
        id = ALGHAMDI_ID,
        remoteId = 30,
        name = displayName,
        riwayah = riwayah,
        source = RecitationSource.BUNDLED_ALGHAMDI,
        serverUrl = "asset:///audio/",
        surahIds = (1..114).toList(),
        supportsAyahSync = true,
        timingReadId = 30,
      )
  }

  suspend fun getSurahs(): List<Surah> {
    cachedSurahs?.let { return it }
    return mutex.withLock {
      cachedSurahs?.let { return@withLock it }
      withContext(Dispatchers.IO) {
        val raw = context.assets.open("quran_data.json").bufferedReader().use { it.readText() }
        val root = JSONObject(raw)
        val arr = root.getJSONArray("surahs")
        val list = ArrayList<Surah>(arr.length())
        for (i in 0 until arr.length()) {
          val obj = arr.getJSONObject(i)
          val ayahsArr = obj.getJSONArray("ayahs")
          val ayahs = ArrayList<Ayah>(ayahsArr.length())
          for (j in 0 until ayahsArr.length()) {
            val aObj = ayahsArr.getJSONObject(j)
            ayahs.add(Ayah(numberInSurah = aObj.getInt("a"), textUthmani = aObj.getString("t")))
          }
          list.add(
            Surah(
              id = obj.getInt("id"),
              nameAr = obj.getString("nameAr"),
              nameSimple = obj.getString("nameSimple"),
              nameEnTrans = obj.getString("nameEnTrans"),
              place = obj.getString("place"),
              bismillahPre = obj.getBoolean("bismillahPre"),
              versesCount = obj.getInt("versesCount"),
              ayahs = ayahs,
            )
          )
        }
        cachedSurahs = list
        list
      }
    }
  }

  suspend fun getSurah(surahId: Int): Surah? = getSurahs().firstOrNull { it.id == surahId }

  suspend fun getBundledTimings(): Map<Int, SurahTiming> {
    cachedTimings?.let { return it }
    return mutex.withLock {
      cachedTimings?.let { return@withLock it }
      withContext(Dispatchers.IO) {
        val raw =
          context.assets.open("verified_ayah_timings.json").bufferedReader().use { it.readText() }
        val root = JSONObject(raw)
        val surahsObj = root.getJSONObject("surahs")
        val map = HashMap<Int, SurahTiming>(114)
        val keys = surahsObj.keys()
        while (keys.hasNext()) {
          val key = keys.next()
          val surahId = key.toIntOrNull() ?: continue
          val entry = surahsObj.getJSONObject(key)
          val durationMs = entry.getLong("duration_ms")
          val startsArr = entry.getJSONArray("starts_ms")
          val starts = ArrayList<Long>(startsArr.length())
          for (i in 0 until startsArr.length()) {
            starts.add(startsArr.getLong(i))
          }
          val ends =
            starts.mapIndexed { idx, _ ->
              if (idx < starts.lastIndex) starts[idx + 1] else durationMs
            }
          map[surahId] =
            SurahTiming(
              surahId = surahId,
              durationMs = durationMs,
              startsMs = starts,
              endsMs = ends,
            )
        }
        cachedTimings = map
        map
      }
    }
  }

  suspend fun getBundledTimingForSurah(surahId: Int): SurahTiming? = getBundledTimings()[surahId]
}
