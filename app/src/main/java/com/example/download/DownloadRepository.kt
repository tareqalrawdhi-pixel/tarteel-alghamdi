package com.example.download

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.data.local.DownloadDao
import com.example.data.local.DownloadedSurahEntity
import com.example.model.DownloadStatus
import com.example.model.Reciter
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class DownloadRepository(
  private val context: Context,
  private val downloadDao: DownloadDao,
) {
  private val workManager = WorkManager.getInstance(context)

  fun observeAllDownloads(): Flow<List<DownloadedSurahEntity>> = downloadDao.observeAllDownloads()

  fun observeDownloadsForReciter(reciterId: String): Flow<List<DownloadedSurahEntity>> =
    downloadDao.observeDownloadsForReciter(reciterId)

  suspend fun getDownload(reciterId: String, surahId: Int): DownloadedSurahEntity? =
    downloadDao.getDownload(reciterId, surahId)

  suspend fun enqueueSurahDownload(reciter: Reciter, surahId: Int) {
    if (reciter.isBundled) return
    val baseDir = File(context.filesDir, "reciters/${reciter.id}")
    val padded = surahId.toString().padStart(3, '0')
    val audioPath = File(baseDir, "$padded.mp3").absolutePath

    downloadDao.upsert(
      DownloadedSurahEntity(
        reciterId = reciter.id,
        reciterName = reciter.name,
        sourceKey = reciter.source.key,
        surahId = surahId,
        localAudioPath = audioPath,
        localTimingPath = null,
        fileSizeBytes = 0L,
        status = DownloadStatus.QUEUED.key,
        progressPercent = 0,
        updatedAtMillis = System.currentTimeMillis(),
      )
    )

    val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
    val request =
      OneTimeWorkRequestBuilder<SurahDownloadWorker>()
        .setConstraints(constraints)
        .setInputData(
          workDataOf(
            SurahDownloadWorker.KEY_RECITER_ID to reciter.id,
            SurahDownloadWorker.KEY_SURAH_ID to surahId,
          )
        )
        .addTag("reciter_${reciter.id}")
        .build()

    workManager.enqueueUniqueWork(
      uniqueWorkName(reciter.id, surahId),
      ExistingWorkPolicy.REPLACE,
      request,
    )
  }

  suspend fun enqueueSurahsBatch(reciter: Reciter, surahIds: List<Int>) {
    surahIds.forEach { surahId ->
      val existing = downloadDao.getDownload(reciter.id, surahId)
      if (existing?.status != DownloadStatus.COMPLETED.key) {
        enqueueSurahDownload(reciter, surahId)
      }
    }
  }

  suspend fun cancelAndDeleteSurah(reciterId: String, surahId: Int) {
    workManager.cancelUniqueWork(uniqueWorkName(reciterId, surahId))
    val entity = downloadDao.getDownload(reciterId, surahId)
    withContext(Dispatchers.IO) {
      entity?.localAudioPath?.let { File(it).delete() }
      entity?.localTimingPath?.let { File(it).delete() }
    }
    downloadDao.deleteOne(reciterId, surahId)
  }

  suspend fun clearReciterDownloads(reciterId: String) {
    workManager.cancelAllWorkByTag("reciter_$reciterId")
    withContext(Dispatchers.IO) {
      File(context.filesDir, "reciters/$reciterId").deleteRecursively()
    }
    downloadDao.deleteForReciter(reciterId)
  }

  private fun uniqueWorkName(reciterId: String, surahId: Int): String = "dl_${reciterId}_$surahId"
}
