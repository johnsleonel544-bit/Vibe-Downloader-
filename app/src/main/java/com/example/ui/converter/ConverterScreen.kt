package com.example.ui.converter

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.core.EngineType
import com.example.core.FormatUtils
import com.example.data.backend.BackendDiagnostics
import com.example.data.local.ConversionJobEntity
import com.example.ui.components.EngineBadge
import com.example.ui.theme.VybeAccent
import com.example.ui.theme.VybeBackground
import com.example.ui.theme.VybeBorder
import com.example.ui.theme.VybeError
import com.example.ui.theme.VybeInfo
import com.example.ui.theme.VybeOnAccent
import com.example.ui.theme.VybeSuccess
import com.example.ui.theme.VybeSurface
import com.example.ui.theme.VybeSurfaceElevated
import com.example.ui.theme.VybeTextSecondary

@Composable
fun ConverterScreen(
    conversions: List<ConversionJobEntity>,
    diagnostics: BackendDiagnostics,
    localFormats: List<String>,
    queryDisplayName: (Uri) -> String?,
    onBack: () -> Unit,
    onStartConversion: (
        inputUri: Uri,
        outputBaseName: String,
        targetFormat: String,
        audioBitrateKbps: Int,
        sampleRateHz: Int,
        resolution: String?,
    ) -> Unit,
    onCancelConversion: (String) -> Unit,
    onRemoveConversion: (String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val audioFormats = listOf("m4a", "aac", "wav", "mp3", "flac", "opus", "ogg")
    val videoFormats = listOf("mp4", "mov", "webm", "mkv", "avi")
    val bitrates = listOf(128, 192, 256, 320)
    val sampleRates = listOf(44100, 48000)
    val resolutions = listOf("Original", "1080p", "720p", "480p")

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var inputLabel by remember { mutableStateOf("") }
    var outputName by remember { mutableStateOf("") }
    var isAudioMode by remember { mutableStateOf(true) }
    var targetFormat by remember { mutableStateOf("m4a") }
    var bitrate by remember { mutableIntStateOf(192) }
    var sampleRate by remember { mutableIntStateOf(44100) }
    var resolution by remember { mutableStateOf("Original") }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            val name = queryDisplayName(uri) ?: "selected_media"
            inputLabel = name
            outputName = "${name.substringBeforeLast('.')}_converted"
        }
    }

    val isLocalSupported = targetFormat in localFormats
    val canProceed = selectedUri != null && outputName.isNotBlank() && (isLocalSupported || diagnostics.isOnline)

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
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("converter_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Converter Studio", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                Text("Real MediaCodec / MediaMuxer & Cloud FFmpeg", style = MaterialTheme.typography.labelSmall, color = VybeTextSecondary)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Input picker card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { mediaPicker.launch(arrayOf("audio/*", "video/*")) }
                        .testTag("converter_pick_file_card"),
                    shape = RoundedCornerShape(18.dp),
                    color = VybeSurface,
                    border = BorderStroke(
                        1.dp,
                        if (selectedUri != null) VybeAccent.copy(alpha = 0.6f) else VybeBorder,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.FileOpen, contentDescription = null, tint = VybeAccent, modifier = Modifier.size(24.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (selectedUri != null) inputLabel else "Choose Audio or Video File",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (selectedUri != null) "Tap to change source file" else "Uses Android SAF picker — zero storage permissions",
                                style = MaterialTheme.typography.bodySmall,
                                color = VybeTextSecondary,
                            )
                        }
                    }
                }
            }

            // Mode switch: Extract Audio / Video Container
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ModeTogglePill(
                        selected = isAudioMode,
                        icon = Icons.Rounded.Audiotrack,
                        label = "Audio Output",
                        onClick = {
                            isAudioMode = true
                            if (targetFormat !in audioFormats) targetFormat = "m4a"
                        },
                        modifier = Modifier.weight(1f),
                    )
                    ModeTogglePill(
                        selected = !isAudioMode,
                        icon = Icons.Rounded.Videocam,
                        label = "Video Output",
                        onClick = {
                            isAudioMode = false
                            if (targetFormat !in videoFormats) targetFormat = "mp4"
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Format chips with honest LOCAL vs FFmpeg indicator
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Target Format", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val list = if (isAudioMode) audioFormats else videoFormats
                        list.forEach { ext ->
                            val selected = ext == targetFormat
                            val native = ext in localFormats
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else VybeSurface,
                                border = BorderStroke(1.dp, if (selected) VybeAccent else VybeBorder),
                                modifier = Modifier.clickable { targetFormat = ext },
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = ext.uppercase(),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) VybeAccent else MaterialTheme.colorScheme.onBackground,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = if (native) "LOCAL" else "FFMPEG",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (native) VybeSuccess else VybeInfo,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Engine routing explanation card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = VybeSurface,
                    border = BorderStroke(1.dp, VybeBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = when {
                                isLocalSupported -> Icons.Rounded.Bolt
                                diagnostics.isOnline -> Icons.Rounded.CloudDone
                                else -> Icons.Rounded.CloudOff
                            },
                            contentDescription = null,
                            tint = when {
                                isLocalSupported -> VybeSuccess
                                diagnostics.isOnline -> VybeInfo
                                else -> VybeError
                            },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    isLocalSupported -> "Selected Engine: Local MediaCodec / MediaMuxer"
                                    diagnostics.isOnline -> "Selected Engine: Cloud FFmpeg"
                                    else -> "Requires Cloud FFmpeg Backend"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = when {
                                    isLocalSupported -> "Lossless container muxing & PCM WAV decoding run privately on device. Files are genuinely transcoded/muxed, never renamed."
                                    diagnostics.isOnline -> "Connected server supports ${targetFormat.uppercase()} encoding via FFmpeg."
                                    else -> "Connect a FastAPI backend in Settings, or switch to M4A, WAV, MP4, or MOV for local processing."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = VybeTextSecondary,
                            )
                        }
                        if (!isLocalSupported && !diagnostics.isOnline) {
                            Text(
                                text = "Setup",
                                style = MaterialTheme.typography.labelLarge,
                                color = VybeAccent,
                                modifier = Modifier
                                    .clickable(onClick = onOpenSettings)
                                    .padding(horizontal = 8.dp, vertical = 12.dp),
                            )
                        }
                    }
                }
            }

            // Quality & Filename Parameters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = outputName,
                        onValueChange = { outputName = it },
                        label = { Text("Output filename (without .$targetFormat)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = VybeAccent,
                            unfocusedBorderColor = VybeBorder,
                            focusedTextColor = MaterialTheme.colorScheme.onBackground,
                            unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Text("Audio Bitrate", style = MaterialTheme.typography.labelMedium, color = VybeTextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        bitrates.forEach { kbps ->
                            ChipSelect("$kbps kbps", bitrate == kbps, { bitrate = kbps }, Modifier.weight(1f))
                        }
                    }

                    Text("Sample Rate", style = MaterialTheme.typography.labelMedium, color = VybeTextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        sampleRates.forEach { hz ->
                            ChipSelect("${hz / 1000.0} kHz", sampleRate == hz, { sampleRate = hz }, Modifier.weight(1f))
                        }
                    }

                    if (!isAudioMode) {
                        Text("Video Resolution", style = MaterialTheme.typography.labelMedium, color = VybeTextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            resolutions.forEach { res ->
                                ChipSelect(res, resolution == res, { resolution = res }, Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Start conversion CTA
            item {
                Button(
                    onClick = {
                        val uri = selectedUri ?: return@Button
                        onStartConversion(
                            uri,
                            outputName,
                            targetFormat,
                            bitrate,
                            sampleRate,
                            resolution.takeIf { !isAudioMode && it != "Original" },
                        )
                    },
                    enabled = canProceed,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VybeAccent, contentColor = VybeOnAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("start_conversion_button"),
                ) {
                    Icon(Icons.Rounded.Transform, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Start Conversion", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }

            // Conversion History
            if (conversions.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Text("Conversion History", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                }
                items(conversions, key = { it.id }) { job ->
                    ConversionJobCard(
                        job = job,
                        onCancel = { onCancelConversion(job.id) },
                        onRemove = { onRemoveConversion(job.id) },
                    )
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun ModeTogglePill(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else VybeSurface,
        border = BorderStroke(1.dp, if (selected) VybeAccent else VybeBorder),
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) VybeAccent else VybeTextSecondary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) VybeAccent else MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun ChipSelect(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else VybeSurface,
        border = BorderStroke(1.dp, if (selected) VybeAccent else VybeBorder),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) VybeAccent else VybeTextSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ConversionJobCard(
    job: ConversionJobEntity,
    onCancel: () -> Unit,
    onRemove: () -> Unit,
) {
    val engine = runCatching { EngineType.valueOf(job.engineUsed) }.getOrDefault(EngineType.LOCAL_MEDIA_CODEC)
    val color = when (job.status) {
        "COMPLETED" -> VybeSuccess
        "CONVERTING" -> VybeAccent
        "FAILED", "CANCELLED" -> VybeError
        else -> VybeInfo
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = VybeSurface,
        border = BorderStroke(1.dp, VybeBorder),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(job.outputName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${job.inputFormat.uppercase()} → ${job.outputFormat.uppercase()} • ${job.status}", style = MaterialTheme.typography.labelSmall, color = color)
                }
                EngineBadge(engine = engine)
                if (job.status == "CONVERTING") {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel", tint = VybeError)
                    }
                } else {
                    IconButton(onClick = onRemove) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = VybeTextSecondary)
                    }
                }
            }
            if (job.status == "CONVERTING") {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { job.progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = VybeAccent,
                    trackColor = VybeSurfaceElevated,
                )
            } else if (job.status == "COMPLETED") {
                Spacer(Modifier.height(4.dp))
                Text("${FormatUtils.formatBytes(job.outputSizeBytes)} • Saved to Converted/", style = MaterialTheme.typography.bodySmall, color = VybeTextSecondary)
            } else if (!job.errorMessage.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(job.errorMessage, style = MaterialTheme.typography.bodySmall, color = VybeError, maxLines = 2)
            }
        }
    }
}
