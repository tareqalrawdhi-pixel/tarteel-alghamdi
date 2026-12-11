package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.Surah
import com.example.playback.PlaybackState
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.LocalTarteelColors
import java.util.Locale

fun toArabicDigits(number: Int): String {
  val arabicChars = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
  return number.toString().map { ch ->
    if (ch in '0'..'9') arabicChars[ch - '0'] else ch
  }.joinToString("")
}

fun formatTimeMs(ms: Long): String {
  val totalSec = (ms / 1000L).coerceAtLeast(0L)
  val hours = totalSec / 3600L
  val mins = (totalSec % 3600L) / 60L
  val secs = totalSec % 60L
  return if (hours > 0) {
    String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
  } else {
    String.format(Locale.US, "%02d:%02d", mins, secs)
  }
}

fun formatFileSize(bytes: Long): String {
  val mb = bytes / (1024.0 * 1024.0)
  return if (mb >= 1.0) {
    String.format(Locale.US, "%.1f MB", mb)
  } else {
    val kb = (bytes / 1024L).coerceAtLeast(1L)
    "$kb KB"
  }
}

@Composable
fun RubElHizbNumberBadge(
  number: Int,
  modifier: Modifier = Modifier,
  size: Dp = 44.dp,
  ringColor: Color = LocalTarteelColors.current.goldAccent,
  fillColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
  textColor: Color = MaterialTheme.colorScheme.onBackground,
) {
  Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.matchParentSize()) {
      val side = this.size.minDimension * 0.64f
      val topLeft = Offset((this.size.width - side) / 2f, (this.size.height - side) / 2f)
      val squareSize = Size(side, side)
      val stroke = Stroke(width = 1.6.dp.toPx())

      drawRect(color = fillColor, topLeft = topLeft, size = squareSize)
      drawRect(color = ringColor, topLeft = topLeft, size = squareSize, style = stroke)

      rotate(degrees = 45f) {
        drawRect(color = fillColor, topLeft = topLeft, size = squareSize)
        drawRect(color = ringColor, topLeft = topLeft, size = squareSize, style = stroke)
      }
    }
    Text(
      text = toArabicDigits(number),
      style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
      color = textColor,
    )
  }
}

@Composable
fun SurahHeaderBanner(
  surah: Surah,
  modifier: Modifier = Modifier,
) {
  val extra = LocalTarteelColors.current
  Column(
    modifier = modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .clip(RoundedCornerShape(18.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
          .border(1.5.dp, extra.goldAccent.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
          .padding(horizontal = 16.dp, vertical = 14.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = stringResource(R.string.surah_label_fmt, surah.nameAr),
          fontFamily = AmiriQuranFontFamily,
          fontSize = 26.sp,
          color = MaterialTheme.colorScheme.primary,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
        val placeLabel =
          if (surah.isMakki) stringResource(R.string.surah_makkah)
          else stringResource(R.string.surah_madinah)
        Text(
          text = "$placeLabel • ${stringResource(R.string.ayahs_count_fmt, surah.versesCount)}",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    if (surah.bismillahPre) {
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = stringResource(R.string.bismillah_text),
        fontFamily = AmiriQuranFontFamily,
        fontSize = 23.sp,
        lineHeight = 38.sp,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
fun MiniPlayerBar(
  playbackState: PlaybackState,
  onTogglePlayPause: () -> Unit,
  onExpandPlayer: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val surah = playbackState.currentSurah ?: return
  val reciter = playbackState.currentReciter
  val extra = LocalTarteelColors.current
  val progress =
    if (playbackState.durationMs > 0L) {
      (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 6.dp)
        .testTag("mini_player_bar")
        .clickable(onClick = onExpandPlayer),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 6.dp,
    shadowElevation = 4.dp,
    border = BorderStroke(1.dp, extra.goldAccent.copy(alpha = 0.45f)),
  ) {
    Column {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        RubElHizbNumberBadge(number = surah.id, size = 38.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${stringResource(R.string.surah_label_fmt, surah.nameAr)} • ${stringResource(R.string.ayah_number_fmt, playbackState.activeAyahNumber)}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = reciter?.name ?: stringResource(R.string.reciter_alghamdi_name),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (playbackState.isLoadingAudio) {
          CircularProgressIndicator(
            modifier = Modifier.size(28.dp),
            strokeWidth = 2.5.dp,
            color = MaterialTheme.colorScheme.primary,
          )
        } else {
          FilledIconButton(
            onClick = onTogglePlayPause,
            modifier = Modifier.size(48.dp).testTag("mini_play_pause_button"),
            shape = CircleShape,
            colors =
              IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
          ) {
            Icon(
              imageVector =
                if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
              contentDescription =
                if (playbackState.isPlaying) stringResource(R.string.pause)
                else stringResource(R.string.play),
            )
          }
        }
      }
      LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier.fillMaxWidth().height(3.dp),
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
      )
    }
  }
}
