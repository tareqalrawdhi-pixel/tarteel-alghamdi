package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadDao {
  @Query("SELECT * FROM downloaded_surahs ORDER BY updatedAtMillis DESC")
  fun observeAllDownloads(): Flow<List<DownloadedSurahEntity>>

  @Query("SELECT * FROM downloaded_surahs WHERE reciterId = :reciterId ORDER BY surahId ASC")
  fun observeDownloadsForReciter(reciterId: String): Flow<List<DownloadedSurahEntity>>

  @Query("SELECT * FROM downloaded_surahs WHERE reciterId = :reciterId AND surahId = :surahId LIMIT 1")
  suspend fun getDownload(reciterId: String, surahId: Int): DownloadedSurahEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: DownloadedSurahEntity)

  @Query("DELETE FROM downloaded_surahs WHERE reciterId = :reciterId AND surahId = :surahId")
  suspend fun deleteOne(reciterId: String, surahId: Int)

  @Query("DELETE FROM downloaded_surahs WHERE reciterId = :reciterId")
  suspend fun deleteForReciter(reciterId: String)
}

@Dao
interface BookmarkDao {
  @Query("SELECT * FROM bookmarks ORDER BY createdAtMillis DESC")
  fun observeAllBookmarks(): Flow<List<BookmarkEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(bookmark: BookmarkEntity)

  @Query("DELETE FROM bookmarks WHERE `key` = :key")
  suspend fun deleteByKey(key: String)
}

@Dao
interface ReciterCacheDao {
  @Query("SELECT * FROM cached_reciters ORDER BY sourceKey ASC, name ASC")
  fun observeAll(): Flow<List<CachedReciterEntity>>

  @Query("SELECT * FROM cached_reciters WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): CachedReciterEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(reciters: List<CachedReciterEntity>)
}
