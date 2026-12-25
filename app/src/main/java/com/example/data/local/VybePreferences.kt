package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.core.EngineMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.vybeDataStore: DataStore<Preferences> by preferencesDataStore(name = "vybe_settings")

data class VybeSettings(
    val engineMode: EngineMode = EngineMode.AUTOMATIC,
    val backendBaseUrl: String = BuildConfig.VYBE_BACKEND_URL.trim().trimEnd('/'),
    val backendApiToken: String = BuildConfig.VYBE_API_TOKEN.trim().takeUnless { it == "MY_VYBE_API_TOKEN" }.orEmpty(),
    val configPinHash: String = hashPin(BuildConfig.VYBE_CONFIG_PIN.ifBlank { "2468" }),
    val defaultAudioFormat: String = "m4a",
    val defaultVideoFormat: String = "mp4",
    val defaultQuality: String = "1080p",
    val maxConcurrentDownloads: Int = 2,
    val wifiOnlyDownloads: Boolean = false,
    val downloadNotifications: Boolean = true,
    val clipboardDetectionEnabled: Boolean = true,
    val clipboardIgnoreDuplicates: Boolean = true,
    val defaultPlaybackSpeed: Float = 1.0f,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = 0, // 0 off, 1 all, 2 one
    val downloadLocationLabel: String = "Downloads",
    val customDownloadTreeUri: String? = null,
    val language: String = "English",
    val githubRepoUrl: String = "",
    val lastDismissedClipboardHash: String = "",
)

fun hashPin(pin: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(pin.trim().toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
}

class VybePreferences(private val context: Context) {

    private object Keys {
        val ENGINE_MODE = stringPreferencesKey("engine_mode")
        val BACKEND_BASE_URL = stringPreferencesKey("backend_base_url")
        val BACKEND_API_TOKEN = stringPreferencesKey("backend_api_token")
        val CONFIG_PIN_HASH = stringPreferencesKey("config_pin_hash")
        val DEFAULT_AUDIO_FORMAT = stringPreferencesKey("default_audio_format")
        val DEFAULT_VIDEO_FORMAT = stringPreferencesKey("default_video_format")
        val DEFAULT_QUALITY = stringPreferencesKey("default_quality")
        val MAX_CONCURRENT = intPreferencesKey("max_concurrent_downloads")
        val WIFI_ONLY = booleanPreferencesKey("wifi_only_downloads")
        val DOWNLOAD_NOTIFS = booleanPreferencesKey("download_notifications")
        val CLIPBOARD_ENABLED = booleanPreferencesKey("clipboard_detection_enabled")
        val CLIPBOARD_DEDUP = booleanPreferencesKey("clipboard_ignore_duplicates")
        val PLAYBACK_SPEED = floatPreferencesKey("default_playback_speed")
        val SHUFFLE = booleanPreferencesKey("shuffle_enabled")
        val REPEAT_MODE = intPreferencesKey("repeat_mode")
        val DOWNLOAD_LOCATION_LABEL = stringPreferencesKey("download_location_label")
        val CUSTOM_TREE_URI = stringPreferencesKey("custom_download_tree_uri")
        val LANGUAGE = stringPreferencesKey("language")
        val GITHUB_REPO_URL = stringPreferencesKey("github_repo_url")
        val LAST_DISMISSED_CLIPBOARD = stringPreferencesKey("last_dismissed_clipboard_hash")
    }

    val settingsFlow: Flow<VybeSettings> = context.vybeDataStore.data.map { prefs ->
        val defaultUrl = BuildConfig.VYBE_BACKEND_URL.trim().trimEnd('/')
        val defaultToken = BuildConfig.VYBE_API_TOKEN.trim().takeUnless { it == "MY_VYBE_API_TOKEN" }.orEmpty()
        val defaultPinHash = hashPin(BuildConfig.VYBE_CONFIG_PIN.ifBlank { "2468" })

        val savedUrl = prefs[Keys.BACKEND_BASE_URL].orEmpty().trim().trimEnd('/')
        val savedToken = prefs[Keys.BACKEND_API_TOKEN].orEmpty().trim()

        VybeSettings(
            engineMode = runCatching {
                EngineMode.valueOf(prefs[Keys.ENGINE_MODE] ?: EngineMode.AUTOMATIC.name)
            }.getOrDefault(EngineMode.AUTOMATIC),
            backendBaseUrl = savedUrl.ifBlank { defaultUrl },
            backendApiToken = savedToken.ifBlank { defaultToken },
            configPinHash = prefs[Keys.CONFIG_PIN_HASH].orEmpty().ifBlank { defaultPinHash },
            defaultAudioFormat = prefs[Keys.DEFAULT_AUDIO_FORMAT] ?: "m4a",
            defaultVideoFormat = prefs[Keys.DEFAULT_VIDEO_FORMAT] ?: "mp4",
            defaultQuality = prefs[Keys.DEFAULT_QUALITY] ?: "1080p",
            maxConcurrentDownloads = (prefs[Keys.MAX_CONCURRENT] ?: 2).coerceIn(1, 5),
            wifiOnlyDownloads = prefs[Keys.WIFI_ONLY] ?: false,
            downloadNotifications = prefs[Keys.DOWNLOAD_NOTIFS] ?: true,
            clipboardDetectionEnabled = prefs[Keys.CLIPBOARD_ENABLED] ?: true,
            clipboardIgnoreDuplicates = prefs[Keys.CLIPBOARD_DEDUP] ?: true,
            defaultPlaybackSpeed = (prefs[Keys.PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.5f, 2.5f),
            shuffleEnabled = prefs[Keys.SHUFFLE] ?: false,
            repeatMode = (prefs[Keys.REPEAT_MODE] ?: 0).coerceIn(0, 2),
            downloadLocationLabel = prefs[Keys.DOWNLOAD_LOCATION_LABEL] ?: "Downloads",
            customDownloadTreeUri = prefs[Keys.CUSTOM_TREE_URI],
            language = prefs[Keys.LANGUAGE] ?: "English",
            githubRepoUrl = prefs[Keys.GITHUB_REPO_URL].orEmpty().trim(),
            lastDismissedClipboardHash = prefs[Keys.LAST_DISMISSED_CLIPBOARD] ?: "",
        )
    }

    suspend fun setEngineMode(mode: EngineMode) = edit { it[Keys.ENGINE_MODE] = mode.name }
    suspend fun setBackendConfig(url: String, token: String) = edit {
        it[Keys.BACKEND_BASE_URL] = url.trim().trimEnd('/')
        it[Keys.BACKEND_API_TOKEN] = token.trim()
    }
    suspend fun setConfigPin(newPin: String) = edit {
        it[Keys.CONFIG_PIN_HASH] = hashPin(newPin)
    }
    suspend fun setDefaultAudioFormat(ext: String) = edit { it[Keys.DEFAULT_AUDIO_FORMAT] = ext }
    suspend fun setDefaultVideoFormat(ext: String) = edit { it[Keys.DEFAULT_VIDEO_FORMAT] = ext }
    suspend fun setDefaultQuality(quality: String) = edit { it[Keys.DEFAULT_QUALITY] = quality }
    suspend fun setMaxConcurrentDownloads(count: Int) = edit { it[Keys.MAX_CONCURRENT] = count.coerceIn(1, 5) }
    suspend fun setWifiOnly(enabled: Boolean) = edit { it[Keys.WIFI_ONLY] = enabled }
    suspend fun setDownloadNotifications(enabled: Boolean) = edit { it[Keys.DOWNLOAD_NOTIFS] = enabled }
    suspend fun setClipboardDetection(enabled: Boolean) = edit { it[Keys.CLIPBOARD_ENABLED] = enabled }
    suspend fun setClipboardIgnoreDuplicates(enabled: Boolean) = edit { it[Keys.CLIPBOARD_DEDUP] = enabled }
    suspend fun setDefaultPlaybackSpeed(speed: Float) = edit { it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.5f, 2.5f) }
    suspend fun setShuffle(enabled: Boolean) = edit { it[Keys.SHUFFLE] = enabled }
    suspend fun setRepeatMode(mode: Int) = edit { it[Keys.REPEAT_MODE] = mode.coerceIn(0, 2) }
    suspend fun setCustomDownloadLocation(label: String, treeUri: String?) = edit {
        it[Keys.DOWNLOAD_LOCATION_LABEL] = label
        if (treeUri != null) it[Keys.CUSTOM_TREE_URI] = treeUri else it.remove(Keys.CUSTOM_TREE_URI)
    }
    suspend fun setGithubRepoUrl(url: String) = edit {
        it[Keys.GITHUB_REPO_URL] = url.trim().trimEnd('/')
    }
    suspend fun setLastDismissedClipboardHash(hash: String) = edit { it[Keys.LAST_DISMISSED_CLIPBOARD] = hash }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.vybeDataStore.edit(block)
    }
}
