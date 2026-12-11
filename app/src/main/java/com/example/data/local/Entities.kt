package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "downloaded_surahs", primaryKeys = ["reciterId", "surahId"])
data class DownloadedSurahEntity(
  val reciterId: String,
  val reciterName: String,
  val sourceKey: String,
  val surahId: Int,
  val localAudioPath: String,
  val localTimingPath: String?,
  val fileSizeBytes: Long,
  val status: String,
  val progressPercent: Int,
  val updatedAtMillis: Long,
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
  @PrimaryKey val key: String, // "{surahId}:{ayahNumber}"
  val surahId: Int,
  val ayahNumber: Int,
  val createdAtMillis: Long,
)

@Entity(tableName = "cached_reciters")
data class CachedReciterEntity(
  @PrimaryKey val id: String,
  val remoteId: Int,
  val name: String,
  val riwayah: String,
  val sourceKey: String,
  val serverUrl: String,
  val surahIdsCsv: String,
  val supportsAyahSync: Boolean,
  val timingReadId: Int?,
  val cachedAtMillis: Long,
)
