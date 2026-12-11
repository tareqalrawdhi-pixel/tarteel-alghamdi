package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DownloadedSurahEntity
import com.example.model.DownloadStatus
import com.example.model.RecitationSource
import com.example.model.Reciter
import com.example.model.Surah
import com.example.ui.CatalogUiState
import com.example.ui.SourceFilter
import com.example.ui.theme.LocalTarteelColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecitersScreen(
  reciters: List<Reciter>,
  surahs: List<Surah>,
  downloads: List<DownloadedSurahEntity>,
  catalogState: CatalogUiState,
  activeReciterId: String?,
  onSearchQueryChange: (String) -> Unit,
  onSourceFilterChange: (SourceFilter) -> Unit,
  onRefreshCatalog: () -> Unit,
  onUseReciter: (Reciter) -> Unit,
  onDownloadSurah: (Reciter, Int) -> Unit,
  onDownloadAllForReciter: (Reciter) -> Unit,
  onDeleteDownload: (String, Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  var downloadSheetReciter by remember { mutableStateOf<Reciter?>(null) }
  val extra = LocalTarteelColors.current
  val downloadsByKey =
    remember(downloads) { downloads.associateBy { "${it.reciterId}:${it.surahId}" } }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item(key = "header") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = stringResource(R.string.reciters_trusted_sources),
          style = MaterialTheme.typography.titleMedium,
          modifier = Modifier.weight(1f),
        )
        IconButton(
          onClick = onRefreshCatalog,
          modifier = Modifier.size(48.dp).testTag("refresh_reciters_button"),
        ) {
          if (catalogState.isLoading) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
          } else {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = stringResource(R.string.retry),
            )
          }
        }
      }
    }

    item(key = "search") {
      OutlinedTextField(
        value = catalogState.searchQuery,
        onValueChange = onSearchQueryChange,
        modifier = Modifier.fillMaxWidth().testTag("reciter_search_input"),
        placeholder = { Text(stringResource(R.string.search_reciters_hint)) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
          if (catalogState.searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchQueryChange("") }) {
              Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close))
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
      )
    }

    item(key = "source_filters") {
      val sources =
        listOf(
          SourceFilter.ALL to stringResource(R.string.source_all),
          SourceFilter.MP3QURAN to stringResource(R.string.source_mp3quran),
          SourceFilter.QURAN_COM to stringResource(R.string.source_quran_com),
        )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(sources) { (sf, label) ->
          FilterChip(
            selected = catalogState.sourceFilter == sf,
            onClick = { onSourceFilterChange(sf) },
            label = { Text(label) },
          )
        }
      }
    }

    if (catalogState.errorMessage != null && reciters.size <= 1) {
      item(key = "error_card") {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
          shape = RoundedCornerShape(16.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.error_loading_reciters),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onRefreshCatalog) {
              Text(stringResource(R.string.retry))
            }
          }
        }
      }
    }

    items(reciters, key = { it.id }) { reciter ->
      val isSelected = reciter.id == activeReciterId
      val downloadedCount =
        downloads.count {
          it.reciterId == reciter.id && it.status == DownloadStatus.COMPLETED.key
        }

      Card(
        modifier = Modifier.fillMaxWidth().testTag("reciter_card_${reciter.id}"),
        shape = RoundedCornerShape(18.dp),
        colors =
          CardDefaults.cardColors(
            containerColor =
              if (isSelected) extra.activeAyahBackground else MaterialTheme.colorScheme.surface,
          ),
        border =
          if (isSelected) BorderStroke(1.5.dp, extra.activeAyahBorder)
          else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = reciter.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = "${reciter.riwayah} • ${stringResource(R.string.surahs_count_available_fmt, reciter.surahIds.size)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
              shape = RoundedCornerShape(50),
              color =
                if (reciter.isBundled) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.secondaryContainer,
            ) {
              Text(
                text =
                  when (reciter.source) {
                    RecitationSource.BUNDLED_ALGHAMDI -> stringResource(R.string.bundled_offline_tag)
                    RecitationSource.MP3QURAN -> stringResource(R.string.source_mp3quran)
                    RecitationSource.QURAN_COM -> stringResource(R.string.source_quran_com)
                  },
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = if (reciter.supportsAyahSync) Icons.Rounded.Sync else Icons.Rounded.GraphicEq,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
              tint =
                if (reciter.supportsAyahSync) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text =
                if (reciter.supportsAyahSync) stringResource(R.string.sync_supported)
                else stringResource(R.string.audio_only),
              style = MaterialTheme.typography.labelSmall,
              color =
                if (reciter.supportsAyahSync) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (downloadedCount > 0 && !reciter.isBundled) {
              Text(
                text = "• ${stringResource(R.string.downloaded)}: $downloadedCount",
                style = MaterialTheme.typography.labelSmall,
                color = extra.goldAccent,
              )
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = { onUseReciter(reciter) },
              modifier = Modifier.weight(1f).testTag("use_reciter_${reciter.id}"),
            ) {
              Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(stringResource(R.string.use_reciter), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            if (reciter.isBundled) {
              AssistChip(
                onClick = { onUseReciter(reciter) },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Rounded.OfflinePin,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                },
                label = { Text("114 / 114") },
              )
            } else {
              OutlinedButton(
                onClick = { downloadSheetReciter = reciter },
                modifier = Modifier.testTag("manage_downloads_${reciter.id}"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.CloudDownload,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.download_surah))
              }
            }
          }
        }
      }
    }
  }

  val targetReciter = downloadSheetReciter
  if (targetReciter != null) {
    ModalBottomSheet(onDismissRequest = { downloadSheetReciter = null }) {
      val availableSurahs =
        remember(surahs, targetReciter) {
          val idSet = targetReciter.surahIds.toSet()
          surahs.filter { it.id in idSet }
        }

      Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = targetReciter.name,
              style = MaterialTheme.typography.titleLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = targetReciter.riwayah,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Button(
            onClick = { onDownloadAllForReciter(targetReciter) },
            modifier = Modifier.testTag("download_all_surahs_button"),
          ) {
            Text(stringResource(R.string.download_all))
          }
        }
        Spacer(modifier = Modifier.height(12.dp))
        LazyColumn(
          modifier = Modifier.fillMaxWidth().height(420.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          contentPadding = PaddingValues(bottom = 24.dp),
        ) {
          items(availableSurahs, key = { it.id }) { surah ->
            val dl = downloadsByKey["${targetReciter.id}:${surah.id}"]
            val status = DownloadStatus.fromKey(dl?.status)
            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
            ) {
              Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "${surah.id}. ${surah.nameAr}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                  )
                  when (status) {
                    DownloadStatus.NOT_DOWNLOADED, DownloadStatus.FAILED -> {
                      IconButton(
                        onClick = { onDownloadSurah(targetReciter, surah.id) },
                        modifier = Modifier.size(48.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.Download,
                          contentDescription = stringResource(R.string.download_surah),
                        )
                      }
                    }
                    DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING -> {
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                          text = stringResource(R.string.downloading_pct_fmt, dl?.progressPercent ?: 0),
                          style = MaterialTheme.typography.labelSmall,
                        )
                        IconButton(
                          onClick = { onDeleteDownload(targetReciter.id, surah.id) },
                          modifier = Modifier.size(48.dp),
                        ) {
                          Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cancel_download),
                          )
                        }
                      }
                    }
                    DownloadStatus.COMPLETED -> {
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                          imageVector = Icons.Rounded.CheckCircle,
                          contentDescription = stringResource(R.string.downloaded),
                          tint = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.size(20.dp),
                        )
                        IconButton(
                          onClick = { onDeleteDownload(targetReciter.id, surah.id) },
                          modifier = Modifier.size(48.dp),
                        ) {
                          Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = stringResource(R.string.delete_download),
                          )
                        }
                      }
                    }
                  }
                }
                if (status == DownloadStatus.DOWNLOADING || status == DownloadStatus.QUEUED) {
                  LinearProgressIndicator(
                    progress = { ((dl?.progressPercent ?: 0) / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
