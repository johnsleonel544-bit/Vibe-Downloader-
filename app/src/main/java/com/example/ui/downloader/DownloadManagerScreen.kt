package com.example.ui.downloader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DownloadStatus
import com.example.core.FormatUtils
import com.example.data.local.DownloadJobEntity
import com.example.ui.components.VybeEmptyState
import com.example.ui.components.VybeMediaThumbnail
import com.example.ui.theme.VybeAccent
import com.example.ui.theme.VybeBackground
import com.example.ui.theme.VybeBorder
import com.example.ui.theme.VybeError
import com.example.ui.theme.VybeInfo
import com.example.ui.theme.VybeOnAccent
import com.example.ui.theme.VybeSuccess
import com.example.ui.theme.VybeSurface
import com.example.ui.theme.VybeSurfaceElevated
import com.example.ui.theme.VybeTextMuted
import com.example.ui.theme.VybeTextSecondary
import com.example.ui.theme.VybeWarning

private enum class DownloadFilterTab(val label: String) {
    ALL("All"),
    DOWNLOADING("Downloading"),
    QUEUED("Queued"),
    COMPLETED("Completed"),
    FAILED("Failed"),
}

@Composable
fun DownloadManagerScreen(
    jobs: List<DownloadJobEntity>,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onCancel: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClearFinished: () -> Unit,
    onOpenFile: (DownloadJobEntity) -> Unit,
    onShareFile: (DownloadJobEntity) -> Unit,
    onOpenConverter: () -> Unit,
    onGoToSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableStateOf(DownloadFilterTab.ALL) }
    var showFilters by remember { mutableStateOf(true) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }

    val filtered = remember(jobs, selectedTab, searchQuery) {
        val byTab = when (selectedTab) {
            DownloadFilterTab.ALL -> jobs
            DownloadFilterTab.DOWNLOADING -> jobs.filter {
                it.status == DownloadStatus.DOWNLOADING.name || it.status == DownloadStatus.PAUSED.name
            }
            DownloadFilterTab.QUEUED -> jobs.filter { it.status == DownloadStatus.QUEUED.name }
            DownloadFilterTab.COMPLETED -> jobs.filter { it.status == DownloadStatus.COMPLETED.name }
            DownloadFilterTab.FAILED -> jobs.filter {
                it.status == DownloadStatus.FAILED.name || it.status == DownloadStatus.CANCELLED.name
            }
        }
        if (searchQuery.isBlank()) byTab
        else byTab.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.fileExtension.contains(searchQuery, ignoreCase = true)
        }
    }

    val hasFinished = remember(jobs) {
        jobs.any { it.status in setOf("COMPLETED", "FAILED", "CANCELLED") }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VybeBackground)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        // Minimal Image 1 header: title left, Filter / Trash / Search icons right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 6.dp, top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (selectedTab == DownloadFilterTab.COMPLETED) "Downloaded" else "Downloads",
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp, fontWeight = FontWeight.Bold),
                color = Color.White,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = { showFilters = !showFilters },
                modifier = Modifier.testTag("downloads_toggle_filter"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.FilterAlt,
                    contentDescription = "Filter downloads",
                    tint = if (showFilters) VybeAccent else Color.White,
                )
            }
            IconButton(
                onClick = { if (hasFinished) showClearDialog = true },
                enabled = hasFinished,
                modifier = Modifier.testTag("downloads_clear_finished"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Clear finished downloads",
                    tint = if (hasFinished) Color.White else VybeTextMuted,
                )
            }
            IconButton(
                onClick = {
                    showSearch = !showSearch
                    if (!showSearch) searchQuery = ""
                },
                modifier = Modifier.testTag("downloads_search_toggle"),
            ) {
                Icon(
                    imageVector = if (showSearch) Icons.Rounded.Close else Icons.Outlined.Search,
                    contentDescription = "Search downloads",
                    tint = Color.White,
                )
            }
        }

        AnimatedVisibility(visible = showSearch) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search downloads…", color = VybeTextMuted) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VybeAccent,
                    unfocusedBorderColor = VybeBorder,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }

        // Preserved 5 Download Manager tabs cleanly styled
        AnimatedVisibility(visible = showFilters) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DownloadFilterTab.entries.forEach { tab ->
                    val selected = tab == selectedTab
                    val count = when (tab) {
                        DownloadFilterTab.ALL -> jobs.size
                        DownloadFilterTab.DOWNLOADING -> jobs.count { it.status == "DOWNLOADING" || it.status == "PAUSED" }
                        DownloadFilterTab.QUEUED -> jobs.count { it.status == "QUEUED" }
                        DownloadFilterTab.COMPLETED -> jobs.count { it.status == "COMPLETED" }
                        DownloadFilterTab.FAILED -> jobs.count { it.status == "FAILED" || it.status == "CANCELLED" }
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (selected) VybeAccent else Color(0xFF1C1C1C),
                        modifier = Modifier
                            .clickable { selectedTab = tab }
                            .testTag("download_tab_${tab.name.lowercase()}"),
                    ) {
                        Text(
                            text = if (count > 0) "${tab.label} $count" else tab.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) VybeOnAccent else VybeTextSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        if (filtered.isEmpty()) {
            VybeEmptyState(
                icon = Icons.Rounded.Download,
                title = "No downloads in ${selectedTab.label}",
                message = "Search for a video, song, or paste a public link to save it here.",
                actionLabel = "Go to Search",
                onAction = onGoToSearch,
                secondaryActionLabel = "Open Converter",
                onSecondaryAction = onOpenConverter,
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
            ) {
                items(filtered, key = { it.id }) { job ->
                    MinimalDownloadRow(
                        job = job,
                        onPause = { onPause(job.id) },
                        onResume = { onResume(job.id) },
                        onCancel = { onCancel(job.id) },
                        onRemove = { onRemove(job.id) },
                        onOpen = { onOpenFile(job) },
                        onShare = { onShareFile(job) },
                        onConvert = onOpenConverter,
                    )
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Clear Finished History?") },
            text = {
                Text(
                    "Remove completed, cancelled, and failed items from this list. Saved files remain in your Library.",
                    color = VybeTextSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDialog = false
                        onClearFinished()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VybeAccent, contentColor = VybeOnAccent),
                ) {
                    Text("Clear", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel", color = VybeTextSecondary)
                }
            },
        )
    }
}

@Composable
private fun MinimalDownloadRow(
    job: DownloadJobEntity,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onRemove: () -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onConvert: () -> Unit,
) {
    val status = runCatching { DownloadStatus.valueOf(job.status) }.getOrDefault(DownloadStatus.QUEUED)
    val isAudio = job.mediaKind == "audio"
    var menuExpanded by remember { mutableStateOf(false) }

    val statusColor = when (status) {
        DownloadStatus.COMPLETED -> VybeSuccess
        DownloadStatus.DOWNLOADING -> VybeAccent
        DownloadStatus.PAUSED -> VybeWarning
        DownloadStatus.FAILED, DownloadStatus.CANCELLED -> VybeError
        DownloadStatus.QUEUED -> VybeInfo
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                if (status == DownloadStatus.COMPLETED) onOpen()
                else if (status == DownloadStatus.FAILED || status == DownloadStatus.PAUSED) onResume()
            }
            .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Square thumbnail with subtle vinyl disc ring for audio items (Image 1)
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF1C1C1C)),
                contentAlignment = Alignment.Center,
            ) {
                if (isAudio) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF101010))
                            .border(3.dp, Color(0xFF2E2E2E), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        VybeMediaThumbnail(
                            model = job.thumbnailUrl,
                            contentDescription = job.title,
                            cornerRadiusDp = 99,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                } else {
                    VybeMediaThumbnail(
                        model = job.thumbnailUrl,
                        contentDescription = job.title,
                        cornerRadiusDp = 8,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = job.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp, lineHeight = 19.sp),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = when (job.mediaKind) {
                            "audio" -> Icons.Outlined.Audiotrack
                            "subtitle" -> Icons.Outlined.Subtitles
                            else -> Icons.Outlined.Videocam
                        },
                        contentDescription = null,
                        tint = VybeTextMuted,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = when (status) {
                            DownloadStatus.COMPLETED -> "${job.fileExtension.uppercase()}  |  ${FormatUtils.formatBytes(job.totalBytes)}"
                            DownloadStatus.DOWNLOADING -> {
                                val pct = (job.progress * 100).toInt()
                                val spd = FormatUtils.formatSpeed(job.speedBytesPerSec)
                                if (spd.isNotEmpty()) "$pct%  |  $spd" else "$pct%  |  ${job.fileExtension.uppercase()}"
                            }
                            DownloadStatus.FAILED -> "Failed  |  Tap to retry"
                            DownloadStatus.PAUSED -> "Paused  |  Tap to resume"
                            DownloadStatus.CANCELLED -> "Cancelled"
                            DownloadStatus.QUEUED -> "Queued  |  ${job.selectedFormatLabel}"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = if (status == DownloadStatus.FAILED) statusColor else VybeTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (status == DownloadStatus.DOWNLOADING || status == DownloadStatus.PAUSED || status == DownloadStatus.QUEUED) {
                    LinearProgressIndicator(
                        progress = { job.progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = if (status == DownloadStatus.PAUSED) VybeWarning else VybeAccent,
                        trackColor = Color(0xFF2B2B2B),
                    )
                }
                if (status == DownloadStatus.FAILED && !job.errorMessage.isNullOrBlank()) {
                    Text(
                        text = job.errorMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = VybeError.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Options for ${job.title}",
                        tint = VybeTextSecondary,
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = VybeSurfaceElevated,
                ) {
                    when (status) {
                        DownloadStatus.DOWNLOADING -> {
                            DropdownMenuItem(
                                text = { Text("Pause", color = Color.White) },
                                leadingIcon = { Icon(Icons.Rounded.Pause, null, tint = VybeAccent) },
                                onClick = { menuExpanded = false; onPause() },
                            )
                            DropdownMenuItem(
                                text = { Text("Cancel", color = VybeError) },
                                leadingIcon = { Icon(Icons.Rounded.Close, null, tint = VybeError) },
                                onClick = { menuExpanded = false; onCancel() },
                            )
                        }
                        DownloadStatus.PAUSED, DownloadStatus.QUEUED -> {
                            DropdownMenuItem(
                                text = { Text("Resume", color = Color.White) },
                                leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, tint = VybeAccent) },
                                onClick = { menuExpanded = false; onResume() },
                            )
                            DropdownMenuItem(
                                text = { Text("Cancel", color = VybeError) },
                                leadingIcon = { Icon(Icons.Rounded.Close, null, tint = VybeError) },
                                onClick = { menuExpanded = false; onCancel() },
                            )
                        }
                        DownloadStatus.FAILED, DownloadStatus.CANCELLED -> {
                            DropdownMenuItem(
                                text = { Text("Retry", color = Color.White) },
                                leadingIcon = { Icon(Icons.Rounded.Refresh, null, tint = VybeAccent) },
                                onClick = { menuExpanded = false; onResume() },
                            )
                            DropdownMenuItem(
                                text = { Text("Remove", color = VybeTextSecondary) },
                                leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = VybeTextSecondary) },
                                onClick = { menuExpanded = false; onRemove() },
                            )
                        }
                        DownloadStatus.COMPLETED -> {
                            DropdownMenuItem(
                                text = { Text("Play / Open", color = Color.White) },
                                leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, tint = VybeAccent) },
                                onClick = { menuExpanded = false; onOpen() },
                            )
                            DropdownMenuItem(
                                text = { Text("Share", color = Color.White) },
                                leadingIcon = { Icon(Icons.Rounded.Share, null, tint = Color.White) },
                                onClick = { menuExpanded = false; onShare() },
                            )
                            DropdownMenuItem(
                                text = { Text("Convert Format", color = Color.White) },
                                leadingIcon = { Icon(Icons.Rounded.Transform, null, tint = VybeAccent) },
                                onClick = { menuExpanded = false; onConvert() },
                            )
                            DropdownMenuItem(
                                text = { Text("Remove from list", color = VybeTextSecondary) },
                                leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = VybeTextSecondary) },
                                onClick = { menuExpanded = false; onRemove() },
                            )
                        }
                    }
                }
            }
        }
    }
}
