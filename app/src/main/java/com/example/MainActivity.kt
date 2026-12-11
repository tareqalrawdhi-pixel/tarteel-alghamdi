package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.MainViewModel
import com.example.ui.components.MiniPlayerBar
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.PlayerReaderScreen
import com.example.ui.screens.RecitersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SurahLibraryScreen
import com.example.ui.theme.TarteelTheme

object AppRoutes {
  const val ROUTE_SURAHS = "surahs"
  const val ROUTE_PLAYER = "player"
  const val ROUTE_RECITERS = "reciters"
  const val ROUTE_DOWNLOADS = "downloads"
  const val ROUTE_SETTINGS = "settings"
}

private data class NavTab(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

class MainActivity : AppCompatActivity() {

  private val viewModel: MainViewModel by viewModels {
    MainViewModel.Factory((application as TarteelApplication).container)
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent { TarteelApp(viewModel = viewModel) }
  }
}

@Composable
fun TarteelApp(viewModel: MainViewModel) {
  val settings by viewModel.userSettings.collectAsStateWithLifecycle()
  val currentLanguage by viewModel.currentLanguage.collectAsStateWithLifecycle()
  val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
  val filteredSurahs by viewModel.filteredSurahs.collectAsStateWithLifecycle()
  val allSurahs by viewModel.surahs.collectAsStateWithLifecycle()
  val surahQuery by viewModel.surahQuery.collectAsStateWithLifecycle()
  val surahFilter by viewModel.surahFilter.collectAsStateWithLifecycle()
  val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
  val reciters by viewModel.filteredReciters.collectAsStateWithLifecycle()
  val allReciters by viewModel.reciters.collectAsStateWithLifecycle()
  val catalogState by viewModel.catalogState.collectAsStateWithLifecycle()
  val downloads by viewModel.allDownloads.collectAsStateWithLifecycle()

  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route

  val tabs =
    listOf(
      NavTab(
        AppRoutes.ROUTE_SURAHS,
        R.string.nav_surahs,
        Icons.Rounded.MenuBook,
        Icons.Outlined.MenuBook,
      ),
      NavTab(
        AppRoutes.ROUTE_PLAYER,
        R.string.nav_player,
        Icons.Rounded.GraphicEq,
        Icons.Outlined.GraphicEq,
      ),
      NavTab(
        AppRoutes.ROUTE_RECITERS,
        R.string.nav_reciters,
        Icons.Rounded.LibraryMusic,
        Icons.Outlined.LibraryMusic,
      ),
      NavTab(
        AppRoutes.ROUTE_DOWNLOADS,
        R.string.nav_downloads,
        Icons.Rounded.CloudDownload,
        Icons.Outlined.CloudDownload,
      ),
      NavTab(
        AppRoutes.ROUTE_SETTINGS,
        R.string.nav_settings,
        Icons.Rounded.Settings,
        Icons.Outlined.Settings,
      ),
    )

  fun navigateToTab(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  TarteelTheme(themeId = settings.themeId, language = currentLanguage) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useNavRail = maxWidth >= 600.dp

      Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.statusBars,
        bottomBar = {
          if (!useNavRail) {
            Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
              if (currentRoute != AppRoutes.ROUTE_PLAYER) {
                MiniPlayerBar(
                  playbackState = playbackState,
                  onTogglePlayPause = viewModel::togglePlayPause,
                  onExpandPlayer = { navigateToTab(AppRoutes.ROUTE_PLAYER) },
                )
              }
              NavigationBar(windowInsets = WindowInsets(0, 0, 0, 0)) {
                tabs.forEach { tab ->
                  val selected =
                    navBackStackEntry?.destination?.hierarchy?.any { it.route == tab.route } == true
                  NavigationBarItem(
                    selected = selected,
                    onClick = { navigateToTab(tab.route) },
                    modifier = Modifier.testTag("nav_tab_${tab.route}"),
                    icon = {
                      Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = stringResource(tab.labelRes),
                      )
                    },
                    label = {
                      Text(
                        text = stringResource(tab.labelRes),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    },
                  )
                }
              }
            }
          }
        },
      ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          if (useNavRail) {
            NavigationRail(modifier = Modifier.fillMaxHeight()) {
              tabs.forEach { tab ->
                val selected =
                  navBackStackEntry?.destination?.hierarchy?.any { it.route == tab.route } == true
                NavigationRailItem(
                  selected = selected,
                  onClick = { navigateToTab(tab.route) },
                  modifier = Modifier.testTag("nav_rail_${tab.route}"),
                  icon = {
                    Icon(
                      imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                      contentDescription = stringResource(tab.labelRes),
                    )
                  },
                  label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                )
              }
            }
          }

          Box(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            contentAlignment = Alignment.TopCenter,
          ) {
            Column(modifier = Modifier.fillMaxSize().widthIn(max = 840.dp)) {
              NavHost(
                navController = navController,
                startDestination = AppRoutes.ROUTE_SURAHS,
                modifier = Modifier.weight(1f).fillMaxWidth(),
              ) {
                composable(AppRoutes.ROUTE_SURAHS) {
                  SurahLibraryScreen(
                    surahs = filteredSurahs,
                    query = surahQuery,
                    filter = surahFilter,
                    playbackState = playbackState,
                    onQueryChange = viewModel::setSurahQuery,
                    onFilterChange = viewModel::setSurahFilter,
                    onPlaySurah = { surahId ->
                      viewModel.playSurah(surahId)
                      navigateToTab(AppRoutes.ROUTE_PLAYER)
                    },
                    onContinueListening = {
                      if (!playbackState.isPlaying && playbackState.currentSurah != null) {
                        viewModel.togglePlayPause()
                      }
                      navigateToTab(AppRoutes.ROUTE_PLAYER)
                    },
                  )
                }

                composable(AppRoutes.ROUTE_PLAYER) {
                  PlayerReaderScreen(
                    playbackState = playbackState,
                    userSettings = settings,
                    bookmarks = bookmarks,
                    onReadingModeChange = viewModel::setReadingMode,
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onSeekToPosition = viewModel::seekToPosition,
                    onSeekToAyah = viewModel::seekToAyah,
                    onNextAyah = viewModel::nextAyah,
                    onPreviousAyah = viewModel::previousAyah,
                    onToggleBookmark = viewModel::toggleBookmark,
                    onPlaybackSpeedChange = viewModel::setPlaybackSpeed,
                    onRepeatConfigChange = viewModel::setRepeatConfig,
                    onSleepTimerChange = viewModel::setSleepTimer,
                    onOpenRecitersTab = { navigateToTab(AppRoutes.ROUTE_RECITERS) },
                  )
                }

                composable(AppRoutes.ROUTE_RECITERS) {
                  RecitersScreen(
                    reciters = reciters,
                    surahs = allSurahs,
                    downloads = downloads,
                    catalogState = catalogState,
                    activeReciterId = playbackState.currentReciter?.id,
                    onSearchQueryChange = viewModel::setReciterSearchQuery,
                    onSourceFilterChange = viewModel::setSourceFilter,
                    onRefreshCatalog = viewModel::refreshRecitersCatalog,
                    onUseReciter = { reciter ->
                      viewModel.selectAndPlayReciter(reciter)
                      navigateToTab(AppRoutes.ROUTE_PLAYER)
                    },
                    onDownloadSurah = viewModel::downloadSurah,
                    onDownloadAllForReciter = viewModel::downloadAllForReciter,
                    onDeleteDownload = viewModel::deleteOrCancelDownload,
                  )
                }

                composable(AppRoutes.ROUTE_DOWNLOADS) {
                  DownloadsScreen(
                    downloads = downloads,
                    surahs = allSurahs,
                    reciters = allReciters,
                    onPlayDownloadedSurah = { reciter, surahId ->
                      viewModel.selectAndPlayReciter(reciter, surahId)
                      navigateToTab(AppRoutes.ROUTE_PLAYER)
                    },
                    onRetryDownload = viewModel::downloadSurah,
                    onDeleteDownload = viewModel::deleteOrCancelDownload,
                    onClearReciterDownloads = viewModel::clearReciterDownloads,
                  )
                }

                composable(AppRoutes.ROUTE_SETTINGS) {
                  SettingsScreen(
                    userSettings = settings,
                    currentLanguage = currentLanguage,
                    onThemeSelect = viewModel::setTheme,
                    onLanguageSelect = viewModel::setLanguage,
                    onFontSizeChange = viewModel::setFontSizeSp,
                    onAutoScrollChange = viewModel::setAutoScroll,
                  )
                }
              }

              if (useNavRail && currentRoute != AppRoutes.ROUTE_PLAYER) {
                MiniPlayerBar(
                  playbackState = playbackState,
                  onTogglePlayPause = viewModel::togglePlayPause,
                  onExpandPlayer = { navigateToTab(AppRoutes.ROUTE_PLAYER) },
                )
              }
            }
          }
        }
      }
    }
  }
}
