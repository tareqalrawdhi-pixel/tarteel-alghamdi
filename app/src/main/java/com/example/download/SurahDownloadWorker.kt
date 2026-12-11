package com.example.download

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.example.R
import com.example.TarteelApplication
import com.example.data.local.DownloadedSurahEntity
import com.example.model.DownloadStatus
import com.example.model.RecitationSource
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request

class SurahDownloadWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  companion object {
    const val KEY_RECITER_ID = "reciter_id"
    const val KEY_SURAH_ID = "surah_id"
    private const val CHANNEL_ID = "tarteel_downloads"
  }

  override suspend fun doWork(): Result =
    withContext(Dispatchers.IO) {
      val reciterId = inputData.getString(KEY_RECITER_ID) ?: return@withContext Result.failure()
      val surahId = inputData.getInt(KEY_SURAH_ID, -1)
      if (surahId !in 1..114) return@withContext Result.failure()

      val container = (applicationContext as TarteelApplication).container
      val reciter =
        container.reciterCatalogRepository.getReciterById(reciterId)
          ?: return@withContext Result.failure()
      val downloadDao = container.database.downloadDao()

      val baseDir = File(applicationContext.filesDir, "reciters/$reciterId").apply { mkdirs() }
      val padded = surahId.toString().padStart(3, '0')
      val finalAudioFile = File(baseDir, "$padded.mp3")
      val tempAudioFile = File(baseDir, "$padded.mp3.part")
      val timingFile = File(baseDir, "$padded.timing.json")

      try {
        setForeground(createForegroundInfo(reciter.name, surahId, 0))
      } catch (_: Exception) {
        // Foreground promotion may fail if notifications are denied; continue download safely
      }

      downloadDao.upsert(
        DownloadedSurahEntity(
          reciterId = reciterId,
          reciterName = reciter.name,
          sourceKey = reciter.source.key,
          surahId = surahId,
          localAudioPath = finalAudioFile.absolutePath,
          localTimingPath = null,
          fileSizeBytes = 0L,
          status = DownloadStatus.DOWNLOADING.key,
          progressPercent = 0,
          updatedAtMillis = System.currentTimeMillis(),
        )
      )

      return@withContext try {
        val (remoteAudioUrl, resolvedTiming) =
          container.reciterCatalogRepository.resolveAudioAndTiming(
            reciter = reciter,
            surahId = surahId,
            localAudioPath = null,
            localTimingPath = null,
          )

        if (remoteAudioUrl.isNullOrBlank() || reciter.source == RecitationSource.BUNDLED_ALGHAMDI) {
          throw IllegalStateException("Invalid remote audio URL")
        }

        if (resolvedTiming != null) {
          timingFile.writeText(container.reciterCatalogRepository.serializeTiming(resolvedTiming))
        }

        val request = Request.Builder().url(remoteAudioUrl).build()
        container.okHttpClient.newCall(request).execute().use { response ->
          if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}")
          val body = response.body ?: throw IllegalStateException("Empty body")
          val totalBytes = body.contentLength()
          var downloaded = 0L
          var lastReportedPct = -1

          body.byteStream().use { input ->
            FileOutputStream(tempAudioFile).use { output ->
              val buffer = ByteArray(16 * 1024)
              while (true) {
                if (isStopped) {
                  tempAudioFile.delete()
                  return@withContext Result.failure()
                }
                val read = input.read(buffer)
                if (read == -1) break
                output.write(buffer, 0, read)
                downloaded += read

                val pct =
                  if (totalBytes > 0) ((downloaded * 100) / totalBytes).toInt().coerceIn(0, 99)
                  else 50
                if (pct - lastReportedPct >= 5) {
                  lastReportedPct = pct
                  downloadDao.upsert(
                    DownloadedSurahEntity(
                      reciterId = reciterId,
                      reciterName = reciter.name,
                      sourceKey = reciter.source.key,
                      surahId = surahId,
                      localAudioPath = finalAudioFile.absolutePath,
                      localTimingPath = timingFile.takeIf { it.exists() }?.absolutePath,
                      fileSizeBytes = downloaded,
                      status = DownloadStatus.DOWNLOADING.key,
                      progressPercent = pct,
                      updatedAtMillis = System.currentTimeMillis(),
                    )
                  )
                }
              }
            }
          }
        }

        if (finalAudioFile.exists()) finalAudioFile.delete()
        if (!tempAudioFile.renameTo(finalAudioFile)) {
          tempAudioFile.copyTo(finalAudioFile, overwrite = true)
          tempAudioFile.delete()
        }

        downloadDao.upsert(
          DownloadedSurahEntity(
            reciterId = reciterId,
            reciterName = reciter.name,
            sourceKey = reciter.source.key,
            surahId = surahId,
            localAudioPath = finalAudioFile.absolutePath,
            localTimingPath = timingFile.takeIf { it.exists() }?.absolutePath,
            fileSizeBytes = finalAudioFile.length(),
            status = DownloadStatus.COMPLETED.key,
            progressPercent = 100,
            updatedAtMillis = System.currentTimeMillis(),
          )
        )
        Result.success()
      } catch (e: Exception) {
        tempAudioFile.delete()
        downloadDao.upsert(
          DownloadedSurahEntity(
            reciterId = reciterId,
            reciterName = reciter.name,
            sourceKey = reciter.source.key,
            surahId = surahId,
            localAudioPath = finalAudioFile.absolutePath,
            localTimingPath = null,
            fileSizeBytes = 0L,
            status = DownloadStatus.FAILED.key,
            progressPercent = 0,
            updatedAtMillis = System.currentTimeMillis(),
          )
        )
        Result.failure()
      }
    }

  private fun createForegroundInfo(reciterName: String, surahId: Int, progress: Int): ForegroundInfo {
    val manager =
      applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
          CHANNEL_ID,
          applicationContext.getString(R.string.nav_downloads),
          NotificationManager.IMPORTANCE_LOW,
        )
      manager.createNotificationChannel(channel)
    }
    val notification =
      NotificationCompat.Builder(applicationContext, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle(reciterName)
        .setContentText(applicationContext.getString(R.string.downloading_pct_fmt, progress) + " • #$surahId")
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .build()

    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      ForegroundInfo(
        surahId + 10000,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
      )
    } else {
      ForegroundInfo(surahId + 10000, notification)
    }
  }
}
