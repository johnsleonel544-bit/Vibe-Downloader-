package com.example.ui.details

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.FormatPresentation
import com.example.core.FormatUtils
import com.example.core.InspectedMedia
import com.example.core.MediaFormatOption
import com.example.core.PlaylistEntry
import com.example.core.UrlAnalyzer
import com.example.data.local.DownloadJobEntity
import com.example.ui.components.VybeMediaThumbnail
import com.example.ui.theme.VybeAccent
import com.example.ui.theme.VybeBackground
import com.example.ui.theme.VybeOnAccent
import com.example.ui.theme.VybeSuccess
import com.example.ui.theme.VybeSurfaceElevated
import com.example.ui.theme.VybeTextMuted
import com.example.ui.theme.VybeTextSecondary
import java.util.Locale

@Composable
fun MediaDetailsScreen(
    media: InspectedMedia,
    existingJobs: List<DownloadJobEntity>,
    onBack: () -> Unit,
    onStartDownload: (MediaFormatOption) -> Unit,
    onDownloadAllPlaylist: (List<PlaylistEntry>, Boolean) -> Unit,
    onDownloadSingleEntry: (PlaylistEntry, Boolean) -> Unit,
    onOpenEntryDetails: (PlaylistEntry) -> Unit,
    onOpenConverter: () -> Unit,
    onMoreFormatsOpenChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val isVertical = remember(media) { media.isVerticalVideo() }
    val hasPlaylist = media.isPlaylist && media.entries.isNotEmpty()

    var selectedFormat by remember(media.id, media.formats) {
        mutableStateOf(FormatPresentation.defaultSelectedFormat(media.formats))
    }
    var showQuickSheet by remember { mutableStateOf(false) }
    var showMoreFormats by remember { mutableStateOf(false) }
    var showOverflow by remember { mutableStateOf(false) }
    var detailsExpanded by remember { mutableStateOf(false) }
    var pendingConfirm by remember { mutableStateOf<MediaFormatOption?>(null) }

    LaunchedEffect(showMoreFormats) {
        onMoreFormatsOpenChange(showMoreFormats)
    }
    DisposableEffect(Unit) {
        onDispose { onMoreFormatsOpenChange(false) }
    }

    BackHandler(enabled = !showMoreFormats) { onBack() }

    val downloadedVideoKeys = remember(existingJobs) {
        existingJobs
            .filter { it.status in setOf("QUEUED", "DOWNLOADING", "COMPLETED") }
            .map {
                val (ytId, _) = UrlAnalyzer.extractYouTubeIds(it.sourceUrl)
                if (!ytId.isNullOrBlank()) "yt:$ytId" else it.sourceUrl.trim().trimEnd('/')
            }
            .toSet()
    }

    val isEntryDownloaded: (String) -> Boolean = { url ->
        val (ytId, _) = UrlAnalyzer.extractYouTubeIds(url)
        val key = if (!ytId.isNullOrBlank()) "yt:$ytId" else url.trim().trimEnd('/')
        downloadedVideoKeys.contains(key)
    }

    val activeEntryIndex = remember(media.sourceUrl, media.entries) {
        val (curId, _) = UrlAnalyzer.extractYouTubeIds(media.sourceUrl)
        val found = media.entries.indexOfFirst { e ->
            val (eid, _) = UrlAnalyzer.extractYouTubeIds(e.url)
            (!curId.isNullOrBlank() && curId == eid) || e.url == media.sourceUrl
        }
        if (found >= 0) found else 0
    }

    val triggerDownload: (MediaFormatOption) -> Unit = { fmt ->
        showQuickSheet = false
        showMoreFormats = false
        if ((fmt.fileSizeBytes ?: 0L) > 50L * 1024L * 1024L) {
            pendingConfirm = fmt
        } else {
            onStartDownload(fmt)
        }
    }

    val openAudioQuickSheet: () -> Unit = {
        val bestAudio = media.formats.firstOrNull { it.kind == "audio" && it.ext.equals("mp3", true) }
            ?: media.formats.firstOrNull { it.kind == "audio" }
        if (bestAudio != null) {
            selectedFormat = bestAudio
        }
        showQuickSheet = true
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (isVertical) {
            // Image 2 — Full-bleed dark Shorts / vertical video preview
            ShortsVerticalPreview(
                media = media,
                onBack = onBack,
                onOpenDownloadSheet = { showQuickSheet = true },
            )
        } else {
            // Image 1 — Standard 16:9 video & playlist preview
            StandardVideoPlaylistPreview(
                media = media,
                hasPlaylist = hasPlaylist,
                activeEntryIndex = activeEntryIndex,
                detailsExpanded = detailsExpanded,
                showOverflow = showOverflow,
                isEntryDownloaded = isEntryDownloaded,
                onBack = onBack,
                onToggleDetails = { detailsExpanded = !detailsExpanded },
                onShowOverflow = { showOverflow = it },
                onPrimaryAction = {
                    if (hasPlaylist) {
                        onDownloadAllPlaylist(media.entries, false)
                    } else {
                        showQuickSheet = true
                    }
                },
                onAudioAction = {
                    if (hasPlaylist) {
                        onDownloadAllPlaylist(media.entries, true)
                    } else {
                        openAudioQuickSheet()
                    }
                },
                onOpenFormatSheet = { showQuickSheet = true },
                onOpenConverter = onOpenConverter,
                onPrevEntry = {
                    if (hasPlaylist && activeEntryIndex > 0) {
                        onOpenEntryDetails(media.entries[activeEntryIndex - 1])
                    }
                },
                onNextEntry = {
                    if (hasPlaylist && activeEntryIndex < media.entries.lastIndex) {
                        onOpenEntryDetails(media.entries[activeEntryIndex + 1])
                    }
                },
                onOpenEntryDetails = onOpenEntryDetails,
                onDownloadSingleEntry = onDownloadSingleEntry,
            )
        }

        // Image 4 — Full-screen "More formats" view
        if (showMoreFormats) {
            MoreFormatsScreen(
                formats = media.formats,
                subtitles = media.subtitles + media.formats.filter { it.kind == "subtitle" },
                selectedFormat = selectedFormat,
                onSelectFormat = { selectedFormat = it },
                onConfirmDownload = triggerDownload,
                onBack = {
                    showMoreFormats = false
                    showQuickSheet = true
                },
            )
        }
    }

    // Image 3 — Compact "Download video as" modal bottom sheet shown first
    if (showQuickSheet && !showMoreFormats) {
        QuickDownloadFormatSheet(
            formats = media.formats,
            selectedFormat = selectedFormat,
            onSelectFormat = { selectedFormat = it },
            onMoreFormatsClick = {
                showQuickSheet = false
                showMoreFormats = true
            },
            onConfirmDownload = triggerDownload,
            onDismiss = { showQuickSheet = false },
        )
    }

    pendingConfirm?.let { fmt ->
        val sizeStr = FormatUtils.formatSizeBadge(fmt.fileSizeBytes, fmt.isEstimatedSize)
        AlertDialog(
            onDismissRequest = { pendingConfirm = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Large Download") },
            text = {
                Text(
                    "\"${media.title}\" (${fmt.label}) is $sizeStr. Continue downloading?",
                    color = VybeTextSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingConfirm = null
                        onStartDownload(fmt)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VybeAccent,
                        contentColor = VybeOnAccent,
                    ),
                ) {
                    Text("Download", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirm = null }) {
                    Text("Cancel", color = VybeTextSecondary)
                }
            },
        )
    }
}

@Composable
private fun StandardVideoPlaylistPreview(
    media: InspectedMedia,
    hasPlaylist: Boolean,
    activeEntryIndex: Int,
    detailsExpanded: Boolean,
    showOverflow: Boolean,
    isEntryDownloaded: (String) -> Boolean,
    onBack: () -> Unit,
    onToggleDetails: () -> Unit,
    onShowOverflow: (Boolean) -> Unit,
    onPrimaryAction: () -> Unit,
    onAudioAction: () -> Unit,
    onOpenFormatSheet: () -> Unit,
    onOpenConverter: () -> Unit,
    onPrevEntry: () -> Unit,
    onNextEntry: () -> Unit,
    onOpenEntryDetails: (PlaylistEntry) -> Unit,
    onDownloadSingleEntry: (PlaylistEntry, Boolean) -> Unit,
) {
    val canPrev = hasPlaylist && activeEntryIndex > 0
    val canNext = hasPlaylist && activeEntryIndex < media.entries.lastIndex

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VybeBackground)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        // 16:9 top player overlay matching Image 1
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black),
        ) {
            VybeMediaThumbnail(
                model = media.thumbnailUrl,
                contentDescription = media.title,
                cornerRadiusDp = 0,
                modifier = Modifier.fillMaxSize(),
            )

            // Dark top + bottom scrim for crisp controls contrast
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Black.copy(alpha = 0.62f),
                                0.35f to Color.Black.copy(alpha = 0.22f),
                                0.65f to Color.Black.copy(alpha = 0.22f),
                                1.0f to Color.Black.copy(alpha = 0.72f),
                            ),
                        ),
                    ),
            )

            // Top bar overlay: back left, audio/PiP + 3-dots right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("details_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onAudioAction) {
                        Icon(
                            imageVector = Icons.Outlined.PictureInPictureAlt,
                            contentDescription = "Audio download",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Box {
                        IconButton(onClick = { onShowOverflow(true) }) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "More options",
                                tint = Color.White,
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflow,
                            onDismissRequest = { onShowOverflow(false) },
                            containerColor = VybeSurfaceElevated,
                        ) {
                            DropdownMenuItem(
                                text = { Text("Choose format & quality", color = Color.White) },
                                leadingIcon = { Icon(Icons.Outlined.Download, null, tint = VybeAccent) },
                                onClick = {
                                    onShowOverflow(false)
                                    onOpenFormatSheet()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Open Converter", color = Color.White) },
                                leadingIcon = { Icon(Icons.Rounded.Transform, null, tint = VybeAccent) },
                                onClick = {
                                    onShowOverflow(false)
                                    onOpenConverter()
                                },
                            )
                        }
                    }
                }
            }

            // Centered transport controls: |<  Play  >|
            Row(
                modifier = Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(26.dp),
            ) {
                IconButton(
                    onClick = onPrevEntry,
                    enabled = canPrev,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = if (canPrev) Color.White else Color.White.copy(alpha = 0.45f),
                        modifier = Modifier.size(32.dp),
                    )
                }
                IconButton(
                    onClick = onOpenFormatSheet,
                    modifier = Modifier
                        .size(64.dp)
                        .testTag("details_play_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Download or preview",
                        tint = Color.White,
                        modifier = Modifier.size(52.dp),
                    )
                }
                IconButton(
                    onClick = onNextEntry,
                    enabled = canNext,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = if (canNext) Color.White else Color.White.copy(alpha = 0.45f),
                        modifier = Modifier.size(32.dp),
                    )
                }
            }

            // Bottom seek bar row: 00:00  ──●────────  03:53  [ ]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(start = 12.dp, end = 4.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "00:00",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                    color = Color.White,
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.3f)),
                    )
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(VybeAccent),
                    )
                }
                Text(
                    text = formatMmSs(media.durationSec),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                    color = Color.White,
                )
                IconButton(onClick = onOpenFormatSheet) {
                    Icon(
                        imageVector = Icons.Rounded.Fullscreen,
                        contentDescription = "Choose format",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            // Circular creator avatar + single/2-line title row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(VybeSurfaceElevated),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = media.creator.firstOrNull()?.uppercase() ?: "V",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = VybeAccent,
                        )
                    }
                    Text(
                        text = media.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Full-width yellow pill CTA + headphones icon + 3-dots menu
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Button(
                        onClick = onPrimaryAction,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VybeAccent,
                            contentColor = VybeOnAccent,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("start_download_button"),
                    ) {
                        Text(
                            text = if (hasPlaylist) "Download all" else "Download",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                    IconButton(
                        onClick = onAudioAction,
                        modifier = Modifier.testTag("quick_audio_download_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Headphones,
                            contentDescription = "Download audio",
                            tint = Color.White,
                        )
                    }
                    IconButton(onClick = onOpenFormatSheet) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Format options",
                            tint = Color.White,
                        )
                    }
                }
            }

            // Compact dark rounded Details card (matching Image 1 Comments card)
            item {
                val summary = media.description.ifBlank {
                    buildString {
                        if (media.creator.isNotBlank()) append(media.creator)
                        if (media.durationSec > 0L) {
                            if (isNotEmpty()) append(" • ")
                            append(formatMmSs(media.durationSec))
                        }
                        if (isEmpty()) append("Tap Download to choose quality or audio.")
                    }
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clickable(onClick = onToggleDetails),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF191919),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Details",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = Color.White,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(VybeSurfaceElevated),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = media.creator.firstOrNull()?.uppercase() ?: "V",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = VybeAccent,
                                )
                            }
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                color = VybeTextSecondary,
                                maxLines = if (detailsExpanded) 12 else 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            // Playlist / Mix queue section matching Image 1
            if (hasPlaylist) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = media.playlistTitle ?: media.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${media.entries.size} Videos • Playlist detected",
                            style = MaterialTheme.typography.bodySmall,
                            color = VybeTextSecondary,
                        )
                    }
                }

                itemsIndexed(media.entries, key = { idx, e -> "${e.id}_$idx" }) { index, entry ->
                    val isActive = index == activeEntryIndex
                    val alreadySaved = isEntryDownloaded(entry.url)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenEntryDetails(entry) }
                            .padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.width(12.dp), contentAlignment = Alignment.Center) {
                            if (isActive) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(VybeAccent),
                                )
                            }
                        }
                        Box(modifier = Modifier.size(width = 122.dp, height = 68.dp)) {
                            VybeMediaThumbnail(
                                model = entry.thumbnailUrl,
                                contentDescription = entry.title,
                                cornerRadiusDp = 6,
                                modifier = Modifier.fillMaxSize(),
                            )
                            if (isActive) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(5.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.Black.copy(alpha = 0.65f))
                                        .padding(2.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Equalizer,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (entry.creator.isNotBlank()) {
                                Text(
                                    text = entry.creator,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VybeTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (entry.durationSec > 0L) {
                                Text(
                                    text = FormatUtils.formatDurationSeconds(entry.durationSec),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VybeTextMuted,
                                )
                            }
                        }
                        IconButton(
                            onClick = { onDownloadSingleEntry(entry, false) },
                            enabled = !alreadySaved,
                        ) {
                            Icon(
                                imageVector = if (alreadySaved) Icons.Rounded.CheckCircle else Icons.Outlined.Download,
                                contentDescription = if (alreadySaved) "Already queued or downloaded" else "Download ${entry.title}",
                                tint = if (alreadySaved) VybeSuccess else Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortsVerticalPreview(
    media: InspectedMedia,
    onBack: () -> Unit,
    onOpenDownloadSheet: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        // Clean dark top bar with Back arrow matching Image 2
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .background(Color(0xFF141414))
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("shorts_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                )
            }
        }

        // Full-bleed vertical preview filling available viewport above bottom nav
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.Black),
        ) {
            VybeMediaThumbnail(
                model = media.thumbnailUrl,
                contentDescription = media.title,
                cornerRadiusDp = 0,
                modifier = Modifier.fillMaxSize(),
            )

            // Bottom dark scrim for creator info & download button legibility
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f)),
                        ),
                    ),
            )

            // Centered crisp white Play icon matching Image 2
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(72.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenDownloadSheet)
                    .testTag("shorts_play_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Open download options",
                    tint = Color.White,
                    modifier = Modifier.size(60.dp),
                )
            }

            // Bottom overlay bar: avatar + creator / title left, Download arrow icon right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(start = 14.dp, end = 6.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(VybeSurfaceElevated),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = media.creator.firstOrNull()?.uppercase() ?: "V",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = VybeAccent,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = media.creator.ifBlank { media.title },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (media.title.isNotBlank() && media.creator.isNotBlank()) {
                        Text(
                            text = media.title,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = Color.White.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = onOpenDownloadSheet,
                    modifier = Modifier.testTag("shorts_download_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = "Download Short",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }
    }
}

private fun formatMmSs(durationSec: Long): String {
    if (durationSec <= 0L) return "00:00"
    val h = durationSec / 3600L
    val m = (durationSec % 3600L) / 60L
    val s = durationSec % 60L
    return if (h > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%02d:%02d", m, s)
    }
}
