package com.example.clipboard

import android.content.ClipboardManager
import android.content.Context
import com.example.core.InputClassification
import com.example.core.MediaPlatform
import com.example.core.UrlAnalyzer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest

data class ClipboardSuggestion(
    val url: String,
    val platform: MediaPlatform,
    val isPlaylist: Boolean,
    val isDirectMedia: Boolean,
    val hash: String,
)

/**
 * Foreground-only clipboard detector.
 * Respects Android clipboard privacy restrictions by checking clipboard content ONLY when
 * the app window gains focus or the user explicitly taps Paste — never silently in background.
 */
class ClipboardMonitor(private val context: Context) {

    private val _suggestion = MutableStateFlow<ClipboardSuggestion?>(null)
    val suggestion: StateFlow<ClipboardSuggestion?> = _suggestion.asStateFlow()

    private var sessionDismissedHashes = mutableSetOf<String>()

    fun checkClipboardOnForeground(
        enabled: Boolean,
        ignoreDuplicates: Boolean,
        lastPersistedDismissedHash: String,
    ) {
        if (!enabled) {
            _suggestion.value = null
            return
        }
        val text = readPrimaryClipText() ?: return
        val extracted = UrlAnalyzer.extractFirstUrl(text) ?: return
        val classified = UrlAnalyzer.classify(extracted) as? InputClassification.ValidUrl ?: return

        val hash = sha256Short(classified.normalizedUrl)
        if (ignoreDuplicates && (hash in sessionDismissedHashes || hash == lastPersistedDismissedHash)) {
            return
        }
        _suggestion.value = ClipboardSuggestion(
            url = classified.normalizedUrl,
            platform = classified.platform,
            isPlaylist = classified.isPlaylist,
            isDirectMedia = classified.isDirectMedia,
            hash = hash,
        )
    }

    fun readPrimaryClipText(): String? {
        return runCatching {
            val mgr = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
            if (!mgr.hasPrimaryClip()) return null
            val item = mgr.primaryClip?.getItemAt(0) ?: return null
            item.coerceToText(context)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    fun dismissCurrent(): String? {
        val current = _suggestion.value ?: return null
        sessionDismissedHashes.add(current.hash)
        _suggestion.value = null
        return current.hash
    }

    fun clearSuggestion() {
        _suggestion.value = null
    }

    private fun sha256Short(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }
}
