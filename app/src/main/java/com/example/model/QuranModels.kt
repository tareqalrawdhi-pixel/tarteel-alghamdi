package com.example.model

enum class AppThemeId(val storageKey: String) {
  PARCHMENT("parchment"),
  ROYAL_NIGHT("royal_night"),
  MODERN_SAGE("modern_sage");

  companion object {
    fun fromKey(key: String?): AppThemeId =
      entries.firstOrNull { it.storageKey == key } ?: PARCHMENT
  }
}

enum class ReadingMode(val storageKey: String) {
  CARDS("cards"),
  MUSHAF("mushaf");

  companion object {
    fun fromKey(key: String?): ReadingMode =
      entries.firstOrNull { it.storageKey == key } ?: CARDS
  }
}

enum class RepeatMode {
  NONE,
  AYAH,
  RANGE,
  SURAH,
}

enum class RecitationSource(val key: String) {
  BUNDLED_ALGHAMDI("bundled"),
  MP3QURAN("mp3quran"),
  QURAN_COM("quran_com");

  companion object {
    fun fromKey(key: String): RecitationSource =
      entries.firstOrNull { it.key == key } ?: MP3QURAN
  }
}

enum class DownloadStatus(val key: String) {
  NOT_DOWNLOADED("none"),
  QUEUED("queued"),
  DOWNLOADING("downloading"),
  COMPLETED("completed"),
  FAILED("failed");

  companion object {
    fun fromKey(key: String?): DownloadStatus =
      entries.firstOrNull { it.key == key } ?: NOT_DOWNLOADED
  }
}

enum class AppLanguage(
  val tag: String,
  val nativeName: String,
  val isRtl: Boolean,
) {
  ARABIC("ar", "العربية", true),
  ENGLISH("en", "English", false),
  URDU("ur", "اردو", true),
  TURKISH("tr", "Türkçe", false),
  INDONESIAN("in", "Bahasa Indonesia", false),
  MALAY("ms", "Bahasa Melayu", false),
  FRENCH("fr", "Français", false),
  SPANISH("es", "Español", false),
  GERMAN("de", "Deutsch", false),
  BENGALI("bn", "বাংলা", false);

  companion object {
    fun fromTag(tag: String?): AppLanguage {
      if (tag.isNullOrBlank()) return ARABIC
      val normalized = tag.lowercase().substringBefore("-").let { if (it == "id") "in" else it }
      return entries.firstOrNull { it.tag == normalized } ?: ARABIC
    }
  }
}

data class Ayah(
  val numberInSurah: Int,
  val textUthmani: String,
)

data class Surah(
  val id: Int,
  val nameAr: String,
  val nameSimple: String,
  val nameEnTrans: String,
  val place: String,
  val bismillahPre: Boolean,
  val versesCount: Int,
  val ayahs: List<Ayah>,
) {
  val isMakki: Boolean
    get() = place.equals("makkah", ignoreCase = true)
}

data class SurahTiming(
  val surahId: Int,
  val durationMs: Long,
  val startsMs: List<Long>,
  val endsMs: List<Long>,
) {
  fun findAyahAt(positionMs: Long): Int {
    if (startsMs.isEmpty()) return 1
    var low = 0
    var high = startsMs.lastIndex
    var resultIndex = 0
    while (low <= high) {
      val mid = (low + high) ushr 1
      if (startsMs[mid] <= positionMs) {
        resultIndex = mid
        low = mid + 1
      } else {
        high = mid - 1
      }
    }
    return resultIndex + 1
  }

  fun startOfAyah(ayahNumber: Int): Long {
    val idx = (ayahNumber - 1).coerceIn(0, startsMs.lastIndex.coerceAtLeast(0))
    return startsMs.getOrElse(idx) { 0L }
  }

  fun endOfAyah(ayahNumber: Int): Long {
    val idx = (ayahNumber - 1).coerceIn(0, endsMs.lastIndex.coerceAtLeast(0))
    return endsMs.getOrElse(idx) { durationMs }
  }
}

data class Reciter(
  val id: String,
  val remoteId: Int,
  val name: String,
  val riwayah: String,
  val source: RecitationSource,
  val serverUrl: String,
  val surahIds: List<Int>,
  val supportsAyahSync: Boolean,
  val timingReadId: Int? = null,
) {
  val isBundled: Boolean
    get() = source == RecitationSource.BUNDLED_ALGHAMDI

  fun buildAudioUrl(surahId: Int): String? {
    return when (source) {
      RecitationSource.BUNDLED_ALGHAMDI -> {
        val padded = surahId.toString().padStart(3, '0')
        "asset:///audio/$padded.amr"
      }
      RecitationSource.MP3QURAN -> {
        val padded = surahId.toString().padStart(3, '0')
        val cleanBase = serverUrl.trimEnd('/')
        "$cleanBase/$padded.mp3"
      }
      RecitationSource.QURAN_COM -> null // Resolved via Quran.com API endpoint
    }
  }
}

sealed interface SleepTimerMode {
  data object Off : SleepTimerMode
  data class Countdown(val totalSeconds: Int, val remainingSeconds: Int) : SleepTimerMode
  data object EndOfSurah : SleepTimerMode
}
