package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.local.BundledQuranRepository
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.NetworkModule
import com.example.data.remote.ReciterCatalogRepository
import com.example.download.DownloadRepository
import com.example.playback.QuranPlayerManager
import okhttp3.OkHttpClient

class AppContainer(application: Application) {
  val okHttpClient: OkHttpClient = NetworkModule.okHttpClient
  val database: AppDatabase = AppDatabase.build(application)
  val preferencesRepository: UserPreferencesRepository = UserPreferencesRepository(application)
  val bundledQuranRepository: BundledQuranRepository = BundledQuranRepository(application)
  val downloadRepository: DownloadRepository =
    DownloadRepository(application, database.downloadDao())
  val reciterCatalogRepository: ReciterCatalogRepository =
    ReciterCatalogRepository(
      context = application,
      mp3QuranApi = NetworkModule.mp3QuranApi,
      quranComApi = NetworkModule.quranComApi,
      reciterCacheDao = database.reciterCacheDao(),
      bundledQuranRepository = bundledQuranRepository,
    )
  val playerManager: QuranPlayerManager =
    QuranPlayerManager(
      context = application,
      bundledQuranRepository = bundledQuranRepository,
      reciterCatalogRepository = reciterCatalogRepository,
      downloadRepository = downloadRepository,
      preferencesRepository = preferencesRepository,
    )
}

class TarteelApplication : Application() {
  lateinit var container: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
    container.playerManager.initialize()
  }
}
