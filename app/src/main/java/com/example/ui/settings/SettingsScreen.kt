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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Transform
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.theme.VybeTextMuted
import com.example.ui.theme.VybeTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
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
    onSaveGithubUrl: (String) -> Unit,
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
    onOpenConverter: () -> Unit = {},
    onOpenUrl: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showDownloadSheet by remember { mutableStateOf(false) }
    var showClipboardSheet by remember { mutableStateOf(false) }
    var showPlayerSheet by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showGithubDialog by remember { mutableStateOf(false) }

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
    var githubInput by remember { mutableStateOf(settings.githubRepoUrl) }

    LaunchedEffect(settings.backendBaseUrl, settings.backendApiToken, settings.githubRepoUrl) {
        serverUrl = settings.backendBaseUrl
        serverToken = settings.backendApiToken
        githubInput = settings.githubRepoUrl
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
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp, fontWeight = FontWeight.Bold),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 28.dp),
        ) {
            // General (Image 6 flat list style)
            item { SettingsGroupHeader("General") }
            item {
                SettingsRow(
                    icon = Icons.Outlined.Download,
                    label = "Download settings",
                    value = "${settings.defaultVideoFormat.uppercase()} / ${settings.defaultAudioFormat.uppercase()}",
                    onClick = { showDownloadSheet = true },
                )
            }
            item {
                SettingsRow(
                    icon = Icons.Outlined.Notifications,
                    label = "Notification settings",
                    value = if (settings.downloadNotifications) "On" else "Off",
                    onClick = { onNotificationsChange(!settings.downloadNotifications) },
                )
            }
            item {
                SettingsRow(
                    icon = Icons.Outlined.ContentPaste,
                    label = "Clipboard link detection",
                    value = if (settings.clipboardDetectionEnabled) "On" else "Off",
                    onClick = { showClipboardSheet = true },
                )
            }
            item {
                SettingsRow(
                    icon = Icons.Outlined.PlayCircle,
                    label = "Player speed",
                    value = "${settings.defaultPlaybackSpeed}x",
                    onClick = { showPlayerSheet = true },
                )
            }

            // Download tools
            item { SettingsGroupHeader("Download tools") }
            item {
                SettingsRow(
                    icon = Icons.Outlined.Transform,
                    label = "Media converter",
                    onClick = onOpenConverter,
                )
            }
            item {
                SettingsRow(
                    icon = Icons.Outlined.Lock,
                    label = if (isConfigUnlocked) "Advanced configuration (Unlocked)" else "Advanced configuration",
                    value = if (isConfigUnlocked) "Open" else "Locked",
                    onClick = {
                        if (!isConfigUnlocked) {
                            pinInput = ""
                            pinError = null
                            showPinDialog = true
                        }
                    },
                    modifier = Modifier.testTag("unlock_cloud_config_card"),
                )
            }

            if (isConfigUnlocked) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = VybeSurface,
                        border = BorderStroke(1.dp, VybeBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = VybeSuccess, modifier = Modifier.size(18.dp))
                                    Text("Cloud Engine Config", style = MaterialTheme.typography.titleSmall, color = VybeSuccess)
                                }
                                Row {
                                    TextButton(onClick = {
                                        newPinInput = ""
                                        confirmPinInput = ""
                                        changePinError = null
                                        showChangePinDialog = true
                                    }) { Text("Change Code", color = VybeAccent) }
                                    TextButton(onClick = { isConfigUnlocked = false }) { Text("Lock", color = VybeTextSecondary) }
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
                                        Text(mode.label, style = MaterialTheme.typography.titleSmall, color = if (selected) VybeAccent else Color.White)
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
                                            color = if (diagnostics.isOnline) VybeSuccess else Color.White,
                                        )
                                    }
                                    Text("Local: $localCodecSummary", style = MaterialTheme.typography.labelSmall, color = VybeTextSecondary)
                                    Text("yt-dlp: ${diagnostics.ytdlpVersion ?: "—"}", style = MaterialTheme.typography.labelSmall, color = VybeTextSecondary)
                                    Text("FFmpeg: ${diagnostics.ffmpegVersion ?: "—"}", style = MaterialTheme.typography.labelSmall, color = VybeTextSecondary)
                                    Text("Deno JS: ${diagnostics.denoVersion ?: "—"}", style = MaterialTheme.typography.labelSmall, color = VybeTextSecondary)
                                    diagnostics.error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = VybeError) }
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
            }

            // Storage
            item { SettingsGroupHeader("Storage") }
            item {
                SettingsRow(
                    icon = Icons.Outlined.Folder,
                    label = "Downloads & media",
                    value = FormatUtils.formatBytes(usedByApp),
                    onClick = {},
                    showChevron = false,
                )
            }
            item {
                SettingsRow(
                    icon = Icons.Outlined.DeleteOutline,
                    label = "Clear temporary files",
                    value = FormatUtils.formatBytes(cacheBytes),
                    onClick = onClearCache,
                    modifier = Modifier.testTag("clear_cache_button"),
                )
            }
            item {
                SettingsRow(
                    icon = Icons.Outlined.Folder,
                    label = "Free space",
                    value = FormatUtils.formatBytes(freeBytes),
                    onClick = {},
                    showChevron = false,
                )
            }

            // Info (Image 6) — includes real configurable GitHub repo + Latest Release links
            item { SettingsGroupHeader("Info") }
            item {
                SettingsRow(
                    icon = Icons.Outlined.Code,
                    label = "GitHub repository",
                    value = if (settings.githubRepoUrl.isNotBlank()) "Open" else "Not set",
                    onClick = {
                        if (settings.githubRepoUrl.isNotBlank()) onOpenUrl(settings.githubRepoUrl)
                        else showGithubDialog = true
                    },
                    modifier = Modifier.testTag("settings_github_repo_row"),
                )
            }
            if (settings.githubRepoUrl.isNotBlank()) {
                item {
                    SettingsRow(
                        icon = Icons.Outlined.NewReleases,
                        label = "Latest release",
                        value = "GitHub",
                        onClick = { onOpenUrl("${settings.githubRepoUrl.trimEnd('/')}/releases/latest") },
                        modifier = Modifier.testTag("settings_github_release_row"),
                    )
                }
                item {
                    SettingsRow(
                        icon = Icons.Outlined.Code,
                        label = "Edit GitHub link",
                        onClick = { showGithubDialog = true },
                    )
                }
            }
            item {
                SettingsRow(
                    icon = Icons.Outlined.Language,
                    label = "APP Language",
                    value = "${settings.language} (US)",
                    onClick = {},
                    showChevron = false,
                )
            }
            item {
                SettingsRow(
                    icon = Icons.Outlined.Info,
                    label = "About VYBE",
                    value = "v1.0.0",
                    onClick = { showAboutDialog = true },
                )
            }
        }
    }

    // Download Settings Bottom Sheet
    if (showDownloadSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showDownloadSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("Download settings", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Color.White)
                OptionChipRow("Default Audio Format", listOf("mp3", "m4a", "wav", "flac", "opus"), settings.defaultAudioFormat, onDefaultAudioChange)
                OptionChipRow("Default Video Format", listOf("mp4", "mov", "webm", "mkv"), settings.defaultVideoFormat, onDefaultVideoChange)
                OptionChipRow("Simultaneous Downloads", listOf("1", "2", "3", "4"), settings.maxConcurrentDownloads.toString()) {
                    it.toIntOrNull()?.let(onMaxConcurrentChange)
                }
                ToggleSettingRow("Wi-Fi only", "Pause downloads on mobile data", settings.wifiOnlyDownloads, onWifiOnlyChange)
                ToggleSettingRow("Notifications", "Show download progress in status bar", settings.downloadNotifications, onNotificationsChange)
            }
        }
    }

    if (showClipboardSheet) {
        ModalBottomSheet(
            onDismissRequest = { showClipboardSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Clipboard", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Color.White)
                ToggleSettingRow("Detect copied links", "Suggest downloading copied links when opening the app", settings.clipboardDetectionEnabled, onClipboardEnabledChange)
                ToggleSettingRow("Skip dismissed links", "Don't ask again for the same link", settings.clipboardIgnoreDuplicates, onClipboardDedupChange)
            }
        }
    }

    if (showPlayerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPlayerSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Player speed", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Color.White)
                OptionChipRow("Default Speed", listOf("0.75", "1.0", "1.25", "1.5", "2.0"), settings.defaultPlaybackSpeed.toString()) {
                    it.toFloatOrNull()?.let(onPlaybackSpeedChange)
                }
            }
        }
    }

    if (showGithubDialog) {
        AlertDialog(
            onDismissRequest = { showGithubDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("GitHub Repository URL") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Enter the public GitHub repository URL for VYBE Downloader (for example, https://github.com/owner/repo).",
                        style = MaterialTheme.typography.bodySmall,
                        color = VybeTextSecondary,
                    )
                    OutlinedTextField(
                        value = githubInput,
                        onValueChange = { githubInput = it },
                        label = { Text("Repository URL") },
                        singleLine = true,
                        colors = fieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveGithubUrl(githubInput)
                        showGithubDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VybeAccent, contentColor = VybeOnAccent),
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showGithubDialog = false }) { Text("Cancel", color = VybeTextSecondary) }
            },
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("VYBE Downloader") },
            text = {
                Text(
                    "Version 1.0.0\nSimple media downloads, format conversion, and playback. Only download content you have permission to save.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VybeTextSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Close", color = VybeAccent) }
            },
        )
    }

    // Passcode Unlock Dialog
    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Enter Passcode") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter the access code to view or edit cloud configuration.", style = MaterialTheme.typography.bodySmall, color = VybeTextSecondary)
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it; pinError = null },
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
                    pinError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = VybeError) }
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
                ) { Text("Unlock") }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("Cancel", color = VybeTextSecondary) }
            },
        )
    }

    if (showChangePinDialog) {
        AlertDialog(
            onDismissRequest = { showChangePinDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Change Passcode") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newPinInput,
                        onValueChange = { newPinInput = it; changePinError = null },
                        label = { Text("New passcode (4+ digits)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        colors = fieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = confirmPinInput,
                        onValueChange = { confirmPinInput = it; changePinError = null },
                        label = { Text("Confirm passcode") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        isError = changePinError != null,
                        colors = fieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    changePinError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = VybeError) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            newPinInput.length < 4 -> changePinError = "Use at least 4 characters"
                            newPinInput != confirmPinInput -> changePinError = "Passcodes do not match"
                            else -> { onUpdatePin(newPinInput); showChangePinDialog = false }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VybeAccent, contentColor = VybeOnAccent),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showChangePinDialog = false }) { Text("Cancel", color = VybeTextSecondary) }
            },
        )
    }
}

@Composable
private fun SettingsGroupHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
        color = VybeTextMuted,
        modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 6.dp),
    )
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
    showChevron: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color(0xFFC8C8C8),
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
            color = Color.White,
            modifier = Modifier.weight(1f),
        )
        if (!value.isNullOrBlank()) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = VybeTextMuted,
            )
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = VybeTextMuted,
                modifier = Modifier.size(20.dp),
            )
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
            Text(title, style = MaterialTheme.typography.bodyLarge, color = Color.White)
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
                    Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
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
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedLabelColor = VybeAccent,
    unfocusedLabelColor = VybeTextSecondary,
)
