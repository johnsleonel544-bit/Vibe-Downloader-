package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.EngineMode
import com.example.core.FormatUtils
import com.example.data.backend.BackendDiagnostics
import com.example.data.local.VybeSettings
import com.example.ui.theme.VybeAccent
import com.example.ui.theme.VybeBackground
import com.example.ui.theme.VybeBorder
import com.example.ui.theme.VybeError
import com.example.ui.theme.VybeOnAccent
import com.example.ui.theme.VybeSuccess
import com.example.ui.theme.VybeSurface
import com.example.ui.theme.VybeSurfaceElevated
import com.example.ui.theme.VybeTextSecondary

@Composable
fun SettingsScreen(
    settings: VybeSettings,
    diagnostics: BackendDiagnostics,
    localCodecSummary: String,
    storageStats: Triple<Long, Long, Long>,
    onEngineModeChange: (EngineMode) -> Unit,
    onSaveBackend: (String, String) -> Unit,
    onRefreshDiagnostics: () -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onMaxConcurrentChange: (Int) -> Unit,
    onDefaultAudioChange: (String) -> Unit,
    onDefaultVideoChange: (String) -> Unit,
    onClipboardEnabledChange: (Boolean) -> Unit,
    onClipboardDedupChange: (Boolean) -> Unit,
    onPlaybackSpeedChange: (Float) -> Unit,
    onClearCache: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var serverUrl by remember { mutableStateOf(settings.backendBaseUrl) }
    var serverToken by remember { mutableStateOf(settings.backendApiToken) }

    LaunchedEffect(settings.backendBaseUrl, settings.backendApiToken) {
        if (serverUrl.isEmpty()) serverUrl = settings.backendBaseUrl
        if (serverToken.isEmpty()) serverToken = settings.backendApiToken
    }

    val (usedByApp, cacheBytes, freeBytes) = storageStats

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VybeBackground)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // PROCESSING & HYBRID ENGINE
            item {
                SettingsSection("Processing & Hybrid Engine") {
                    EngineMode.entries.forEach { mode ->
                        val selected = settings.engineMode == mode
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEngineModeChange(mode) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else VybeSurfaceElevated,
                            border = BorderStroke(1.dp, if (selected) VybeAccent else VybeBorder),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(mode.label, style = MaterialTheme.typography.titleSmall, color = if (selected) VybeAccent else MaterialTheme.colorScheme.onBackground)
                                Text(mode.description, style = MaterialTheme.typography.bodySmall, color = VybeTextSecondary)
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    // Backend diagnostics status
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = VybeSurfaceElevated,
                        border = BorderStroke(1.dp, VybeBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    imageVector = if (diagnostics.isOnline) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = if (diagnostics.isOnline) VybeSuccess else VybeError,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = if (diagnostics.isOnline) "Cloud Backend Connected" else "Cloud Backend Offline",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (diagnostics.isOnline) VybeSuccess else MaterialTheme.colorScheme.onBackground,
                                )
                            }
                            Text("Local Engine: $localCodecSummary", style = MaterialTheme.typography.labelSmall, color = VybeTextSecondary)
                            Text("Cloud yt-dlp: ${diagnostics.ytdlpVersion ?: "Not connected"}", style = MaterialTheme.typography.labelSmall, color = VybeTextSecondary)
                            Text("Cloud FFmpeg: ${diagnostics.ffmpegVersion ?: "Not connected"}", style = MaterialTheme.typography.labelSmall, color = VybeTextSecondary)
                            diagnostics.error?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = VybeError)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        label = { Text("FastAPI Server URL (HTTPS)") },
                        placeholder = { Text("https://api.yourserver.com") },
                        singleLine = true,
                        colors = fieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_server_url_input"),
                    )
                    OutlinedTextField(
                        value = serverToken,
                        onValueChange = { serverToken = it },
                        label = { Text("Bearer API Token (optional)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        colors = fieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onSaveBackend(serverUrl, serverToken) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = VybeAccent, contentColor = VybeOnAccent),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("save_backend_button"),
                        ) {
                            Text("Save & Connect", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onRefreshDiagnostics,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, VybeBorder),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Ping backend", tint = VybeAccent)
                        }
                    }
                }
            }

            // DOWNLOADS
            item {
                SettingsSection("Download") {
                    Text("Default Location: ${settings.downloadLocationLabel}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
                    OptionChipRow(
                        label = "Default Audio Format",
                        options = listOf("m4a", "mp3", "wav", "flac", "opus"),
                        selected = settings.defaultAudioFormat,
                        onSelect = onDefaultAudioChange,
                    )
                    OptionChipRow(
                        label = "Default Video Format",
                        options = listOf("mp4", "mov", "webm", "mkv"),
                        selected = settings.defaultVideoFormat,
                        onSelect = onDefaultVideoChange,
                    )
                    OptionChipRow(
                        label = "Max Concurrent Downloads",
                        options = listOf("1", "2", "3", "4"),
                        selected = settings.maxConcurrentDownloads.toString(),
                        onSelect = { it.toIntOrNull()?.let(onMaxConcurrentChange) },
                    )
                    ToggleSettingRow("Wi-Fi-only downloads", "Pause queued transfers on cellular data", settings.wifiOnlyDownloads, onWifiOnlyChange)
                    ToggleSettingRow("Download notifications", "Show ongoing foreground service progress", settings.downloadNotifications, onNotificationsChange)
                }
            }

            // CLIPBOARD
            item {
                SettingsSection("Clipboard Intelligence") {
                    ToggleSettingRow("Detect media links on open", "Foreground-only privacy-safe clipboard checks", settings.clipboardDetectionEnabled, onClipboardEnabledChange)
                    ToggleSettingRow("Ignore dismissed duplicates", "Do not re-prompt for the same URL", settings.clipboardIgnoreDuplicates, onClipboardDedupChange)
                }
            }

            // PLAYER
            item {
                SettingsSection("Player") {
                    OptionChipRow(
                        label = "Default Playback Speed",
                        options = listOf("0.75", "1.0", "1.25", "1.5", "2.0"),
                        selected = settings.defaultPlaybackSpeed.toString(),
                        onSelect = { it.toFloatOrNull()?.let(onPlaybackSpeedChange) },
                    )
                }
            }

            // STORAGE
            item {
                SettingsSection("Storage") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("VYBE Media Used", style = MaterialTheme.typography.bodyMedium, color = VybeTextSecondary)
                        Text(FormatUtils.formatBytes(usedByApp), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Temporary Cache", style = MaterialTheme.typography.bodyMedium, color = VybeTextSecondary)
                        Text(FormatUtils.formatBytes(cacheBytes), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Device Free Space", style = MaterialTheme.typography.bodyMedium, color = VybeTextSecondary)
                        Text(FormatUtils.formatBytes(freeBytes), style = MaterialTheme.typography.titleSmall, color = VybeSuccess)
                    }
                    OutlinedButton(
                        onClick = onClearCache,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, VybeBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("clear_cache_button"),
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = VybeAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Clear Cache", color = MaterialTheme.colorScheme.onBackground)
                    }
                }
            }

            // GENERAL & PRIVACY
            item {
                SettingsSection("About & Security") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = VybeAccent, modifier = Modifier.size(18.dp))
                        Text("VYBE Downloader • Version 1.0.0", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                    }
                    Text(
                        text = "HTTPS enforced for remote backends, client & server SSRF blocking, zero broad storage permissions, and foreground-only clipboard detection. Only process media you are authorized to access.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VybeTextSecondary,
                    )
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = VybeSurface,
        border = BorderStroke(1.dp, VybeBorder),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = VybeAccent)
            content()
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = VybeTextSecondary)
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = VybeOnAccent,
                checkedTrackColor = VybeAccent,
                uncheckedTrackColor = VybeSurfaceElevated,
            ),
        )
    }
}

@Composable
private fun OptionChipRow(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = VybeTextSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { opt ->
                val isSelected = opt == selected
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clickable { onSelect(opt) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else VybeSurfaceElevated,
                    border = BorderStroke(1.dp, if (isSelected) VybeAccent else VybeBorder),
                ) {
                    Column(
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = opt.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) VybeAccent else VybeTextSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = VybeAccent,
    unfocusedBorderColor = VybeBorder,
    focusedTextColor = MaterialTheme.colorScheme.onBackground,
    unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
    focusedLabelColor = VybeAccent,
    unfocusedLabelColor = VybeTextSecondary,
)
