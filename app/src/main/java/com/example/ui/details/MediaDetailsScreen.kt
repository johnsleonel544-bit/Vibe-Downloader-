package com.example.ui.details

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.FormatUtils
import com.example.core.InspectedMedia
import com.example.core.MediaFormatOption
import com.example.ui.components.EngineBadge
import com.example.ui.components.VybeMediaThumbnail
import com.example.ui.theme.VybeAccent
import com.example.ui.theme.VybeBackground
import com.example.ui.theme.VybeBorder
import com.example.ui.theme.VybeOnAccent
import com.example.ui.theme.VybeSurface
import com.example.ui.theme.VybeTextSecondary

@Composable
fun MediaDetailsScreen(
    media: InspectedMedia,
    engineNote: String,
    onBack: () -> Unit,
    onStartDownload: (MediaFormatOption) -> Unit,
    onOpenConverter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    var selectedFormat by remember(media.id) {
        mutableStateOf(media.formats.firstOrNull())
    }
    var pendingConfirm by remember { mutableStateOf<MediaFormatOption?>(null) }

    val videoFormats = remember(media) { media.formats.filter { it.kind == "video" } }
    val audioFormats = remember(media) { media.formats.filter { it.kind == "audio" } }
    val subFormats = remember(media) { media.subtitles + media.formats.filter { it.kind == "subtitle" } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VybeBackground)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("details_back_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Text(
                text = "Media Details",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            EngineBadge(engine = media.engineUsed)
            Spacer(Modifier.width(12.dp))
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Thumbnail Hero
            item {
                VybeMediaThumbnail(
                    model = media.thumbnailUrl,
                    contentDescription = media.title,
                    cornerRadiusDp = 18,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f),
                )
            }

            // Title & metadata
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = media.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = buildString {
                            append(media.creator)
                            append(" • ")
                            append(media.platform.displayName)
                            if (media.durationSec > 0L) {
                                append(" • ")
                                append(FormatUtils.formatDurationSeconds(media.durationSec))
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = VybeTextSecondary,
                    )
                    if (engineNote.isNotBlank()) {
                        Text(
                            text = engineNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = VybeAccent,
                        )
                    }
                    if (media.description.isNotBlank()) {
                        Text(
                            text = media.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = VybeTextSecondary,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Video Formats
            if (videoFormats.isNotEmpty()) {
                item {
                    Text("Video Formats", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                }
                items(videoFormats, key = { it.formatId }) { fmt ->
                    FormatOptionRow(
                        option = fmt,
                        selected = selectedFormat?.formatId == fmt.formatId,
                        onClick = { selectedFormat = fmt },
                    )
                }
            }

            // Audio Formats
            if (audioFormats.isNotEmpty()) {
                item {
                    Text("Audio Formats", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                }
                items(audioFormats, key = { it.formatId }) { fmt ->
                    FormatOptionRow(
                        option = fmt,
                        selected = selectedFormat?.formatId == fmt.formatId,
                        onClick = { selectedFormat = fmt },
                    )
                }
            }

            // Subtitle Formats
            if (subFormats.isNotEmpty()) {
                item {
                    Text("Subtitles", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                }
                items(subFormats, key = { it.formatId }) { fmt ->
                    FormatOptionRow(
                        option = fmt,
                        selected = selectedFormat?.formatId == fmt.formatId,
                        onClick = { selectedFormat = fmt },
                    )
                }
            }

            // Secondary actions
            item {
                OutlinedButton(
                    onClick = onOpenConverter,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, VybeBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Icon(Icons.Rounded.Transform, contentDescription = null, modifier = Modifier.size(18.dp), tint = VybeAccent)
                    Spacer(Modifier.width(8.dp))
                    Text("Open Converter Studio", color = MaterialTheme.colorScheme.onBackground)
                }
                Spacer(Modifier.height(16.dp))
            }
        }

        // Sticky bottom download CTA
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, VybeBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedFormat?.label ?: "Select format",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = selectedFormat?.fileSizeBytes?.let(FormatUtils::formatBytes) ?: "Size determined on transfer",
                        style = MaterialTheme.typography.bodySmall,
                        color = VybeTextSecondary,
                    )
                }
                Button(
                    onClick = {
                        val fmt = selectedFormat ?: return@Button
                        if ((fmt.fileSizeBytes ?: 0L) > 50L * 1024L * 1024L) {
                            pendingConfirm = fmt
                        } else {
                            onStartDownload(fmt)
                        }
                    },
                    enabled = selectedFormat != null,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VybeAccent,
                        contentColor = VybeOnAccent,
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("start_download_button"),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Download", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    pendingConfirm?.let { fmt ->
        AlertDialog(
            onDismissRequest = { pendingConfirm = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Large Download Confirmation") },
            text = {
                Text(
                    "\"${media.title}\" (${fmt.label}) is ${FormatUtils.formatBytes(fmt.fileSizeBytes ?: 0L)}. Continue downloading?",
                    color = VybeTextSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingConfirm = null
                        onStartDownload(fmt)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VybeAccent, contentColor = VybeOnAccent),
                ) {
                    Text("Start Download")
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
private fun FormatOptionRow(
    option: MediaFormatOption,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else VybeSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) VybeAccent.copy(alpha = 0.7f) else VybeBorder,
        ),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = when (option.kind) {
                    "audio" -> Icons.Rounded.Audiotrack
                    "subtitle" -> Icons.Rounded.Subtitles
                    else -> Icons.Rounded.Videocam
                },
                contentDescription = null,
                tint = if (selected) VybeAccent else VybeTextSecondary,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = option.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = buildString {
                        append(option.ext.uppercase())
                        option.resolution?.let { append(" • $it") }
                        option.vcodec?.let { append(" • $it") }
                        option.acodec?.let { append(" • $it") }
                        option.abrKbps?.let { append(" • ${it}kbps") }
                        option.language?.let { append(" • $it") }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = VybeTextSecondary,
                )
            }
            Text(
                text = option.fileSizeBytes?.let(FormatUtils::formatBytes) ?: "Auto",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Icon(
                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) VybeAccent else VybeTextSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
