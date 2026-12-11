package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [DownloadedSurahEntity::class, BookmarkEntity::class, CachedReciterEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun downloadDao(): DownloadDao

  abstract fun bookmarkDao(): BookmarkDao

  abstract fun reciterCacheDao(): ReciterCacheDao

  companion object {
    fun build(context: Context): AppDatabase =
      Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "tarteel_quran.db")
        .fallbackToDestructiveMigration()
        .build()
  }
}
