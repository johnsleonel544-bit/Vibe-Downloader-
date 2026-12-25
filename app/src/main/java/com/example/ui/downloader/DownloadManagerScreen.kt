package com.example.ui.downloader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.DownloadStatus
import com.example.core.EngineType
import com.example.core.FormatUtils
import com.example.data.local.DownloadJobEntity
import com.example.ui.components.EngineBadge
import com.example.ui.components.VybeEmptyState
import com.example.ui.components.VybeMediaThumbnail
import com.example.ui.theme.VybeAccent
import com.example.ui.theme.VybeBackground
import com.example.ui.theme.VybeBorder
import com.example.ui.theme.VybeError
import com.example.ui.theme.VybeInfo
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
    onOpenFile: (DownloadJobEntity) -> Unit,
    onShareFile: (DownloadJobEntity) -> Unit,
    onOpenConverter: () -> Unit,
    onGoToSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableStateOf(DownloadFilterTab.ALL) }

    val filtered = remember(jobs, selectedTab) {
        when (selectedTab) {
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
    }

    val activeCount = remember(jobs) { jobs.count { it.status == DownloadStatus.DOWNLOADING.name } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VybeBackground)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Downloads",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = if (activeCount > 0) "$activeCount active transfer(s)" else "${jobs.size} total job(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = VybeTextSecondary,
                )
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = VybeSurface,
                border = BorderStroke(1.dp, VybeBorder),
                modifier = Modifier
                    .clickable(onClick = onOpenConverter)
                    .testTag("open_converter_from_downloads"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.Transform, contentDescription = null, tint = VybeAccent, modifier = Modifier.size(16.dp))
                    Text("Convert", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onBackground)
                }
            }
        }

        // Filter Chips Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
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
                    shape = RoundedCornerShape(20.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else VybeSurface,
                    border = BorderStroke(1.dp, if (selected) VybeAccent.copy(alpha = 0.7f) else VybeBorder),
                    modifier = Modifier
                        .clickable { selectedTab = tab }
                        .testTag("download_tab_${tab.name.lowercase()}"),
                ) {
                    Text(
                        text = "${tab.label} ($count)",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) VybeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            VybeEmptyState(
                icon = Icons.Rounded.Download,
                title = "No downloads in ${selectedTab.label}",
                message = "Paste a direct media URL (.mp4, .mp3, .m4a, .wav) or inspect a supported link from the Search screen.",
                actionLabel = "Go to Search",
                onAction = onGoToSearch,
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(filtered, key = { it.id }) { job ->
                    DownloadJobCard(
                        job = job,
                        onPause = { onPause(job.id) },
                        onResume = { onResume(job.id) },
                        onCancel = { onCancel(job.id) },
                        onRemove = { onRemove(job.id) },
                        onOpen = { onOpenFile(job) },
                        onShare = { onShareFile(job) },
                    )
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }
}

@Composable
private fun DownloadJobCard(
    job: DownloadJobEntity,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onRemove: () -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit,
) {
    val status = runCatching { DownloadStatus.valueOf(job.status) }.getOrDefault(DownloadStatus.QUEUED)
    val engine = runCatching { EngineType.valueOf(job.engineUsed) }.getOrDefault(EngineType.LOCAL_DIRECT)
    val statusColor = when (status) {
        DownloadStatus.COMPLETED -> VybeSuccess
        DownloadStatus.DOWNLOADING -> VybeAccent
        DownloadStatus.PAUSED -> VybeWarning
        DownloadStatus.FAILED, DownloadStatus.CANCELLED -> VybeError
        DownloadStatus.QUEUED -> VybeInfo
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = VybeSurface,
        border = BorderStroke(1.dp, VybeBorder),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                VybeMediaThumbnail(
                    model = job.thumbnailUrl,
                    contentDescription = job.title,
                    cornerRadiusDp = 12,
                    modifier = Modifier.size(56.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = job.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = status.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                            fontWeight = FontWeight.Bold,
                        )
                        Text("•", color = VybeTextMuted, style = MaterialTheme.typography.labelSmall)
                        Text(
                            text = job.fileExtension.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = VybeTextSecondary,
                        )
                        Text("•", color = VybeTextMuted, style = MaterialTheme.typography.labelSmall)
                        EngineBadge(engine = engine)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Real byte-based progress indicator
            if (status == DownloadStatus.DOWNLOADING || status == DownloadStatus.PAUSED || status == DownloadStatus.QUEUED) {
                LinearProgressIndicator(
                    progress = { job.progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (status == DownloadStatus.PAUSED) VybeWarning else VybeAccent,
                    trackColor = VybeSurfaceElevated,
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = buildString {
                            append(FormatUtils.formatBytes(job.downloadedBytes))
                            if (job.totalBytes > 0L) append(" / ${FormatUtils.formatBytes(job.totalBytes)}")
                            if (job.progress > 0f) append(" (${(job.progress * 100).toInt()}%)")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = VybeTextSecondary,
                    )
                    val metaRight = buildString {
                        if (job.speedBytesPerSec > 0L && status == DownloadStatus.DOWNLOADING) {
                            append(FormatUtils.formatSpeed(job.speedBytesPerSec))
                            val rem = (job.totalBytes - job.downloadedBytes).coerceAtLeast(0L)
                            val eta = FormatUtils.formatEta(rem, job.speedBytesPerSec)
                            if (eta.isNotBlank()) append(" • $eta")
                        }
                    }
                    Text(
                        text = metaRight,
                        style = MaterialTheme.typography.labelSmall,
                        color = VybeAccent,
                    )
                }
            } else if (status == DownloadStatus.COMPLETED) {
                Text(
                    text = "${FormatUtils.formatBytes(job.totalBytes)} • Saved to ${job.outputPath?.substringAfterLast('/') ?: "App Downloads"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = VybeTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else if (!job.errorMessage.isNullOrBlank()) {
                Text(
                    text = job.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = VybeError,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(8.dp))

            // Actions row (all 48dp IconButtons!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when (status) {
                    DownloadStatus.DOWNLOADING -> {
                        IconButton(onClick = onPause) {
                            Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = VybeAccent)
                        }
                        IconButton(onClick = onCancel) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancel", tint = VybeError)
                        }
                    }
                    DownloadStatus.PAUSED, DownloadStatus.QUEUED -> {
                        IconButton(onClick = onResume) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume", tint = VybeAccent)
                        }
                        IconButton(onClick = onCancel) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancel", tint = VybeError)
                        }
                    }
                    DownloadStatus.FAILED, DownloadStatus.CANCELLED -> {
                        IconButton(onClick = onResume) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Retry", tint = VybeAccent)
                        }
                        IconButton(onClick = onRemove) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = VybeTextSecondary)
                        }
                    }
                    DownloadStatus.COMPLETED -> {
                        IconButton(onClick = onOpen) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = "Open file", tint = VybeAccent)
                        }
                        IconButton(onClick = onShare) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share file", tint = MaterialTheme.colorScheme.onBackground)
                        }
                        IconButton(onClick = onRemove) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove from history", tint = VybeTextSecondary)
                        }
                    }
                }
            }
        }
    }
}
