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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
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
    onVerifyPin: (String) -> Boolean,
    onUpdatePin: (String) -> Unit,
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
    var isConfigUnlocked by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    var showChangePinDialog by remember { mutableStateOf(false) }
    var newPinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var changePinError by remember { mutableStateOf<String?>(null) }

    var serverUrl by remember { mutableStateOf(settings.backendBaseUrl) }
    var serverToken by remember { mutableStateOf(settings.backendApiToken) }

    LaunchedEffect(settings.backendBaseUrl, settings.backendApiToken) {
        serverUrl = settings.backendBaseUrl
        serverToken = settings.backendApiToken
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
            // DOWNLOADS
            item {
                SettingsSection("Downloads") {
                    Text("Save Location: ${settings.downloadLocationLabel}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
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
                        label = "Simultaneous Downloads",
                        options = listOf("1", "2", "3", "4"),
                        selected = settings.maxConcurrentDownloads.toString(),
                        onSelect = { it.toIntOrNull()?.let(onMaxConcurrentChange) },
                    )
                    ToggleSettingRow("Wi-Fi only", "Pause downloads on mobile data", settings.wifiOnlyDownloads, onWifiOnlyChange)
                    ToggleSettingRow("Notifications", "Show download progress in status bar", settings.downloadNotifications, onNotificationsChange)
                }
            }

            // CLIPBOARD
            item {
                SettingsSection("Clipboard") {
                    ToggleSettingRow("Detect copied links", "Suggest downloading links when you open the app", settings.clipboardDetectionEnabled, onClipboardEnabledChange)
                    ToggleSettingRow("Skip dismissed links", "Don't ask again for the same link", settings.clipboardIgnoreDuplicates, onClipboardDedupChange)
                }
            }

            // PLAYER
            item {
                SettingsSection("Player") {
                    OptionChipRow(
                        label = "Default Speed",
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
                        Text("Downloads & Media", style = MaterialTheme.typography.bodyMedium, color = VybeTextSecondary)
                        Text(FormatUtils.formatBytes(usedByApp), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Temporary Files", style = MaterialTheme.typography.bodyMedium, color = VybeTextSecondary)
                        Text(FormatUtils.formatBytes(cacheBytes), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Free Space", style = MaterialTheme.typography.bodyMedium, color = VybeTextSecondary)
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
                        Text("Clear Temporary Files", color = MaterialTheme.colorScheme.onBackground)
                    }
                }
            }

            // LOCKED ADMIN / CLOUD CONFIGURATION GATE
            item {
                if (!isConfigUnlocked) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                pinInput = ""
                                pinError = null
                                showPinDialog = true
                            }
                            .testTag("unlock_cloud_config_card"),
                        shape = RoundedCornerShape(18.dp),
                        color = VybeSurface,
                        border = BorderStroke(1.dp, VybeBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = VybeTextSecondary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Advanced Configuration", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                                Text("Locked • Enter passcode to view or edit", style = MaterialTheme.typography.bodySmall, color = VybeTextSecondary)
                            }
                            Text("Unlock", style = MaterialTheme.typography.labelLarge, color = VybeAccent)
                        }
                    }
                } else {
                    SettingsSection("Cloud Engine Config (Unlocked)") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = VybeSuccess, modifier = Modifier.size(18.dp))
                                Text("Unlocked", style = MaterialTheme.typography.labelMedium, color = VybeSuccess)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = {
                                    newPinInput = ""
                                    confirmPinInput = ""
                                    changePinError = null
                                    showChangePinDialog = true
                                }) {
                                    Text("Change Code", color = VybeAccent)
                                }
                                TextButton(onClick = { isConfigUnlocked = false }) {
                                    Text("Lock", color = VybeTextSecondary)
                                }
                            }
                        }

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
                                        text = if (diagnostics.isOnline) "Connected" else "Offline / Waking Up",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (diagnostics.isOnline) VybeSuccess else MaterialTheme.colorScheme.onBackground,
                                    )
                                }
                                Text("Local: $localCodecSummary", style = MaterialTheme.typography.labelSmall, color = VybeTextSecondary)
                                Text("yt-dlp: ${diagnostics.ytdlpVersion ?: "—"}", style = MaterialTheme.typography.labelSmall, color = VybeTextSecondary)
                                Text("FFmpeg: ${diagnostics.ffmpegVersion ?: "—"}", style = MaterialTheme.typography.labelSmall, color = VybeTextSecondary)
                                diagnostics.error?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = VybeError)
                                }
                            }
                        }

                        OutlinedTextField(
                            value = serverUrl,
                            onValueChange = { serverUrl = it },
                            label = { Text("Server URL") },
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
                            label = { Text("API Token") },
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
                                Icon(Icons.Rounded.Refresh, contentDescription = "Test connection", tint = VybeAccent)
                            }
                        }
                    }
                }
            }

            // ABOUT
            item {
                SettingsSection("About") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = VybeAccent, modifier = Modifier.size(18.dp))
                        Text("VYBE Downloader • Version 1.0.0", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                    }
                    Text(
                        text = "Simple media downloads, conversion, and playback. Only download content you have permission to save.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VybeTextSecondary,
                    )
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    // Passcode Unlock Dialog
    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Enter Passcode") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Enter the access code to view or edit cloud configuration.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VybeTextSecondary,
                    )
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = {
                            pinInput = it
                            pinError = null
                        },
                        label = { Text("Passcode") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        isError = pinError != null,
                        colors = fieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cloud_config_pin_input"),
                    )
                    pinError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = VybeError)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (onVerifyPin(pinInput)) {
                            isConfigUnlocked = true
                            showPinDialog = false
                            pinInput = ""
                            pinError = null
                        } else {
                            pinError = "Incorrect passcode"
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VybeAccent, contentColor = VybeOnAccent),
                    modifier = Modifier.testTag("cloud_config_unlock_button"),
                ) {
                    Text("Unlock")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) {
                    Text("Cancel", color = VybeTextSecondary)
                }
            },
        )
    }

    // Change Passcode Dialog
    if (showChangePinDialog) {
        AlertDialog(
            onDismissRequest = { showChangePinDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Change Passcode") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newPinInput,
                        onValueChange = {
                            newPinInput = it
                            changePinError = null
                        },
                        label = { Text("New passcode (4+ digits)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        colors = fieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = confirmPinInput,
                        onValueChange = {
                            confirmPinInput = it
                            changePinError = null
                        },
                        label = { Text("Confirm passcode") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        isError = changePinError != null,
                        colors = fieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    changePinError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = VybeError)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            newPinInput.length < 4 -> changePinError = "Use at least 4 characters"
                            newPinInput != confirmPinInput -> changePinError = "Passcodes do not match"
                            else -> {
                                onUpdatePin(newPinInput)
                                showChangePinDialog = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VybeAccent, contentColor = VybeOnAccent),
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangePinDialog = false }) {
                    Text("Cancel", color = VybeTextSecondary)
                }
            },
        )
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
