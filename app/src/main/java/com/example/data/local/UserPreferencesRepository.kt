package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppThemeId
import com.example.model.ReadingMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tarteel_prefs")

data class UserSettings(
  val themeId: AppThemeId = AppThemeId.PARCHMENT,
  val readingMode: ReadingMode = ReadingMode.CARDS,
  val quranFontSizeSp: Float = 24f,
  val autoScroll: Boolean = true,
  val playbackSpeed: Float = 1.0f,
  val lastReciterId: String = "bundled_saad_alghamdi",
  val lastSurahId: Int = 1,
  val lastAyahNumber: Int = 1,
  val lastPositionMs: Long = 0L,
)

class UserPreferencesRepository(private val context: Context) {

  private object Keys {
    val THEME_ID = stringPreferencesKey("theme_id")
    val READING_MODE = stringPreferencesKey("reading_mode")
    val FONT_SIZE_SP = floatPreferencesKey("font_size_sp")
    val AUTO_SCROLL = booleanPreferencesKey("auto_scroll")
    val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
    val LAST_RECITER_ID = stringPreferencesKey("last_reciter_id")
    val LAST_SURAH_ID = intPreferencesKey("last_surah_id")
    val LAST_AYAH_NUMBER = intPreferencesKey("last_ayah_number")
    val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
  }

  val settings: Flow<UserSettings> =
    context.dataStore.data.map { prefs ->
      UserSettings(
        themeId = AppThemeId.fromKey(prefs[Keys.THEME_ID]),
        readingMode = ReadingMode.fromKey(prefs[Keys.READING_MODE]),
        quranFontSizeSp = prefs[Keys.FONT_SIZE_SP] ?: 24f,
        autoScroll = prefs[Keys.AUTO_SCROLL] ?: true,
        playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
        lastReciterId = prefs[Keys.LAST_RECITER_ID] ?: "bundled_saad_alghamdi",
        lastSurahId = prefs[Keys.LAST_SURAH_ID] ?: 1,
        lastAyahNumber = prefs[Keys.LAST_AYAH_NUMBER] ?: 1,
        lastPositionMs = prefs[Keys.LAST_POSITION_MS] ?: 0L,
      )
    }

  suspend fun setTheme(themeId: AppThemeId) {
    context.dataStore.edit { it[Keys.THEME_ID] = themeId.storageKey }
  }

  suspend fun setReadingMode(mode: ReadingMode) {
    context.dataStore.edit { it[Keys.READING_MODE] = mode.storageKey }
  }

  suspend fun setFontSizeSp(sizeSp: Float) {
    context.dataStore.edit { it[Keys.FONT_SIZE_SP] = sizeSp.coerceIn(18f, 36f) }
  }

  suspend fun setAutoScroll(enabled: Boolean) {
    context.dataStore.edit { it[Keys.AUTO_SCROLL] = enabled }
  }

  suspend fun setPlaybackSpeed(speed: Float) {
    context.dataStore.edit { it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.5f, 2.0f) }
  }

  suspend fun savePlaybackState(reciterId: String, surahId: Int, ayahNumber: Int, positionMs: Long) {
    context.dataStore.edit {
      it[Keys.LAST_RECITER_ID] = reciterId
      it[Keys.LAST_SURAH_ID] = surahId
      it[Keys.LAST_AYAH_NUMBER] = ayahNumber
      it[Keys.LAST_POSITION_MS] = positionMs
    }
  }
}
