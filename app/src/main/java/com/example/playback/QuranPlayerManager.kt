package com.example.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.R
import com.example.data.local.BundledQuranRepository
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.ReciterCatalogRepository
import com.example.download.DownloadRepository
import com.example.model.Reciter
import com.example.model.RepeatMode
import com.example.model.SleepTimerMode
import com.example.model.Surah
import com.example.model.SurahTiming
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackState(
  val currentReciter: Reciter? = null,
  val currentSurah: Surah? = null,
  val currentTiming: SurahTiming? = null,
  val activeAyahNumber: Int = 1,
  val isPlaying: Boolean = false,
  val isLoadingAudio: Boolean = false,
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val playbackSpeed: Float = 1.0f,
  val repeatMode: RepeatMode = RepeatMode.NONE,
  val repeatTargetCount: Int = 3, // 0 means infinite
  val repeatRemainingCount: Int = 3,
  val rangeStartAyah: Int = 1,
  val rangeEndAyah: Int = 5,
  val sleepTimerMode: SleepTimerMode = SleepTimerMode.Off,
  val errorMessage: String? = null,
)

class QuranPlayerManager(
  private val context: Context,
  private val bundledQuranRepository: BundledQuranRepository,
  private val reciterCatalogRepository: ReciterCatalogRepository,
  private val downloadRepository: DownloadRepository,
  private val preferencesRepository: UserPreferencesRepository,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private val _state = MutableStateFlow(PlaybackState())
  val state: StateFlow<PlaybackState> = _state.asStateFlow()

  private var controllerFuture: ListenableFuture<MediaController>? = null
  private var controller: MediaController? = null
  private var tickerJob: Job? = null
  private var sleepTimerJob: Job? = null
  private var loadJob: Job? = null

  private val playerListener =
    object : Player.Listener {
      override fun onIsPlayingChanged(isPlaying: Boolean) {
        _state.update { it.copy(isPlaying = isPlaying) }
        if (isPlaying) {
          startTicker()
        } else {
          persistCurrentPosition()
        }
      }

      override fun onPlaybackStateChanged(playbackState: Int) {
        val c = controller ?: return
        if (playbackState == Player.STATE_READY) {
          val dur = c.duration.takeIf { it > 0 } ?: _state.value.currentTiming?.durationMs ?: 0L
          _state.update { it.copy(isLoadingAudio = false, durationMs = dur, errorMessage = null) }
        } else if (playbackState == Player.STATE_ENDED) {
          handleTrackEnded()
        }
      }

      override fun onPlayerError(error: PlaybackException) {
        _state.update {
          it.copy(
            isLoadingAudio = false,
            isPlaying = false,
            errorMessage = error.localizedMessage ?: context.getString(R.string.error_loading_reciters),
          )
        }
      }
    }

  fun initialize() {
    if (controllerFuture != null) return
    val token = SessionToken(context, ComponentName(context, QuranPlaybackService::class.java))
    val future = MediaController.Builder(context, token).buildAsync()
    controllerFuture = future
    future.addListener(
      {
        runCatching {
          val mc = future.get()
          controller = mc
          mc.addListener(playerListener)
          restoreLastSession()
        }
      },
      ContextCompat.getMainExecutor(context),
    )
  }

  private fun restoreLastSession() {
    scope.launch {
      val prefs = preferencesRepository.settings.first()
      val surah = bundledQuranRepository.getSurah(prefs.lastSurahId) ?: bundledQuranRepository.getSurah(1)
      val reciter =
        reciterCatalogRepository.getReciterById(prefs.lastReciterId)
          ?: reciterCatalogRepository.getReciterById(BundledQuranRepository.ALGHAMDI_ID)
      if (surah != null && reciter != null) {
        val timing =
          if (reciter.isBundled) bundledQuranRepository.getBundledTimingForSurah(surah.id) else null
        _state.update {
          it.copy(
            currentReciter = reciter,
            currentSurah = surah,
            currentTiming = timing,
            activeAyahNumber = prefs.lastAyahNumber.coerceIn(1, surah.versesCount),
            positionMs = prefs.lastPositionMs,
            durationMs = timing?.durationMs ?: 0L,
            playbackSpeed = prefs.playbackSpeed,
            rangeStartAyah = 1,
            rangeEndAyah = surah.versesCount.coerceAtMost(5),
          )
        }
      }
    }
  }

  fun playSurah(
    surahId: Int,
    reciter: Reciter? = _state.value.currentReciter,
    startAyahNumber: Int = 1,
    autoPlay: Boolean = true,
  ) {
    loadJob?.cancel()
    loadJob =
      scope.launch {
        val targetReciter =
          reciter
            ?: reciterCatalogRepository.getReciterById(BundledQuranRepository.ALGHAMDI_ID)
            ?: return@launch
        val surah = bundledQuranRepository.getSurah(surahId) ?: return@launch

        _state.update {
          it.copy(
            currentReciter = targetReciter,
            currentSurah = surah,
            isLoadingAudio = true,
            activeAyahNumber = startAyahNumber.coerceIn(1, surah.versesCount),
            rangeStartAyah = 1,
            rangeEndAyah = surah.versesCount.coerceAtMost(7),
            errorMessage = null,
          )
        }

        val download = downloadRepository.getDownload(targetReciter.id, surahId)
        val (audioUri, timing) =
          reciterCatalogRepository.resolveAudioAndTiming(
            reciter = targetReciter,
            surahId = surahId,
            localAudioPath = download?.localAudioPath,
            localTimingPath = download?.localTimingPath,
          )

        if (audioUri.isNullOrBlank()) {
          _state.update {
            it.copy(
              isLoadingAudio = false,
              errorMessage = context.getString(R.string.error_loading_reciters),
            )
          }
          return@launch
        }

        val startPosMs =
          if (startAyahNumber > 1 && timing != null) timing.startOfAyah(startAyahNumber) else 0L

        _state.update {
          it.copy(
            currentTiming = timing,
            durationMs = timing?.durationMs ?: 0L,
            positionMs = startPosMs,
          )
        }

        val mc = controller
        if (mc != null) {
          val metadata =
            MediaMetadata.Builder()
              .setTitle(context.getString(R.string.surah_label_fmt, surah.nameAr))
              .setArtist(targetReciter.name)
              .build()
          val mediaItem =
            MediaItem.Builder().setUri(Uri.parse(audioUri)).setMediaMetadata(metadata).build()
          mc.volume = 1.0f
          mc.setMediaItem(mediaItem, startPosMs)
          mc.setPlaybackSpeed(_state.value.playbackSpeed)
          mc.prepare()
          mc.playWhenReady = autoPlay
        } else {
          _state.update { it.copy(isLoadingAudio = false) }
        }
      }
  }

  fun togglePlayPause() {
    val mc = controller ?: return
    val current = _state.value
    if (mc.mediaItemCount == 0 && current.currentSurah != null) {
      playSurah(
        surahId = current.currentSurah.id,
        reciter = current.currentReciter,
        startAyahNumber = current.activeAyahNumber,
        autoPlay = true,
      )
      return
    }
    if (mc.isPlaying) {
      mc.pause()
    } else {
      mc.volume = 1.0f
      mc.play()
    }
  }

  fun seekToPosition(positionMs: Long) {
    val mc = controller ?: return
    val clamped = positionMs.coerceAtLeast(0L)
    if (mc.mediaItemCount > 0) {
      mc.seekTo(clamped)
    }
    val ayah = _state.value.currentTiming?.findAyahAt(clamped) ?: _state.value.activeAyahNumber
    _state.update { it.copy(positionMs = clamped, activeAyahNumber = ayah) }
  }

  fun seekToAyah(ayahNumber: Int) {
    val timing = _state.value.currentTiming ?: return
    val targetAyah = ayahNumber.coerceIn(1, timing.startsMs.size.coerceAtLeast(1))
    val targetMs = timing.startOfAyah(targetAyah)
    val mc = controller
    if (mc != null && mc.mediaItemCount == 0 && _state.value.currentSurah != null) {
      playSurah(
        surahId = _state.value.currentSurah!!.id,
        reciter = _state.value.currentReciter,
        startAyahNumber = targetAyah,
        autoPlay = true,
      )
      return
    }
    seekToPosition(targetMs)
    _state.update { it.copy(activeAyahNumber = targetAyah) }
  }

  fun nextAyah() {
    val surah = _state.value.currentSurah ?: return
    val next = (_state.value.activeAyahNumber + 1).coerceAtMost(surah.versesCount)
    if (_state.value.currentTiming != null) {
      seekToAyah(next)
    } else if (surah.id < 114) {
      playSurah(surah.id + 1)
    }
  }

  fun previousAyah() {
    val surah = _state.value.currentSurah ?: return
    val prev = (_state.value.activeAyahNumber - 1).coerceAtLeast(1)
    if (_state.value.currentTiming != null) {
      seekToAyah(prev)
    } else if (surah.id > 1) {
      playSurah(surah.id - 1)
    }
  }

  fun setPlaybackSpeed(speed: Float) {
    val clamped = speed.coerceIn(0.5f, 2.0f)
    controller?.setPlaybackSpeed(clamped)
    _state.update { it.copy(playbackSpeed = clamped) }
    scope.launch { preferencesRepository.setPlaybackSpeed(clamped) }
  }

  fun setRepeatConfig(
    mode: RepeatMode,
    count: Int = _state.value.repeatTargetCount,
    rangeStart: Int = _state.value.rangeStartAyah,
    rangeEnd: Int = _state.value.rangeEndAyah,
  ) {
    val maxVerses = _state.value.currentSurah?.versesCount ?: 286
    val safeStart = rangeStart.coerceIn(1, maxVerses)
    val safeEnd = rangeEnd.coerceIn(safeStart, maxVerses)
    _state.update {
      it.copy(
        repeatMode = mode,
        repeatTargetCount = count.coerceAtLeast(0),
        repeatRemainingCount = count.coerceAtLeast(0),
        rangeStartAyah = safeStart,
        rangeEndAyah = safeEnd,
      )
    }
    if (mode == RepeatMode.RANGE && _state.value.currentTiming != null) {
      val active = _state.value.activeAyahNumber
      if (active < safeStart || active > safeEnd) {
        seekToAyah(safeStart)
      }
    }
  }

  fun setSleepTimer(mode: SleepTimerMode) {
    sleepTimerJob?.cancel()
    _state.update { it.copy(sleepTimerMode = mode) }
    controller?.volume = 1.0f

    if (mode is SleepTimerMode.Countdown) {
      sleepTimerJob =
        scope.launch {
          var remaining = mode.remainingSeconds
          while (isActive && remaining > 0) {
            delay(1000L)
            remaining -= 1
            _state.update {
              it.copy(sleepTimerMode = SleepTimerMode.Countdown(mode.totalSeconds, remaining))
            }
            if (remaining in 1..5) {
              controller?.volume = (remaining / 5f).coerceIn(0.1f, 1.0f)
            }
          }
          if (remaining <= 0) {
            controller?.pause()
            controller?.volume = 1.0f
            _state.update { it.copy(sleepTimerMode = SleepTimerMode.Off) }
          }
        }
    }
  }

  fun switchReciter(reciter: Reciter) {
    val currentSurah = _state.value.currentSurah?.id ?: 1
    val currentAyah = _state.value.activeAyahNumber
    val wasPlaying = _state.value.isPlaying
    playSurah(
      surahId = currentSurah,
      reciter = reciter,
      startAyahNumber = currentAyah,
      autoPlay = wasPlaying,
    )
  }

  private fun startTicker() {
    tickerJob?.cancel()
    tickerJob =
      scope.launch {
        while (isActive) {
          val mc = controller
          if (mc == null || !mc.isPlaying) break
          val pos = mc.currentPosition.coerceAtLeast(0L)
          val dur = mc.duration.takeIf { it > 0 } ?: _state.value.durationMs
          val currentState = _state.value
          val timing = currentState.currentTiming

          if (timing != null) {
            val activeAyah = timing.findAyahAt(pos)
            when (currentState.repeatMode) {
              RepeatMode.AYAH -> {
                val loopAyah = currentState.activeAyahNumber
                val endMs = timing.endOfAyah(loopAyah)
                if (pos >= (endMs - 80L).coerceAtLeast(0L)) {
                  if (currentState.repeatTargetCount == 0) {
                    mc.seekTo(timing.startOfAyah(loopAyah))
                  } else if (currentState.repeatRemainingCount > 1) {
                    _state.update { it.copy(repeatRemainingCount = it.repeatRemainingCount - 1) }
                    mc.seekTo(timing.startOfAyah(loopAyah))
                  } else {
                    _state.update {
                      it.copy(
                        repeatRemainingCount = it.repeatTargetCount,
                        activeAyahNumber = activeAyah,
                      )
                    }
                  }
                } else {
                  _state.update { it.copy(positionMs = pos, durationMs = dur) }
                }
              }
              RepeatMode.RANGE -> {
                val endMs = timing.endOfAyah(currentState.rangeEndAyah)
                val startMs = timing.startOfAyah(currentState.rangeStartAyah)
                if (pos >= (endMs - 80L).coerceAtLeast(0L)) {
                  if (currentState.repeatTargetCount == 0 || currentState.repeatRemainingCount > 1) {
                    val nextRem =
                      if (currentState.repeatTargetCount == 0) 0
                      else currentState.repeatRemainingCount - 1
                    _state.update {
                      it.copy(
                        repeatRemainingCount = nextRem,
                        activeAyahNumber = currentState.rangeStartAyah,
                        positionMs = startMs,
                      )
                    }
                    mc.seekTo(startMs)
                  } else {
                    _state.update {
                      it.copy(
                        repeatMode = RepeatMode.NONE,
                        repeatRemainingCount = it.repeatTargetCount,
                        positionMs = pos,
                        durationMs = dur,
                        activeAyahNumber = activeAyah,
                      )
                    }
                  }
                } else {
                  _state.update {
                    it.copy(positionMs = pos, durationMs = dur, activeAyahNumber = activeAyah)
                  }
                }
              }
              else -> {
                _state.update {
                  it.copy(positionMs = pos, durationMs = dur, activeAyahNumber = activeAyah)
                }
              }
            }
          } else {
            _state.update { it.copy(positionMs = pos, durationMs = dur) }
          }
          delay(120L)
        }
      }
  }

  private fun handleTrackEnded() {
    val current = _state.value
    if (current.sleepTimerMode is SleepTimerMode.EndOfSurah) {
      _state.update { it.copy(sleepTimerMode = SleepTimerMode.Off, isPlaying = false) }
      return
    }
    if (current.repeatMode == RepeatMode.SURAH) {
      controller?.seekTo(0L)
      controller?.play()
      return
    }
    val surahId = current.currentSurah?.id ?: return
    if (surahId < 114) {
      playSurah(surahId + 1, reciter = current.currentReciter, startAyahNumber = 1, autoPlay = true)
    } else {
      _state.update { it.copy(isPlaying = false) }
    }
  }

  private fun persistCurrentPosition() {
    val s = _state.value
    val surah = s.currentSurah ?: return
    val reciter = s.currentReciter ?: return
    scope.launch {
      preferencesRepository.savePlaybackState(
        reciterId = reciter.id,
        surahId = surah.id,
        ayahNumber = s.activeAyahNumber,
        positionMs = s.positionMs,
      )
    }
  }
}
