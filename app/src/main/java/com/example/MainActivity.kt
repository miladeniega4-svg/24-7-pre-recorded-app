package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.VideoSettings
import androidx.compose.material.icons.outlined.AddLink
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.VideoSettings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.SourceType
import com.example.ui.StudioViewModel
import com.example.ui.navigation.AppRoutes
import com.example.ui.screens.FacebookRtmpSetupScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveMonitorScreen
import com.example.ui.screens.NewYearCountdownScreen
import com.example.ui.screens.PasteLinkScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StudioEditorScreen
import com.example.ui.theme.Live247Theme

private data class TopNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val primaryTabs = listOf(
    TopNavItem(AppRoutes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    TopNavItem(AppRoutes.PASTE_LINK, "Links", Icons.Filled.AddLink, Icons.Outlined.AddLink),
    TopNavItem(AppRoutes.STUDIO, "Studio", Icons.Filled.VideoSettings, Icons.Outlined.VideoSettings),
    TopNavItem(AppRoutes.COUNTDOWN, "New Year", Icons.Filled.Celebration, Icons.Outlined.Celebration),
    TopNavItem(AppRoutes.SCHEDULE, "Schedule", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as Live247Application
        setContent {
            Live247Theme {
                val studioViewModel: StudioViewModel = viewModel(
                    factory = StudioViewModel.factory(app)
                )
                Live247AppRoot(studioViewModel)
            }
        }
    }
}

@Composable
private fun Live247AppRoot(viewModel: StudioViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    var schedulePrefillUrl by remember { mutableStateOf("") }

    val playlist by viewModel.playlist.collectAsStateWithLifecycle()
    val sourceHistory by viewModel.sourceHistory.collectAsStateWithLifecycle()
    val schedules by viewModel.schedules.collectAsStateWithLifecycle()
    val settings by viewModel.streamSettings.collectAsStateWithLifecycle()
    val overlay by viewModel.overlayConfig.collectAsStateWithLifecycle()
    val broadcastState by viewModel.broadcastState.collectAsStateWithLifecycle()
    val countdownConfig by viewModel.countdownConfig.collectAsStateWithLifecycle()
    val linkParseState by viewModel.linkParseState.collectAsStateWithLifecycle()
    val selectedMediaId by viewModel.selectedMediaId.collectAsStateWithLifecycle()
    val rtmpVerifyMessages by viewModel.rtmpVerifyMessage.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.snackbars.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val showChrome = currentRoute in primaryTabs.map { it.route }

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(AppRoutes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        primaryTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTop(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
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
                if (showChrome && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        primaryTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTop(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) }
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppRoutes.SPLASH,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(AppRoutes.SPLASH) {
                        SplashScreen(
                            onFinished = {
                                navController.navigate(AppRoutes.HOME) {
                                    popUpTo(AppRoutes.SPLASH) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable(AppRoutes.HOME) {
                        HomeScreen(
                            broadcastState = broadcastState,
                            playlist = playlist,
                            schedules = schedules,
                            onOpenPasteLink = { navigateTop(AppRoutes.PASTE_LINK) },
                            onOpenStudio = { id ->
                                viewModel.selectMediaForEditing(id)
                                navigateTop(AppRoutes.STUDIO)
                            },
                            onOpenCountdown = { navigateTop(AppRoutes.COUNTDOWN) },
                            onOpenSchedule = { navigateTop(AppRoutes.SCHEDULE) },
                            onOpenRtmpSetup = { navController.navigate(AppRoutes.RTMP_SETUP) },
                            onOpenLiveMonitor = { navController.navigate(AppRoutes.LIVE_MONITOR) },
                            onOpenSettings = { navController.navigate(AppRoutes.SETTINGS) },
                            onGoLiveToBoth = { viewModel.goLiveToBoth() },
                            onGoLiveItem = { item ->
                                val sType = runCatching { SourceType.valueOf(item.sourceType) }
                                    .getOrDefault(SourceType.UNKNOWN)
                                viewModel.goLiveToBoth(
                                    title = item.title,
                                    sourceLink = item.sourceLink,
                                    mediaUri = if (sType.isDirectlyPlayable) item.playbackUri else null,
                                    sourceType = sType
                                )
                            },
                            onUpdateSourceLink = { item, newUrl ->
                                viewModel.updateMediaSourceLink(item, newUrl)
                            },
                            onDeleteItem = { viewModel.deleteMediaItem(it) },
                            onCopyMessage = { viewModel.emitMessage(it) }
                        )
                    }

                    composable(AppRoutes.PASTE_LINK) {
                        PasteLinkScreen(
                            parseState = linkParseState,
                            history = sourceHistory,
                            onParseLink = { viewModel.parseLink(it) },
                            onClearParse = { viewModel.clearLinkParse() },
                            onAddToPlaylist = { parsed, selectForEdit, onAdded ->
                                viewModel.addParsedLinkToPlaylist(parsed, selectForEdit, onAdded)
                            },
                            onEditBeforeLive = { id ->
                                viewModel.selectMediaForEditing(id)
                                navigateTop(AppRoutes.STUDIO)
                            },
                            onScheduleLink = { parsed ->
                                schedulePrefillUrl = parsed.originalUrl
                                navigateTop(AppRoutes.SCHEDULE)
                            },
                            onGoLiveNow = { parsed ->
                                viewModel.goLiveFromParsedLink(parsed)
                                navController.navigate(AppRoutes.LIVE_MONITOR)
                            },
                            onDeleteHistory = { viewModel.deleteHistoryEntry(it) },
                            onClearHistory = { viewModel.clearSourceHistory() },
                            onMessage = { viewModel.emitMessage(it) }
                        )
                    }

                    composable(AppRoutes.STUDIO) {
                        StudioEditorScreen(
                            playlist = playlist,
                            selectedMediaId = selectedMediaId,
                            overlay = overlay,
                            isLive = broadcastState.isLive,
                            elapsedSeconds = broadcastState.elapsedSeconds,
                            onSelectMedia = { viewModel.selectMediaForEditing(it) },
                            onImportLocalVideo = { viewModel.importLocalVideo(it) },
                            onUpdateMedia = { item, msg -> viewModel.updateMediaItem(item, msg) },
                            onDeleteMedia = { viewModel.deleteMediaItem(it) },
                            onReorderPlaylist = { from, to -> viewModel.reorderPlaylist(from, to) },
                            onSaveOverlay = { cfg, silent -> viewModel.saveOverlay(cfg, silent) },
                            onGoLiveNow = { item ->
                                if (item != null) {
                                    val sType = runCatching { SourceType.valueOf(item.sourceType) }
                                        .getOrDefault(SourceType.UNKNOWN)
                                    viewModel.goLiveToBoth(
                                        title = item.title,
                                        sourceLink = item.sourceLink,
                                        mediaUri = if (sType.isDirectlyPlayable) item.playbackUri else null,
                                        sourceType = sType
                                    )
                                } else {
                                    viewModel.goLiveToBoth()
                                }
                                navController.navigate(AppRoutes.LIVE_MONITOR)
                            },
                            onMessage = { viewModel.emitMessage(it) }
                        )
                    }

                    composable(AppRoutes.COUNTDOWN) {
                        NewYearCountdownScreen(
                            config = countdownConfig,
                            baseOverlay = overlay,
                            onSaveConfig = { cfg, msg -> viewModel.saveCountdownConfig(cfg, msg) },
                            onSelectTemplate = { viewModel.applyCountdownTemplate(it) },
                            onResetToNewYear = { viewModel.resetCountdownToNewYear() },
                            onScheduleDec31 = { viewModel.scheduleDec31Countdown() },
                            onGoLiveToBoth = { link, type ->
                                viewModel.goLiveToBoth(
                                    title = "New Year Countdown Live",
                                    sourceLink = link,
                                    mediaUri = if (type.isDirectlyPlayable && link.isNotBlank()) link else null,
                                    sourceType = type,
                                    isCountdown = true
                                )
                                navController.navigate(AppRoutes.LIVE_MONITOR)
                            },
                            onMessage = { viewModel.emitMessage(it) }
                        )
                    }

                    composable(AppRoutes.SCHEDULE) {
                        ScheduleScreen(
                            schedules = schedules,
                            defaultTimezoneId = settings.defaultTimezoneId,
                            prefillSourceLink = schedulePrefillUrl,
                            onSaveSchedule = { viewModel.saveSchedule(it) },
                            onToggleSchedule = { sc, en -> viewModel.toggleSchedule(sc, en) },
                            onDeleteSchedule = { viewModel.deleteSchedule(it) },
                            onMessage = { viewModel.emitMessage(it) }
                        )
                    }

                    composable(AppRoutes.RTMP_SETUP) {
                        FacebookRtmpSetupScreen(
                            fb1 = broadcastState.fb1,
                            fb2 = broadcastState.fb2,
                            settings = settings,
                            verifyMessages = rtmpVerifyMessages,
                            onBack = { navController.popBackStack() },
                            onSaveDestination = { slot, label, url, key, enabled ->
                                viewModel.saveFacebookDestination(slot, label, url, key, enabled)
                            },
                            onVerifyDestination = { viewModel.verifyFacebookDestination(it) },
                            onSaveSettings = { viewModel.saveStreamSettings(it) },
                            onGoLiveToBoth = {
                                viewModel.goLiveToBoth()
                                navController.navigate(AppRoutes.LIVE_MONITOR)
                            },
                            onMessage = { viewModel.emitMessage(it) }
                        )
                    }

                    composable(AppRoutes.LIVE_MONITOR) {
                        LiveMonitorScreen(
                            state = broadcastState,
                            overlay = overlay,
                            onBack = { navController.popBackStack() },
                            onOpenRtmpSetup = { navController.navigate(AppRoutes.RTMP_SETUP) },
                            onGoLiveToBoth = { viewModel.goLiveToBoth() },
                            onStopLive = { viewModel.stopLive() },
                            onToggleMute = { viewModel.toggleMute() },
                            onNextClip = { viewModel.nextLoopClip() },
                            onReconnectSlot = { viewModel.reconnectSlot(it) },
                            onUpdateOverlay = { viewModel.saveOverlay(it, silent = true) },
                            onUpdateTicker = { viewModel.updateScrollingTicker(it) },
                            onMessage = { viewModel.emitMessage(it) }
                        )
                    }

                    composable(AppRoutes.SETTINGS) {
                        SettingsScreen(
                            settings = settings,
                            onBack = { navController.popBackStack() },
                            onSaveSettings = { viewModel.saveStreamSettings(it) },
                            onClearHistory = { viewModel.clearSourceHistory() },
                            onResetAll = { viewModel.resetAllLocalData() }
                        )
                    }
                }
            }
        }
    }
}
