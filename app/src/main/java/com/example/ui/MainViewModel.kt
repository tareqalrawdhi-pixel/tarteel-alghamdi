package com.example.ui

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.local.BookmarkEntity
import com.example.data.local.DownloadedSurahEntity
import com.example.data.local.UserSettings
import com.example.model.AppLanguage
import com.example.model.AppThemeId
import com.example.model.DownloadStatus
import com.example.model.ReadingMode
import com.example.model.RecitationSource
import com.example.model.Reciter
import com.example.model.RepeatMode
import com.example.model.SleepTimerMode
import com.example.model.Surah
import com.example.playback.PlaybackState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SurahFilter {
  ALL,
  MAKKAH,
  MADINAH,
  BOOKMARKED,
}

enum class SourceFilter {
  ALL,
  MP3QURAN,
  QURAN_COM,
}

data class CatalogUiState(
  val isLoading: Boolean = false,
  val errorMessage: String? = null,
  val searchQuery: String = "",
  val sourceFilter: SourceFilter = SourceFilter.ALL,
)

class MainViewModel(private val container: AppContainer) : ViewModel() {

  private val _surahs = MutableStateFlow<List<Surah>>(emptyList())
  val surahs: StateFlow<List<Surah>> = _surahs.asStateFlow()

  private val _surahQuery = MutableStateFlow("")
  val surahQuery: StateFlow<String> = _surahQuery.asStateFlow()

  private val _surahFilter = MutableStateFlow(SurahFilter.ALL)
  val surahFilter: StateFlow<SurahFilter> = _surahFilter.asStateFlow()

  private val _catalogState = MutableStateFlow(CatalogUiState())
  val catalogState: StateFlow<CatalogUiState> = _catalogState.asStateFlow()

  private val _currentLanguage = MutableStateFlow(resolveCurrentLanguage())
  val currentLanguage: StateFlow<AppLanguage> = _currentLanguage.asStateFlow()

  val userSettings: StateFlow<UserSettings> =
    container.preferencesRepository.settings.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = UserSettings(),
    )

  val playbackState: StateFlow<PlaybackState> = container.playerManager.state

  val bookmarks: StateFlow<List<BookmarkEntity>> =
    container.database.bookmarkDao().observeAllBookmarks().stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val allDownloads: StateFlow<List<DownloadedSurahEntity>> =
    container.downloadRepository.observeAllDownloads().stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val reciters: StateFlow<List<Reciter>> =
    container.reciterCatalogRepository.observeReciters().stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val filteredSurahs: StateFlow<List<Surah>> =
    combine(_surahs, _surahQuery, _surahFilter, bookmarks) { list, q, filter, bms ->
      val bookmarkedSurahIds = bms.map { it.surahId }.toSet()
      val trimmed = q.trim()
      list.filter { surah ->
        val matchesFilter =
          when (filter) {
            SurahFilter.ALL -> true
            SurahFilter.MAKKAH -> surah.isMakki
            SurahFilter.MADINAH -> !surah.isMakki
            SurahFilter.BOOKMARKED -> surah.id in bookmarkedSurahIds
          }
        val matchesQuery =
          trimmed.isEmpty() ||
            surah.nameAr.contains(trimmed, ignoreCase = true) ||
            surah.nameSimple.contains(trimmed, ignoreCase = true) ||
            surah.nameEnTrans.contains(trimmed, ignoreCase = true) ||
            surah.id.toString() == trimmed
        matchesFilter && matchesQuery
      }
    }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val filteredReciters: StateFlow<List<Reciter>> =
    combine(reciters, _catalogState) { list, cat ->
      val q = cat.searchQuery.trim()
      list.filter { r ->
        val matchesSource =
          when (cat.sourceFilter) {
            SourceFilter.ALL -> true
            SourceFilter.MP3QURAN -> r.source == RecitationSource.MP3QURAN
            SourceFilter.QURAN_COM -> r.source == RecitationSource.QURAN_COM
          }
        val matchesQuery =
          q.isEmpty() ||
            r.name.contains(q, ignoreCase = true) ||
            r.riwayah.contains(q, ignoreCase = true)
        matchesSource && matchesQuery
      }
    }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  init {
    viewModelScope.launch {
      _surahs.value = container.bundledQuranRepository.getSurahs()
    }
    refreshRecitersCatalog()
  }

  fun setSurahQuery(query: String) {
    _surahQuery.value = query
  }

  fun setSurahFilter(filter: SurahFilter) {
    _surahFilter.value = filter
  }

  fun setReciterSearchQuery(query: String) {
    _catalogState.update { it.copy(searchQuery = query) }
  }

  fun setSourceFilter(filter: SourceFilter) {
    _catalogState.update { it.copy(sourceFilter = filter) }
  }

  fun refreshRecitersCatalog() {
    if (_catalogState.value.isLoading) return
    viewModelScope.launch {
      _catalogState.update { it.copy(isLoading = true, errorMessage = null) }
      val result = container.reciterCatalogRepository.refreshCatalog(_currentLanguage.value.tag)
      _catalogState.update {
        it.copy(
          isLoading = false,
          errorMessage = if (result.isFailure) "fetch_failed" else null,
        )
      }
    }
  }

  fun playSurah(surahId: Int, startAyah: Int = 1) {
    container.playerManager.playSurah(surahId = surahId, startAyahNumber = startAyah)
  }

  fun selectAndPlayReciter(reciter: Reciter, surahId: Int? = null) {
    val targetSurah = surahId ?: playbackState.value.currentSurah?.id ?: 1
    container.playerManager.playSurah(surahId = targetSurah, reciter = reciter, startAyahNumber = 1)
  }

  fun togglePlayPause() = container.playerManager.togglePlayPause()

  fun seekToPosition(ms: Long) = container.playerManager.seekToPosition(ms)

  fun seekToAyah(ayahNumber: Int) = container.playerManager.seekToAyah(ayahNumber)

  fun nextAyah() = container.playerManager.nextAyah()

  fun previousAyah() = container.playerManager.previousAyah()

  fun setPlaybackSpeed(speed: Float) = container.playerManager.setPlaybackSpeed(speed)

  fun setRepeatConfig(mode: RepeatMode, count: Int, rangeStart: Int, rangeEnd: Int) =
    container.playerManager.setRepeatConfig(mode, count, rangeStart, rangeEnd)

  fun setSleepTimer(mode: SleepTimerMode) = container.playerManager.setSleepTimer(mode)

  fun toggleBookmark(surahId: Int, ayahNumber: Int) {
    viewModelScope.launch {
      val key = "$surahId:$ayahNumber"
      val existing = bookmarks.value.any { it.key == key }
      if (existing) {
        container.database.bookmarkDao().deleteByKey(key)
      } else {
        container.database
          .bookmarkDao()
          .insert(
            BookmarkEntity(
              key = key,
              surahId = surahId,
              ayahNumber = ayahNumber,
              createdAtMillis = System.currentTimeMillis(),
            )
          )
      }
    }
  }

  fun downloadSurah(reciter: Reciter, surahId: Int) {
    viewModelScope.launch { container.downloadRepository.enqueueSurahDownload(reciter, surahId) }
  }

  fun downloadAllForReciter(reciter: Reciter) {
    viewModelScope.launch {
      container.downloadRepository.enqueueSurahsBatch(reciter, reciter.surahIds)
    }
  }

  fun deleteOrCancelDownload(reciterId: String, surahId: Int) {
    viewModelScope.launch { container.downloadRepository.cancelAndDeleteSurah(reciterId, surahId) }
  }

  fun clearReciterDownloads(reciterId: String) {
    viewModelScope.launch { container.downloadRepository.clearReciterDownloads(reciterId) }
  }

  fun setTheme(themeId: AppThemeId) {
    viewModelScope.launch { container.preferencesRepository.setTheme(themeId) }
  }

  fun setReadingMode(mode: ReadingMode) {
    viewModelScope.launch { container.preferencesRepository.setReadingMode(mode) }
  }

  fun setFontSizeSp(sizeSp: Float) {
    viewModelScope.launch { container.preferencesRepository.setFontSizeSp(sizeSp) }
  }

  fun setAutoScroll(enabled: Boolean) {
    viewModelScope.launch { container.preferencesRepository.setAutoScroll(enabled) }
  }

  fun setLanguage(language: AppLanguage) {
    _currentLanguage.value = language
    val localeTag = if (language == AppLanguage.INDONESIAN) "id" else language.tag
    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(localeTag))
    refreshRecitersCatalog()
  }

  fun downloadStatusFor(reciterId: String, surahId: Int): DownloadStatus {
    val entity = allDownloads.value.firstOrNull { it.reciterId == reciterId && it.surahId == surahId }
    return DownloadStatus.fromKey(entity?.status)
  }

  private fun resolveCurrentLanguage(): AppLanguage {
    val locales = AppCompatDelegate.getApplicationLocales()
    val tag = if (!locales.isEmpty) locales[0]?.language else null
    return AppLanguage.fromTag(tag)
  }

  class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return MainViewModel(container) as T
    }
  }
}
