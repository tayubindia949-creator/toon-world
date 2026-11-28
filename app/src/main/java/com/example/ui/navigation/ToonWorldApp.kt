package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.i18n.LocalToonStrings
import com.example.i18n.ToonStrings
import com.example.ui.ToonWorldUiState
import com.example.ui.ToonWorldViewModel
import com.example.ui.components.ToonLayoutClass
import com.example.ui.components.computeAdaptiveMetrics
import com.example.ui.components.rememberIsTelevision
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SeriesDetailScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.DeepCyanContainer
import com.example.ui.theme.EnchantedGold
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.TextSecondary

private data class TopLevelNavItem(
    val route: Any,
    val routeClass: kotlin.reflect.KClass<*>,
    val labelProvider: (ToonStrings) -> String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TopLevelDestinations = listOf(
    TopLevelNavItem(
        route = HomeRoute,
        routeClass = HomeRoute::class,
        labelProvider = { it.navHome },
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    TopLevelNavItem(
        route = DiscoverRoute,
        routeClass = DiscoverRoute::class,
        labelProvider = { it.navDiscover },
        selectedIcon = Icons.Filled.Explore,
        unselectedIcon = Icons.Outlined.Explore,
        testTag = "nav_discover"
    ),
    TopLevelNavItem(
        route = LibraryRoute,
        routeClass = LibraryRoute::class,
        labelProvider = { it.navLibrary },
        selectedIcon = Icons.Filled.Bookmark,
        unselectedIcon = Icons.Outlined.BookmarkBorder,
        testTag = "nav_library"
    ),
    TopLevelNavItem(
        route = SettingsRoute,
        routeClass = SettingsRoute::class,
        labelProvider = { it.navSettings },
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)

@Composable
fun ToonWorldApp(
    viewModel: ToonWorldViewModel,
    uiState: ToonWorldUiState,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isTelevision = rememberIsTelevision()
    val strings = LocalToonStrings.current

    val isPlayerRoute = currentDestination?.hasRoute(PlayerRoute::class) == true
    val isTopLevelRoute = TopLevelDestinations.any { currentDestination?.hasRoute(it.routeClass) == true }

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
    ) {
        val metrics = computeAdaptiveMetrics(maxWidth, isTelevision)
        val useRail = metrics.layoutClass != ToonLayoutClass.COMPACT && !isPlayerRoute && isTopLevelRoute
        val useBottomBar = metrics.layoutClass == ToonLayoutClass.COMPACT && !isPlayerRoute && isTopLevelRoute

        Scaffold(
            containerColor = ObsidianCanvas,
            contentWindowInsets = if (isPlayerRoute) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
            bottomBar = {
                if (useBottomBar) {
                    NavigationBar(
                        containerColor = MidnightSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        TopLevelDestinations.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.routeClass) == true
                            val label = item.labelProvider(strings)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = LuminousCyan,
                                    selectedTextColor = LuminousCyan,
                                    indicatorColor = DeepCyanContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MidnightSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "TW",
                            style = MaterialTheme.typography.headlineMedium,
                            color = EnchantedGold,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                        TopLevelDestinations.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.routeClass) == true
                            val label = item.labelProvider(strings)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = LuminousCyan,
                                    selectedTextColor = LuminousCyan,
                                    indicatorColor = DeepCyanContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = HomeRoute
                    ) {
                        composable<HomeRoute> {
                            HomeScreen(
                                uiState = uiState,
                                onSelectCategory = viewModel::selectCategory,
                                onOpenSeries = { seriesId ->
                                    navController.navigate(SeriesDetailRoute(seriesId))
                                },
                                onPlayEpisode = { seriesId, episodeId ->
                                    navController.navigate(PlayerRoute(seriesId, episodeId))
                                },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onRemoveContinueWatching = viewModel::removeContinueWatching,
                                onRetryLoad = viewModel::refreshCatalog
                            )
                        }

                        composable<DiscoverRoute> {
                            DiscoverScreen(
                                uiState = uiState,
                                onQueryChange = viewModel::updateSearchQuery,
                                onSelectCategory = viewModel::selectCategory,
                                onSelectLanguage = viewModel::selectLanguageFilter,
                                onOpenSeries = { seriesId ->
                                    navController.navigate(SeriesDetailRoute(seriesId))
                                },
                                onToggleFavorite = viewModel::toggleFavorite
                            )
                        }

                        composable<LibraryRoute> {
                            LibraryScreen(
                                uiState = uiState,
                                onOpenSeries = { seriesId ->
                                    navController.navigate(SeriesDetailRoute(seriesId))
                                },
                                onPlayEpisode = { seriesId, episodeId ->
                                    navController.navigate(PlayerRoute(seriesId, episodeId))
                                },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onRemoveContinueWatching = viewModel::removeContinueWatching,
                                onClearHistory = viewModel::clearWatchHistory
                            )
                        }

                        composable<SettingsRoute> {
                            SettingsScreen(
                                uiState = uiState,
                                onSetAppLanguage = viewModel::setAppLanguage,
                                onSetPreferredAudio = viewModel::setPreferredAudioLanguage,
                                onSetPreferredSubtitle = viewModel::setPreferredSubtitleLanguage,
                                onSetSubtitlesEnabled = viewModel::setSubtitlesEnabled,
                                onSetSubtitleTextScale = viewModel::setSubtitleTextScale,
                                onSetAutoPlayNext = viewModel::setAutoPlayNext,
                                onSetWifiOnly = viewModel::setWifiOnlyStreaming,
                                onSetOfflineFriendly = viewModel::setOfflineFriendlyMode,
                                onSetUiTextScale = viewModel::setUiTextScale,
                                onSetHighContrastFocus = viewModel::setHighContrastFocus,
                                onSetCatalogFilter = viewModel::setCatalogFilterMode,
                                onUpdateRemoteCmsUrl = viewModel::updateRemoteCmsUrl,
                                onAddSeries = viewModel::addCustomSeries,
                                onAddEpisode = viewModel::addCustomEpisode,
                                onAttachStreamOrTrack = viewModel::configureEpisodeStream,
                                onResetCmsOverrides = viewModel::resetCustomCmsChanges
                            )
                        }

                        composable<SeriesDetailRoute> { entry ->
                            val route = entry.toRoute<SeriesDetailRoute>()
                            val series = viewModel.findSeries(route.seriesId)
                            val progressMap = uiState.continueWatching.associate { it.episode.id to it.progress }
                            SeriesDetailScreen(
                                series = series,
                                isFavorite = route.seriesId in uiState.favoriteSeriesIds,
                                watchProgressMap = progressMap,
                                onBack = { navController.popBackStack() },
                                onToggleFavorite = { viewModel.toggleFavorite(route.seriesId) },
                                onPlayEpisode = { ep ->
                                    navController.navigate(PlayerRoute(route.seriesId, ep.id))
                                }
                            )
                        }

                        composable<PlayerRoute> { entry ->
                            val route = entry.toRoute<PlayerRoute>()
                            val pair = viewModel.findEpisode(route.seriesId, route.episodeId)
                            val nextEp = viewModel.findNextEpisode(route.seriesId, route.episodeId)
                            val savedProgress = uiState.continueWatching
                                .firstOrNull { it.episode.id == route.episodeId }
                                ?.progress
                                ?.positionMs ?: 0L

                            VideoPlayerScreen(
                                series = pair?.first,
                                episode = pair?.second,
                                nextEpisode = nextEp,
                                initialPositionMs = savedProgress,
                                settings = uiState.settings,
                                wifiBlocked = viewModel.isWifiBlockedForStreaming(),
                                onSaveProgress = { pos, dur, audio, sub ->
                                    viewModel.saveWatchProgress(
                                        episodeId = route.episodeId,
                                        seriesId = route.seriesId,
                                        positionMs = pos,
                                        durationMs = dur,
                                        audioCode = audio,
                                        subtitleCode = sub
                                    )
                                },
                                onConfigureStream = viewModel::configureEpisodeStream,
                                onSelectNextEpisode = { next ->
                                    navController.navigate(PlayerRoute(route.seriesId, next.id)) {
                                        popUpTo(PlayerRoute(route.seriesId, route.episodeId)) {
                                            inclusive = true
                                        }
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
