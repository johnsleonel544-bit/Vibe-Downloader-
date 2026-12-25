package com.example.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.DownloadStatus
import com.example.ui.components.ClipboardSuggestionSheet
import com.example.ui.components.MiniPlayerBar
import com.example.ui.converter.ConverterScreen
import com.example.ui.details.MediaDetailsScreen
import com.example.ui.discovery.DiscoveryScreen
import com.example.ui.downloader.DownloadManagerScreen
import com.example.ui.library.LibraryScreen
import com.example.ui.player.MediaPlayerScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.VybeAccent
import com.example.ui.theme.VybeBackground
import com.example.ui.theme.VybeBackgroundSecondary
import com.example.ui.theme.VybeBorder
import com.example.ui.theme.VybeOnAccent
import com.example.ui.theme.VybeTextSecondary
import kotlinx.coroutines.launch
import java.io.File

object VybeRoutes {
    const val ROUTE_SEARCH = "search"
    const val ROUTE_DOWNLOADS = "downloads"
    const val ROUTE_PLAY = "play"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_DETAILS = "details"
    const val ROUTE_CONVERTER = "converter"
    const val ROUTE_PLAYER = "player"
}

private data class BottomNavDest(
    val route: String,
    val label: String,
    val iconSelected: ImageVector,
    val iconUnselected: ImageVector,
)

@Composable
fun VybeApp(
    viewModel: VybeViewModel,
    incomingSharedText: String?,
    onSharedTextConsumed: () -> Unit,
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: VybeRoutes.ROUTE_SEARCH

    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val conversions by viewModel.conversions.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val library by viewModel.library.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val diagnostics by viewModel.backendDiagnostics.collectAsStateWithLifecycle()
    val clipboardSuggestion by viewModel.clipboardSuggestion.collectAsStateWithLifecycle()
    val showClipboardSheet by viewModel.showClipboardSheet.collectAsStateWithLifecycle()
    val selectedDiscoveryTab by viewModel.selectedDiscoveryTab.collectAsStateWithLifecycle()
    val searchInput by viewModel.searchInput.collectAsStateWithLifecycle()
    val classification by viewModel.inputClassification.collectAsStateWithLifecycle()
    val inspectState by viewModel.inspectState.collectAsStateWithLifecycle()
    val searchResultsState by viewModel.searchResultsState.collectAsStateWithLifecycle()
    val youtubeFeedState by viewModel.youtubeFeedState.collectAsStateWithLifecycle()
    val musicFeedState by viewModel.musicFeedState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val activeDownloadCount = remember(downloads) {
        downloads.count { it.status == DownloadStatus.DOWNLOADING.name || it.status == DownloadStatus.QUEUED.name }
    }

    // Request POST_NOTIFICATIONS cleanly on API 33+ when user starts downloads
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    val requestNotificationsIfNeeded: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Handle snackbar messages
    LaunchedEffect(snackbarMsg) {
        snackbarMsg?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    // Handle URLs shared into VYBE via Android ACTION_SEND
    LaunchedEffect(incomingSharedText) {
        incomingSharedText?.let { shared ->
            val url = com.example.core.UrlAnalyzer.extractFirstUrl(shared) ?: shared
            viewModel.updateSearchInput(url)
            viewModel.selectDiscoveryTab(DiscoveryTab.SEARCH)
            navController.navigate(VybeRoutes.ROUTE_SEARCH) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
            }
            viewModel.submitInput(url, "youtube") {
                navController.navigate(VybeRoutes.ROUTE_DETAILS)
            }
            onSharedTextConsumed()
        }
    }

    val navigateBottom: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val shareFilePath: (String?, String, String) -> Unit = { path, uriString, mime ->
        scope.launch {
            val shareUri: Uri? = if (!path.isNullOrBlank()) {
                val f = File(path)
                if (f.exists()) {
                    runCatching {
                        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
                    }.getOrNull()
                } else null
            } else {
                runCatching { Uri.parse(uriString) }.getOrNull()
            }
            if (shareUri != null) {
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = mime.ifBlank { "*/*" }
                    putExtra(Intent.EXTRA_STREAM, shareUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(sendIntent, "Share media"))
            } else {
                viewModel.showMessage("File is no longer available to share")
            }
        }
    }

    val openExternalUrl: (String) -> Unit = { url ->
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        }.onFailure {
            viewModel.showMessage("Could not open link")
        }
    }

    var hideBottomBarForMoreFormats by remember { mutableStateOf(false) }

    val showChrome = currentRoute in setOf(
        VybeRoutes.ROUTE_SEARCH,
        VybeRoutes.ROUTE_DOWNLOADS,
        VybeRoutes.ROUTE_PLAY,
        VybeRoutes.ROUTE_SETTINGS,
    ) || (currentRoute == VybeRoutes.ROUTE_DETAILS && !hideBottomBarForMoreFormats)

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(VybeBackground),
        containerColor = VybeBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                    actionColor = VybeAccent,
                )
            }
        },
        bottomBar = {
            if (showChrome) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AnimatedVisibility(
                        visible = playbackState.currentMedia != null,
                        enter = slideInVertically { it } + fadeIn(),
                        exit = slideOutVertically { it } + fadeOut(),
                    ) {
                        MiniPlayerBar(
                            playback = playbackState,
                            onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                            onOpenPlayer = { navController.navigate(VybeRoutes.ROUTE_PLAYER) },
                        )
                    }
                    VybeBottomBar(
                        currentRoute = currentRoute,
                        activeDownloadCount = activeDownloadCount,
                        onNavigate = navigateBottom,
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = VybeRoutes.ROUTE_SEARCH,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
            composable(VybeRoutes.ROUTE_SEARCH) {
                DiscoveryScreen(
                    selectedTab = selectedDiscoveryTab,
                    searchInput = searchInput,
                    classification = classification,
                    inspectState = inspectState,
                    searchResultsState = searchResultsState,
                    youtubeFeedState = youtubeFeedState,
                    musicFeedState = musicFeedState,
                    history = searchHistory,
                    diagnostics = diagnostics,
                    clipboardSuggestion = clipboardSuggestion,
                    githubRepoUrl = settings.githubRepoUrl,
                    onSelectTab = viewModel::selectDiscoveryTab,
                    onInputChange = viewModel::updateSearchInput,
                    onSubmit = { override, source ->
                        viewModel.submitInput(override, source) {
                            navController.navigate(VybeRoutes.ROUTE_DETAILS)
                        }
                    },
                    onPaste = { viewModel.pasteFromClipboard() },
                    onOpenClipboardSheet = viewModel::openClipboardSheet,
                    onDismissInspectError = viewModel::clearInspectState,
                    onDeleteHistory = viewModel::deleteSearchHistory,
                    onClearHistory = viewModel::clearSearchHistory,
                    onRefreshYoutubeFeed = { viewModel.loadYoutubeFeed(force = true) },
                    onRefreshMusicFeed = { viewModel.loadMusicFeed(force = true) },
                    onOpenSettings = { navigateBottom(VybeRoutes.ROUTE_SETTINGS) },
                    onOpenConverter = { navController.navigate(VybeRoutes.ROUTE_CONVERTER) },
                    onOpenGitHub = openExternalUrl,
                    onImportSubtitle = { uri -> viewModel.importLocalMedia(uri) },
                    onResultClick = { item, isShort ->
                        viewModel.inspectUrl(item.url, isVerticalHint = isShort) {
                            navController.navigate(VybeRoutes.ROUTE_DETAILS)
                        }
                    },
                    onQuickDownloadResult = { item, audioOnly ->
                        requestNotificationsIfNeeded()
                        viewModel.enqueueSingleEntry(
                            entry = com.example.core.PlaylistEntry(
                                id = item.id,
                                url = item.url,
                                title = item.title,
                                creator = item.creator,
                                durationSec = item.durationSec,
                                thumbnailUrl = item.thumbnailUrl,
                            ),
                            platform = item.platform,
                            audioOnly = audioOnly,
                        )
                    },
                )
            }

            composable(VybeRoutes.ROUTE_DETAILS) {
                val success = inspectState as? InspectUiState.Success
                if (success != null) {
                    MediaDetailsScreen(
                        media = success.media,
                        existingJobs = downloads,
                        onBack = { navController.popBackStack() },
                        onStartDownload = { fmt ->
                            requestNotificationsIfNeeded()
                            viewModel.enqueueDownload(success.media, fmt) {
                                navigateBottom(VybeRoutes.ROUTE_DOWNLOADS)
                            }
                        },
                        onDownloadAllPlaylist = { entries, audioOnly ->
                            requestNotificationsIfNeeded()
                            viewModel.enqueuePlaylistAll(entries, success.media.platform, audioOnly) {
                                navigateBottom(VybeRoutes.ROUTE_DOWNLOADS)
                            }
                        },
                        onDownloadSingleEntry = { entry, audioOnly ->
                            requestNotificationsIfNeeded()
                            viewModel.enqueueSingleEntry(entry, success.media.platform, audioOnly)
                        },
                        onOpenEntryDetails = { entry ->
                            viewModel.inspectUrl(entry.url)
                        },
                        onOpenConverter = { navController.navigate(VybeRoutes.ROUTE_CONVERTER) },
                        onMoreFormatsOpenChange = { hideBottomBarForMoreFormats = it },
                    )
                } else {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                }
            }

            composable(VybeRoutes.ROUTE_DOWNLOADS) {
                DownloadManagerScreen(
                    jobs = downloads,
                    onPause = viewModel::pauseDownload,
                    onResume = { id ->
                        requestNotificationsIfNeeded()
                        viewModel.resumeDownload(id)
                    },
                    onCancel = viewModel::cancelDownload,
                    onRemove = viewModel::removeDownload,
                    onClearFinished = viewModel::clearFinishedDownloads,
                    onOpenFile = { job ->
                        val matched = library.firstOrNull { it.filePath == job.outputPath }
                        if (matched != null) {
                            viewModel.playMedia(matched, library)
                            navController.navigate(VybeRoutes.ROUTE_PLAYER)
                        } else {
                            shareFilePath(job.outputPath, job.outputUri.orEmpty(), job.mimeType)
                        }
                    },
                    onShareFile = { job ->
                        shareFilePath(job.outputPath, job.outputUri.orEmpty(), job.mimeType)
                    },
                    onOpenConverter = { navController.navigate(VybeRoutes.ROUTE_CONVERTER) },
                    onGoToSearch = { navigateBottom(VybeRoutes.ROUTE_SEARCH) },
                )
            }

            composable(VybeRoutes.ROUTE_CONVERTER) {
                val localSupported = remember {
                    viewModel.repository.localEngine.capabilities.supportedAudioExtractFormats +
                        viewModel.repository.localEngine.capabilities.supportedRemuxVideoFormats
                }
                ConverterScreen(
                    conversions = conversions,
                    diagnostics = diagnostics,
                    localFormats = localSupported,
                    queryDisplayName = viewModel.repository::queryDisplayName,
                    onBack = { navController.popBackStack() },
                    onStartConversion = { uri, outName, fmt, bitrate, sampleRate, res ->
                        viewModel.startConversion(uri, outName, fmt, bitrate, sampleRate, res)
                    },
                    onCancelConversion = viewModel::cancelConversion,
                    onRemoveConversion = viewModel::removeConversion,
                    onOpenSettings = { navigateBottom(VybeRoutes.ROUTE_SETTINGS) },
                )
            }

            composable(VybeRoutes.ROUTE_PLAY) {
                LibraryScreen(
                    records = library,
                    playlists = playlists,
                    onPlayMedia = { item, queue ->
                        viewModel.playMedia(item, queue)
                        navController.navigate(VybeRoutes.ROUTE_PLAYER)
                    },
                    onImportLocalMedia = viewModel::importLocalMedia,
                    onRenameMedia = viewModel::renameMedia,
                    onDeleteMedia = viewModel::deleteMedia,
                    onShareMedia = { rec -> shareFilePath(rec.filePath, rec.contentUri, rec.mimeType) },
                    onCreatePlaylist = viewModel::createPlaylist,
                    onDeletePlaylist = viewModel::deletePlaylist,
                    onAddToPlaylist = viewModel::addMediaToPlaylist,
                )
            }

            composable(VybeRoutes.ROUTE_PLAYER) {
                MediaPlayerScreen(
                    playback = playbackState,
                    exoPlayer = viewModel.playerController.player,
                    onBack = { navController.popBackStack() },
                    onTogglePlayPause = viewModel.playerController::togglePlayPause,
                    onSeekTo = viewModel.playerController::seekTo,
                    onSeekBy = viewModel.playerController::seekBy,
                    onPrevious = viewModel.playerController::previous,
                    onNext = viewModel.playerController::next,
                    onToggleShuffle = viewModel.playerController::toggleShuffle,
                    onCycleRepeat = viewModel.playerController::cycleRepeatMode,
                    onSetSpeed = viewModel.playerController::setSpeed,
                    onSelectQueueItem = { item -> viewModel.playMedia(item, playbackState.queue) },
                )
            }

            composable(VybeRoutes.ROUTE_SETTINGS) {
                val storageStats = remember(downloads, conversions, library) {
                    viewModel.repository.getStorageStats()
                }
                SettingsScreen(
                    settings = settings,
                    diagnostics = diagnostics,
                    localCodecSummary = viewModel.repository.localEngine.capabilities.codecSummary,
                    storageStats = storageStats,
                    onVerifyPin = viewModel::verifyConfigPin,
                    onUpdatePin = viewModel::updateConfigPin,
                    onEngineModeChange = viewModel::setEngineMode,
                    onSaveBackend = viewModel::saveBackendConfig,
                    onSaveGithubUrl = viewModel::setGithubRepoUrl,
                    onRefreshDiagnostics = viewModel::refreshDiagnostics,
                    onWifiOnlyChange = viewModel::setWifiOnly,
                    onNotificationsChange = viewModel::setDownloadNotifications,
                    onMaxConcurrentChange = viewModel::setMaxConcurrent,
                    onDefaultAudioChange = viewModel::setDefaultAudioFormat,
                    onDefaultVideoChange = viewModel::setDefaultVideoFormat,
                    onClipboardEnabledChange = viewModel::setClipboardDetection,
                    onClipboardDedupChange = viewModel::setClipboardDedup,
                    onPlaybackSpeedChange = viewModel::setDefaultPlaybackSpeed,
                    onClearCache = viewModel::clearCache,
                    onOpenConverter = { navController.navigate(VybeRoutes.ROUTE_CONVERTER) },
                    onOpenUrl = openExternalUrl,
                )
            }
        }
    }

    // Privacy-safe foreground Clipboard Suggestion Bottom Sheet
    val currentClip = clipboardSuggestion
    if (showClipboardSheet && currentClip != null) {
        ClipboardSuggestionSheet(
            suggestion = currentClip,
            onPasteAndInspect = {
                viewModel.dismissClipboardSuggestion()
                viewModel.updateSearchInput(currentClip.url)
                viewModel.selectDiscoveryTab(DiscoveryTab.SEARCH)
                navigateBottom(VybeRoutes.ROUTE_SEARCH)
                viewModel.inspectUrl(currentClip.url) {
                    navController.navigate(VybeRoutes.ROUTE_DETAILS)
                }
            },
            onPasteOnly = {
                viewModel.dismissClipboardSuggestion()
                viewModel.updateSearchInput(currentClip.url)
                viewModel.selectDiscoveryTab(DiscoveryTab.SEARCH)
                navigateBottom(VybeRoutes.ROUTE_SEARCH)
            },
            onDismiss = viewModel::dismissClipboardSuggestion,
        )
    }
}

@Composable
private fun VybeBottomBar(
    currentRoute: String,
    activeDownloadCount: Int,
    onNavigate: (String) -> Unit,
) {
    val destinations = remember {
        listOf(
            BottomNavDest(VybeRoutes.ROUTE_SEARCH, "Search", Icons.Rounded.Search, Icons.Outlined.Search),
            BottomNavDest(VybeRoutes.ROUTE_DOWNLOADS, "Download", Icons.Rounded.Download, Icons.Outlined.Download),
            BottomNavDest(VybeRoutes.ROUTE_PLAY, "Play", Icons.Rounded.PlayCircle, Icons.Outlined.PlayCircle),
            BottomNavDest(VybeRoutes.ROUTE_SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings),
        )
    }

    Surface(
        color = VybeBackgroundSecondary,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            HorizontalDivider(thickness = 1.dp, color = VybeBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                destinations.forEach { dest ->
                    val selected = currentRoute == dest.route
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onNavigate(dest.route) }
                            .testTag("bottom_nav_${dest.route}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (dest.route == VybeRoutes.ROUTE_DOWNLOADS && activeDownloadCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge(
                                                containerColor = VybeAccent,
                                                contentColor = VybeOnAccent,
                                            ) {
                                                Text(activeDownloadCount.toString())
                                            }
                                        },
                                    ) {
                                        Icon(
                                            imageVector = if (selected) dest.iconSelected else dest.iconUnselected,
                                            contentDescription = dest.label,
                                            tint = if (selected) VybeAccent else VybeTextSecondary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = if (selected) dest.iconSelected else dest.iconUnselected,
                                        contentDescription = dest.label,
                                        tint = if (selected) VybeAccent else VybeTextSecondary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) VybeAccent else VybeTextSecondary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }
    }
}
