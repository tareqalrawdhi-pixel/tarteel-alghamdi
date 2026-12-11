package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DownloadedSurahEntity
import com.example.model.DownloadStatus
import com.example.model.Reciter
import com.example.model.Surah
import com.example.ui.components.formatFileSize

@Composable
fun DownloadsScreen(
  downloads: List<DownloadedSurahEntity>,
  surahs: List<Surah>,
  reciters: List<Reciter>,
  onPlayDownloadedSurah: (Reciter, Int) -> Unit,
  onRetryDownload: (Reciter, Int) -> Unit,
  onDeleteDownload: (String, Int) -> Unit,
  onClearReciterDownloads: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val surahMap = remember(surahs) { surahs.associateBy { it.id } }
  val reciterMap = remember(reciters) { reciters.associateBy { it.id } }
  val totalBytes = remember(downloads) { downloads.sumOf { it.fileSizeBytes } }
  val grouped = remember(downloads) { downloads.groupBy { it.reciterId } }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "bundled_summary") {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.OfflinePin,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(34.dp),
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.reciter_alghamdi_name),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "${stringResource(R.string.bundled_offline_tag)} • 114 / 114",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
              text = stringResource(R.string.storage_used_fmt, formatFileSize(totalBytes)),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    if (downloads.isEmpty()) {
      item(key = "empty_downloads") {
        Card(
          modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(
              imageVector = Icons.Rounded.CloudDone,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(48.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = stringResource(R.string.downloads_empty_title),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = stringResource(R.string.downloads_empty_desc),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      grouped.forEach { (reciterId, itemsList) ->
        item(key = "group_header_$reciterId") {
          Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = itemsList.firstOrNull()?.reciterName ?: reciterId,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.weight(1f),
            )
            TextButton(
              onClick = { onClearReciterDownloads(reciterId) },
              modifier = Modifier.testTag("clear_reciter_$reciterId"),
            ) {
              Text(stringResource(R.string.clear_reciter_downloads))
            }
          }
        }

        items(itemsList, key = { "${it.reciterId}:${it.surahId}" }) { item ->
          val surah = surahMap[item.surahId]
          val reciter = reciterMap[item.reciterId]
          val status = DownloadStatus.fromKey(item.status)
          Card(
            modifier = Modifier.fillMaxWidth().testTag("download_item_${item.reciterId}_${item.surahId}"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${item.surahId}. ${surah?.nameAr ?: ""}",
                    style = MaterialTheme.typography.titleMedium,
                  )
                  val subText =
                    when (status) {
                      DownloadStatus.COMPLETED ->
                        "${stringResource(R.string.downloaded)} • ${formatFileSize(item.fileSizeBytes)}"
                      DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED ->
                        stringResource(R.string.downloading_pct_fmt, item.progressPercent)
                      DownloadStatus.FAILED -> stringResource(R.string.error_loading_reciters)
                      DownloadStatus.NOT_DOWNLOADED -> ""
                    }
                  Text(
                    text = subText,
                    style = MaterialTheme.typography.bodyMedium,
                    color =
                      if (status == DownloadStatus.FAILED) MaterialTheme.colorScheme.error
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }

                if (status == DownloadStatus.COMPLETED && reciter != null) {
                  Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                  )
                  IconButton(
                    onClick = { onPlayDownloadedSurah(reciter, item.surahId) },
                    modifier = Modifier.size(48.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.PlayArrow,
                      contentDescription = stringResource(R.string.play),
                    )
                  }
                } else if (status == DownloadStatus.FAILED && reciter != null) {
                  IconButton(
                    onClick = { onRetryDownload(reciter, item.surahId) },
                    modifier = Modifier.size(48.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Refresh,
                      contentDescription = stringResource(R.string.retry_download),
                    )
                  }
                }

                IconButton(
                  onClick = { onDeleteDownload(item.reciterId, item.surahId) },
                  modifier = Modifier.size(48.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.delete_download),
                  )
                }
              }

              if (status == DownloadStatus.DOWNLOADING || status == DownloadStatus.QUEUED) {
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                  progress = { (item.progressPercent / 100f).coerceIn(0f, 1f) },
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
