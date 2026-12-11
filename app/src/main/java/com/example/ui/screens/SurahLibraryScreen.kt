package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.Surah
import com.example.playback.PlaybackState
import com.example.ui.SurahFilter
import com.example.ui.components.RubElHizbNumberBadge
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.LocalTarteelColors

@Composable
fun SurahLibraryScreen(
  surahs: List<Surah>,
  query: String,
  filter: SurahFilter,
  playbackState: PlaybackState,
  onQueryChange: (String) -> Unit,
  onFilterChange: (SurahFilter) -> Unit,
  onPlaySurah: (Int) -> Unit,
  onContinueListening: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val extra = LocalTarteelColors.current

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item(key = "hero_banner") {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(196.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onContinueListening)
            .testTag("hero_continue_card"),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_quran_header_1797020718808),
          contentDescription = stringResource(R.string.hero_title),
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop,
        )
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(Color(0x88071E14), Color(0xDF071E14)),
                )
              )
              .padding(18.dp),
        ) {
          Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Surface(
              shape = RoundedCornerShape(50),
              color = Color(0x33E5B95C),
              border = BorderStroke(1.dp, Color(0xFFE5B95C)),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Rounded.OfflinePin,
                  contentDescription = null,
                  tint = Color(0xFFE5B95C),
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = stringResource(R.string.offline_ready_badge),
                  style = MaterialTheme.typography.labelSmall,
                  color = Color(0xFFFDF3D7),
                )
              }
            }

            Column {
              Text(
                text = stringResource(R.string.hero_title),
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = stringResource(R.string.hero_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFE3ECE6),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Spacer(modifier = Modifier.height(10.dp))
              Button(
                onClick = onContinueListening,
                modifier = Modifier.testTag("continue_listening_button"),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFE5B95C),
                    contentColor = Color(0xFF1A1405),
                  ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.PlayArrow,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                val surahName = playbackState.currentSurah?.nameAr
                val label =
                  if (surahName != null) {
                    "${stringResource(R.string.continue_listening)} • $surahName"
                  } else {
                    stringResource(R.string.continue_listening)
                  }
                Text(text = label, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }
    }

    item(key = "search_bar") {
      OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth().testTag("surah_search_input"),
        placeholder = { Text(stringResource(R.string.search_surahs_hint)) },
        leadingIcon = {
          Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
        },
        trailingIcon = {
          if (query.isNotEmpty()) {
            IconButton(onClick = { onQueryChange("") }) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.close),
              )
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
      )
    }

    item(key = "filter_chips") {
      val chips =
        listOf(
          SurahFilter.ALL to stringResource(R.string.filter_all),
          SurahFilter.MAKKAH to stringResource(R.string.filter_makkah),
          SurahFilter.MADINAH to stringResource(R.string.filter_madinah),
          SurahFilter.BOOKMARKED to stringResource(R.string.filter_bookmarked),
        )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(chips) { (itemFilter, title) ->
          FilterChip(
            selected = filter == itemFilter,
            onClick = { onFilterChange(itemFilter) },
            label = { Text(title) },
            modifier = Modifier.testTag("surah_filter_${itemFilter.name.lowercase()}"),
          )
        }
      }
    }

    items(surahs, key = { it.id }) { surah ->
      val isActive = playbackState.currentSurah?.id == surah.id
      Card(
        modifier =
          Modifier.fillMaxWidth()
            .testTag("surah_item_${surah.id}")
            .clickable { onPlaySurah(surah.id) },
        shape = RoundedCornerShape(18.dp),
        colors =
          CardDefaults.cardColors(
            containerColor =
              if (isActive) extra.activeAyahBackground else MaterialTheme.colorScheme.surface,
          ),
        border =
          if (isActive) BorderStroke(1.5.dp, extra.activeAyahBorder)
          else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          RubElHizbNumberBadge(number = surah.id, size = 46.dp)
          Spacer(modifier = Modifier.width(14.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.surah_label_fmt, surah.nameAr),
              fontFamily = AmiriQuranFontFamily,
              fontSize = 21.sp,
              color = MaterialTheme.colorScheme.onSurface,
            )
            val place =
              if (surah.isMakki) stringResource(R.string.surah_makkah)
              else stringResource(R.string.surah_madinah)
            Text(
              text = "${surah.nameSimple} • $place • ${stringResource(R.string.ayahs_count_fmt, surah.versesCount)}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          FilledTonalIconButton(
            onClick = { onPlaySurah(surah.id) },
            modifier = Modifier.size(48.dp).testTag("play_surah_${surah.id}"),
            shape = CircleShape,
          ) {
            Icon(
              imageVector = Icons.Rounded.PlayArrow,
              contentDescription = stringResource(R.string.play),
            )
          }
        }
      }
    }
  }
}
