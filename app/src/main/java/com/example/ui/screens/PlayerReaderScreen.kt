package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.BookmarkEntity
import com.example.data.local.UserSettings
import com.example.model.ReadingMode
import com.example.model.RepeatMode
import com.example.model.SleepTimerMode
import com.example.model.Surah
import com.example.playback.PlaybackState
import com.example.ui.components.RubElHizbNumberBadge
import com.example.ui.components.SurahHeaderBanner
import com.example.ui.components.formatTimeMs
import com.example.ui.components.toArabicDigits
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.LocalTarteelColors
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerReaderScreen(
  playbackState: PlaybackState,
  userSettings: UserSettings,
  bookmarks: List<BookmarkEntity>,
  onReadingModeChange: (ReadingMode) -> Unit,
  onTogglePlayPause: () -> Unit,
  onSeekToPosition: (Long) -> Unit,
  onSeekToAyah: (Int) -> Unit,
  onNextAyah: () -> Unit,
  onPreviousAyah: () -> Unit,
  onToggleBookmark: (Int, Int) -> Unit,
  onPlaybackSpeedChange: (Float) -> Unit,
  onRepeatConfigChange: (RepeatMode, Int, Int, Int) -> Unit,
  onSleepTimerChange: (SleepTimerMode) -> Unit,
  onOpenRecitersTab: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val surah = playbackState.currentSurah
  if (surah == null) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      CircularProgressIndicator()
    }
    return
  }

  var showControlsSheet by remember { mutableStateOf(false) }
  val bookmarkedKeys = remember(bookmarks) { bookmarks.map { it.key }.toSet() }

  Column(modifier = modifier.fillMaxSize()) {
    // Top Toolbar: Reciter Chip + Reading Mode Switcher
    Surface(
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 2.dp,
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.surah_label_fmt, surah.nameAr),
              fontFamily = AmiriQuranFontFamily,
              fontSize = 22.sp,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.clickable(onClick = onOpenRecitersTab).padding(vertical = 2.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = MaterialTheme.colorScheme.secondary,
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = playbackState.currentReciter?.name
                  ?: stringResource(R.string.reciter_alghamdi_name),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          SingleChoiceSegmentedButtonRow(modifier = Modifier.testTag("reading_mode_toggle")) {
            SegmentedButton(
              selected = userSettings.readingMode == ReadingMode.CARDS,
              onClick = { onReadingModeChange(ReadingMode.CARDS) },
              shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
              icon = {
                Icon(
                  imageVector = Icons.Rounded.ViewAgenda,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
              label = { Text(stringResource(R.string.mode_cards), maxLines = 1) },
            )
            SegmentedButton(
              selected = userSettings.readingMode == ReadingMode.MUSHAF,
              onClick = { onReadingModeChange(ReadingMode.MUSHAF) },
              shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
              icon = {
                Icon(
                  imageVector = Icons.Rounded.MenuBook,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
              label = { Text(stringResource(R.string.mode_mushaf), maxLines = 1) },
            )
          }
        }

        if (playbackState.currentTiming == null) {
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = stringResource(R.string.offline_notice_timing),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
          )
        }
      }
    }

    // Main Quran Content (Cards or Mushaf)
    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
      when (userSettings.readingMode) {
        ReadingMode.CARDS ->
          VerseCardsReader(
            surah = surah,
            activeAyahNumber = playbackState.activeAyahNumber,
            fontSizeSp = userSettings.quranFontSizeSp,
            autoScroll = userSettings.autoScroll,
            bookmarkedKeys = bookmarkedKeys,
            onAyahClick = onSeekToAyah,
            onToggleBookmark = { ayahNum -> onToggleBookmark(surah.id, ayahNum) },
          )
        ReadingMode.MUSHAF ->
          MushafPageReader(
            surah = surah,
            activeAyahNumber = playbackState.activeAyahNumber,
            fontSizeSp = userSettings.quranFontSizeSp,
            autoScroll = userSettings.autoScroll,
            onAyahClick = onSeekToAyah,
          )
      }
    }

    // Bottom Audio Control Dock
    AudioControlDock(
      playbackState = playbackState,
      onTogglePlayPause = onTogglePlayPause,
      onSeekToPosition = onSeekToPosition,
      onNextAyah = onNextAyah,
      onPreviousAyah = onPreviousAyah,
      onOpenAdvancedControls = { showControlsSheet = true },
    )
  }

  if (showControlsSheet) {
    ModalBottomSheet(onDismissRequest = { showControlsSheet = false }) {
      AdvancedAudioControlsSheet(
        playbackState = playbackState,
        onPlaybackSpeedChange = onPlaybackSpeedChange,
        onRepeatConfigChange = onRepeatConfigChange,
        onSleepTimerChange = onSleepTimerChange,
      )
    }
  }
}

@Composable
private fun VerseCardsReader(
  surah: Surah,
  activeAyahNumber: Int,
  fontSizeSp: Float,
  autoScroll: Boolean,
  bookmarkedKeys: Set<String>,
  onAyahClick: (Int) -> Unit,
  onToggleBookmark: (Int) -> Unit,
) {
  val listState = rememberLazyListState()
  val extra = LocalTarteelColors.current

  LaunchedEffect(surah.id, activeAyahNumber, autoScroll) {
    if (autoScroll && activeAyahNumber in 1..surah.ayahs.size) {
      // item 0 is header banner
      listState.animateScrollToItem(index = activeAyahNumber)
    }
  }

  LazyColumn(
    state = listState,
    modifier = Modifier.fillMaxSize().testTag("verse_cards_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "surah_banner") { SurahHeaderBanner(surah = surah) }

    items(surah.ayahs, key = { it.numberInSurah }) { ayah ->
      val isActive = ayah.numberInSurah == activeAyahNumber
      val isBookmarked = "${surah.id}:${ayah.numberInSurah}" in bookmarkedKeys
      Card(
        modifier =
          Modifier.fillMaxWidth()
            .testTag("ayah_card_${ayah.numberInSurah}")
            .clickable { onAyahClick(ayah.numberInSurah) },
        shape = RoundedCornerShape(18.dp),
        colors =
          CardDefaults.cardColors(
            containerColor =
              if (isActive) extra.activeAyahBackground else MaterialTheme.colorScheme.surface,
          ),
        border =
          if (isActive) BorderStroke(1.8.dp, extra.activeAyahBorder)
          else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              RubElHizbNumberBadge(number = ayah.numberInSurah, size = 34.dp)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.ayah_number_fmt, ayah.numberInSurah),
                style = MaterialTheme.typography.labelLarge,
                color =
                  if (isActive) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = { onToggleBookmark(ayah.numberInSurah) },
              modifier = Modifier.size(48.dp).testTag("bookmark_ayah_${ayah.numberInSurah}"),
            ) {
              Icon(
                imageVector =
                  if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                contentDescription = stringResource(R.string.bookmark_toggle),
                tint =
                  if (isBookmarked) extra.goldAccent
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Spacer(modifier = Modifier.height(6.dp))
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
              text = ayah.textUthmani,
              modifier = Modifier.fillMaxWidth(),
              fontFamily = AmiriQuranFontFamily,
              fontSize = fontSizeSp.sp,
              lineHeight = (fontSizeSp * 1.85f).sp,
              color = MaterialTheme.colorScheme.onSurface,
              textAlign = TextAlign.Right,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MushafPageReader(
  surah: Surah,
  activeAyahNumber: Int,
  fontSizeSp: Float,
  autoScroll: Boolean,
  onAyahClick: (Int) -> Unit,
) {
  val extra = LocalTarteelColors.current
  val scrollState = rememberScrollState()
  var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

  val primaryColor = MaterialTheme.colorScheme.primary
  val activeBg = extra.activeAyahBackground
  val goldColor = extra.goldAccent
  val normalColor = MaterialTheme.colorScheme.onSurface

  val annotatedText =
    remember(surah, activeAyahNumber, primaryColor, activeBg, goldColor, normalColor) {
      buildAnnotatedString {
        surah.ayahs.forEach { ayah ->
          val isActive = ayah.numberInSurah == activeAyahNumber
          pushStringAnnotation(tag = "ayah", annotation = ayah.numberInSurah.toString())
          withStyle(
            SpanStyle(
              color = if (isActive) primaryColor else normalColor,
              background = if (isActive) activeBg else normalColor.copy(alpha = 0f),
            )
          ) {
            append(ayah.textUthmani)
          }
          withStyle(SpanStyle(color = goldColor, fontWeight = FontWeight.Bold)) {
            append(" ﴿${toArabicDigits(ayah.numberInSurah)}﴾ ")
          }
          pop()
        }
      }
    }

  LaunchedEffect(surah.id, activeAyahNumber, autoScroll, textLayoutResult) {
    val layout = textLayoutResult ?: return@LaunchedEffect
    if (!autoScroll) return@LaunchedEffect
    val range =
      annotatedText
        .getStringAnnotations(tag = "ayah", start = 0, end = annotatedText.length)
        .firstOrNull { it.item.toIntOrNull() == activeAyahNumber }
    if (range != null) {
      val box = layout.getBoundingBox(range.start.coerceIn(0, (annotatedText.length - 1).coerceAtLeast(0)))
      val targetY = (box.top.toInt() - 120).coerceAtLeast(0)
      scrollState.animateScrollTo(targetY)
    }
  }

  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(scrollState)
        .padding(16.dp)
        .testTag("mushaf_page_reader"),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .clip(RoundedCornerShape(22.dp))
          .background(extra.mushafPageSurface)
          .border(2.dp, extra.goldAccent.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
          .padding(18.dp),
    ) {
      Column {
        SurahHeaderBanner(surah = surah)
        Spacer(modifier = Modifier.height(14.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          Text(
            text = annotatedText,
            style =
              TextStyle(
                fontFamily = AmiriQuranFontFamily,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 2.0f).sp,
                textAlign = TextAlign.Justify,
              ),
            onTextLayout = { textLayoutResult = it },
            modifier =
              Modifier.fillMaxWidth().pointerInput(annotatedText) {
                detectTapGestures { offset ->
                  val layout = textLayoutResult ?: return@detectTapGestures
                  val pos = layout.getOffsetForPosition(offset)
                  annotatedText
                    .getStringAnnotations(tag = "ayah", start = pos, end = pos)
                    .firstOrNull()
                    ?.item
                    ?.toIntOrNull()
                    ?.let(onAyahClick)
                }
              },
          )
        }
      }
    }
  }
}

@Composable
private fun AudioControlDock(
  playbackState: PlaybackState,
  onTogglePlayPause: () -> Unit,
  onSeekToPosition: (Long) -> Unit,
  onNextAyah: () -> Unit,
  onPreviousAyah: () -> Unit,
  onOpenAdvancedControls: () -> Unit,
) {
  val extra = LocalTarteelColors.current
  val duration = playbackState.durationMs.coerceAtLeast(1L)
  val position = playbackState.positionMs.coerceIn(0L, duration)

  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 8.dp,
    shadowElevation = 6.dp,
    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    border = BorderStroke(1.dp, extra.goldAccent.copy(alpha = 0.35f)),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
      if (playbackState.errorMessage != null) {
        Text(
          text = playbackState.errorMessage,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.error,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Slider(
        value = position.toFloat(),
        onValueChange = { onSeekToPosition(it.toLong()) },
        valueRange = 0f..duration.toFloat(),
        modifier = Modifier.fillMaxWidth().testTag("audio_seek_slider"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = formatTimeMs(position),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = stringResource(R.string.ayah_number_fmt, playbackState.activeAyahNumber),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = formatTimeMs(playbackState.durationMs),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Spacer(modifier = Modifier.height(6.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        AssistChip(
          onClick = onOpenAdvancedControls,
          modifier = Modifier.testTag("speed_chip_button"),
          leadingIcon = {
            Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          label = { Text(String.format(Locale.US, "%.2gx", playbackState.playbackSpeed)) },
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onPreviousAyah,
            modifier = Modifier.size(48.dp).testTag("previous_ayah_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.SkipPrevious,
              contentDescription = stringResource(R.string.previous_ayah),
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          FilledIconButton(
            onClick = onTogglePlayPause,
            modifier = Modifier.size(56.dp).testTag("player_play_pause_button"),
            shape = CircleShape,
            colors =
              IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
          ) {
            if (playbackState.isLoadingAudio) {
              CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.5.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
            } else {
              Icon(
                imageVector =
                  if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription =
                  if (playbackState.isPlaying) stringResource(R.string.pause)
                  else stringResource(R.string.play),
                modifier = Modifier.size(30.dp),
              )
            }
          }
          Spacer(modifier = Modifier.width(8.dp))
          IconButton(
            onClick = onNextAyah,
            modifier = Modifier.size(48.dp).testTag("next_ayah_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.SkipNext,
              contentDescription = stringResource(R.string.next_ayah),
            )
          }
        }

        AssistChip(
          onClick = onOpenAdvancedControls,
          modifier = Modifier.testTag("advanced_controls_button"),
          leadingIcon = {
            Icon(
              imageVector =
                when {
                  playbackState.sleepTimerMode !is SleepTimerMode.Off -> Icons.Rounded.Timer
                  playbackState.repeatMode != RepeatMode.NONE -> Icons.Rounded.Repeat
                  else -> Icons.Rounded.Tune
                },
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          },
          label = {
            val timerLabel =
              when (val t = playbackState.sleepTimerMode) {
                is SleepTimerMode.Countdown -> formatTimeMs(t.remainingSeconds * 1000L)
                is SleepTimerMode.EndOfSurah -> stringResource(R.string.timer_end_of_surah)
                SleepTimerMode.Off ->
                  when (playbackState.repeatMode) {
                    RepeatMode.NONE -> stringResource(R.string.controls_title).take(8)
                    RepeatMode.AYAH -> stringResource(R.string.repeat_ayah)
                    RepeatMode.RANGE -> stringResource(R.string.repeat_range)
                    RepeatMode.SURAH -> stringResource(R.string.repeat_surah)
                  }
              }
            Text(timerLabel, maxLines = 1)
          },
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdvancedAudioControlsSheet(
  playbackState: PlaybackState,
  onPlaybackSpeedChange: (Float) -> Unit,
  onRepeatConfigChange: (RepeatMode, Int, Int, Int) -> Unit,
  onSleepTimerChange: (SleepTimerMode) -> Unit,
) {
  val surahVerses = playbackState.currentSurah?.versesCount ?: 286
  var rangeStart by remember(playbackState.rangeStartAyah) { mutableIntStateOf(playbackState.rangeStartAyah) }
  var rangeEnd by remember(playbackState.rangeEndAyah) { mutableIntStateOf(playbackState.rangeEndAyah) }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Text(
      text = stringResource(R.string.controls_title),
      style = MaterialTheme.typography.titleLarge,
    )

    // 1. Playback Speed
    Column {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(text = stringResource(R.string.playback_speed), style = MaterialTheme.typography.titleMedium)
        Text(
          text = String.format(Locale.US, "%.2fx", playbackState.playbackSpeed),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      Slider(
        value = playbackState.playbackSpeed,
        onValueChange = onPlaybackSpeedChange,
        valueRange = 0.5f..2.0f,
        steps = 5,
      )
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
          FilterChip(
            selected = kotlin.math.abs(playbackState.playbackSpeed - spd) < 0.05f,
            onClick = { onPlaybackSpeedChange(spd) },
            label = { Text("${spd}x") },
          )
        }
      }
    }

    // 2. Repeat Mode
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(text = stringResource(R.string.repeat_mode), style = MaterialTheme.typography.titleMedium)
      val repeatOptions =
        listOf(
          RepeatMode.NONE to stringResource(R.string.repeat_none),
          RepeatMode.AYAH to stringResource(R.string.repeat_ayah),
          RepeatMode.RANGE to stringResource(R.string.repeat_range),
          RepeatMode.SURAH to stringResource(R.string.repeat_surah),
        )
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeatOptions.forEach { (mode, label) ->
          FilterChip(
            selected = playbackState.repeatMode == mode,
            onClick = {
              onRepeatConfigChange(mode, playbackState.repeatTargetCount, rangeStart, rangeEnd)
            },
            label = { Text(label) },
          )
        }
      }

      if (playbackState.repeatMode == RepeatMode.AYAH || playbackState.repeatMode == RepeatMode.RANGE) {
        val countLabel =
          if (playbackState.repeatTargetCount == 0) stringResource(R.string.repeat_infinite)
          else playbackState.repeatTargetCount.toString()
        Text(
          text = stringResource(R.string.repeat_count_fmt, countLabel),
          style = MaterialTheme.typography.bodyMedium,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(2, 3, 5, 10, 0).forEach { cnt ->
            FilterChip(
              selected = playbackState.repeatTargetCount == cnt,
              onClick = {
                onRepeatConfigChange(playbackState.repeatMode, cnt, rangeStart, rangeEnd)
              },
              label = {
                Text(if (cnt == 0) stringResource(R.string.repeat_infinite) else "${cnt}x")
              },
            )
          }
        }
      }

      if (playbackState.repeatMode == RepeatMode.RANGE) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.range_from), style = MaterialTheme.typography.labelSmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
              OutlinedButton(
                onClick = { rangeStart = (rangeStart - 1).coerceAtLeast(1) },
              ) { Text("-") }
              Text(
                text = " $rangeStart ",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 6.dp),
              )
              OutlinedButton(
                onClick = {
                  rangeStart = (rangeStart + 1).coerceAtMost(rangeEnd)
                },
              ) { Text("+") }
            }
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.range_to), style = MaterialTheme.typography.labelSmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
              OutlinedButton(
                onClick = { rangeEnd = (rangeEnd - 1).coerceAtLeast(rangeStart) },
              ) { Text("-") }
              Text(
                text = " $rangeEnd ",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 6.dp),
              )
              OutlinedButton(
                onClick = { rangeEnd = (rangeEnd + 1).coerceAtMost(surahVerses) },
              ) { Text("+") }
            }
          }
        }
        Button(
          onClick = {
            onRepeatConfigChange(RepeatMode.RANGE, playbackState.repeatTargetCount, rangeStart, rangeEnd)
          },
        ) {
          Text(stringResource(R.string.apply_range))
        }
      }
    }

    // 3. Sleep Timer
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(text = stringResource(R.string.sleep_timer), style = MaterialTheme.typography.titleMedium)
        when (val t = playbackState.sleepTimerMode) {
          is SleepTimerMode.Countdown ->
            Text(
              text = stringResource(R.string.timer_remaining_fmt, formatTimeMs(t.remainingSeconds * 1000L)),
              color = MaterialTheme.colorScheme.primary,
            )
          is SleepTimerMode.EndOfSurah ->
            Text(
              text = stringResource(R.string.timer_end_of_surah),
              color = MaterialTheme.colorScheme.primary,
            )
          SleepTimerMode.Off -> Unit
        }
      }
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
          selected = playbackState.sleepTimerMode is SleepTimerMode.Off,
          onClick = { onSleepTimerChange(SleepTimerMode.Off) },
          label = { Text(stringResource(R.string.timer_off)) },
        )
        listOf(10, 15, 30, 45, 60).forEach { mins ->
          val active =
            (playbackState.sleepTimerMode as? SleepTimerMode.Countdown)?.totalSeconds == mins * 60
          FilterChip(
            selected = active,
            onClick = { onSleepTimerChange(SleepTimerMode.Countdown(mins * 60, mins * 60)) },
            label = { Text(stringResource(R.string.timer_minutes_fmt, mins)) },
          )
        }
        FilterChip(
          selected = playbackState.sleepTimerMode is SleepTimerMode.EndOfSurah,
          onClick = { onSleepTimerChange(SleepTimerMode.EndOfSurah) },
          label = { Text(stringResource(R.string.timer_end_of_surah)) },
        )
      }
    }

    Spacer(modifier = Modifier.height(24.dp))
  }
}
