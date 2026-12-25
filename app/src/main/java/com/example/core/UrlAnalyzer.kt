package com.example.core

import java.net.URI
import java.util.Locale

enum class MediaPlatform(
    val displayName: String,
    val badgeCode: String,
    val supportsLocalDirect: Boolean = false,
    val supportsSubtitles: Boolean = false,
    val supportsPlaylists: Boolean = false,
) {
    DIRECT_VIDEO("Direct Video", "DIR", supportsLocalDirect = true),
    DIRECT_AUDIO("Direct Audio", "AUD", supportsLocalDirect = true),
    DIRECT_SUBTITLE("Subtitle File", "SUB", supportsLocalDirect = true, supportsSubtitles = true),
    YOUTUBE("YouTube", "YT", supportsSubtitles = true, supportsPlaylists = true),
    YOUTUBE_MUSIC("YouTube Music", "YTM", supportsSubtitles = true, supportsPlaylists = true),
    TIKTOK("TikTok", "TT", supportsSubtitles = true),
    INSTAGRAM("Instagram", "IG"),
    FACEBOOK("Facebook", "FB", supportsSubtitles = true),
    X_TWITTER("X", "X"),
    VIMEO("Vimeo", "VM", supportsSubtitles = true),
    SOUNDCLOUD("SoundCloud", "SC", supportsPlaylists = true),
    TWITCH("Twitch", "TW"),
    REDDIT("Reddit", "RD"),
    BANDCAMP("Bandcamp", "BC", supportsPlaylists = true),
    GENERIC_URL("Web Media", "WEB"),
    SEARCH_QUERY("Search", "Q"),
    UNSUPPORTED("Unsupported", "N/A"),
}

sealed interface InputClassification {
    data class SearchQuery(val query: String) : InputClassification
    data class ValidUrl(
        val normalizedUrl: String,
        val host: String,
        val platform: MediaPlatform,
        val isPlaylist: Boolean,
        val isDirectMedia: Boolean,
        val fileExtension: String?,
    ) : InputClassification
    data class InvalidOrBlockedUrl(
        val rawInput: String,
        val reason: String,
    ) : InputClassification
}

object UrlAnalyzer {

    private val videoExtensions = setOf("mp4", "mkv", "webm", "mov", "avi", "m4v", "3gp", "ts")
    private val audioExtensions = setOf("mp3", "m4a", "aac", "wav", "flac", "opus", "ogg")
    private val subtitleExtensions = setOf("srt", "vtt", "ass", "ssa")

    private val urlRegex = Regex(
        """^(https?://)([a-zA-Z0-9.-]+)(:\d+)?(/.*)?$""",
        RegexOption.IGNORE_CASE,
    )

    private val domainHintRegex = Regex(
        """^([a-zA-Z0-9-]+\.)+(com|org|net|io|tv|be|co|gg|fm|me|app|dev|uk|de|fr|jp|ly|xyz|info)(/.*)?$""",
        RegexOption.IGNORE_CASE,
    )

    fun extractFirstUrl(text: String): String? {
        val regex = Regex("""https?://[^\s<>"{}|\\^`\[\]]+""", RegexOption.IGNORE_CASE)
        return regex.find(text)?.value?.trimEnd('.', ',', ';', ')', ']')
    }

    fun classify(rawInput: String): InputClassification {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return InputClassification.SearchQuery("")
        }

        val candidate = when {
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            !trimmed.contains(' ') && domainHintRegex.matches(trimmed) -> "https://$trimmed"
            else -> return InputClassification.SearchQuery(trimmed)
        }

        if (!urlRegex.matches(candidate)) {
            return InputClassification.InvalidOrBlockedUrl(
                rawInput = trimmed,
                reason = "Malformed URL. Check the link and try again.",
            )
        }

        val uri = try {
            URI(candidate)
        } catch (_: Exception) {
            return InputClassification.InvalidOrBlockedUrl(
                rawInput = trimmed,
                reason = "Unable to parse URL structure.",
            )
        }

        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        if (scheme != "http" && scheme != "https") {
            return InputClassification.InvalidOrBlockedUrl(
                rawInput = trimmed,
                reason = "Only HTTP and HTTPS links are supported.",
            )
        }

        val host = uri.host?.lowercase(Locale.ROOT)?.removePrefix("www.")?.removePrefix("m.")
            ?: return InputClassification.InvalidOrBlockedUrl(
                rawInput = trimmed,
                reason = "URL is missing a valid hostname.",
            )

        // Client-side SSRF guard: reject private/loopback/metadata IP ranges for remote inspection
        if (isBlockedPrivateHost(host)) {
            return InputClassification.InvalidOrBlockedUrl(
                rawInput = trimmed,
                reason = "Private, loopback, or internal network URLs are blocked for security.",
            )
        }

        val path = uri.path.orEmpty().lowercase(Locale.ROOT)
        val query = uri.query.orEmpty().lowercase(Locale.ROOT)
        val extension = extractExtension(path)

        val isPlaylist = query.contains("list=") ||
            path.contains("/playlist") ||
            path.contains("/sets/") ||
            path.contains("/album/")

        val platform = when {
            extension in videoExtensions -> MediaPlatform.DIRECT_VIDEO
            extension in audioExtensions -> MediaPlatform.DIRECT_AUDIO
            extension in subtitleExtensions -> MediaPlatform.DIRECT_SUBTITLE
            host == "music.youtube.com" -> MediaPlatform.YOUTUBE_MUSIC
            host == "youtube.com" || host == "youtu.be" || host.endsWith(".youtube.com") -> MediaPlatform.YOUTUBE
            host == "tiktok.com" || host.endsWith(".tiktok.com") -> MediaPlatform.TIKTOK
            host == "instagram.com" || host.endsWith(".instagram.com") -> MediaPlatform.INSTAGRAM
            host == "facebook.com" || host == "fb.watch" || host.endsWith(".facebook.com") -> MediaPlatform.FACEBOOK
            host == "x.com" || host == "twitter.com" || host == "t.co" || host.endsWith(".twitter.com") -> MediaPlatform.X_TWITTER
            host == "vimeo.com" || host == "player.vimeo.com" -> MediaPlatform.VIMEO
            host == "soundcloud.com" || host.endsWith(".soundcloud.com") || host == "on.soundcloud.com" -> MediaPlatform.SOUNDCLOUD
            host == "twitch.tv" || host.endsWith(".twitch.tv") -> MediaPlatform.TWITCH
            host == "reddit.com" || host == "v.redd.it" || host.endsWith(".reddit.com") -> MediaPlatform.REDDIT
            host == "bandcamp.com" || host.endsWith(".bandcamp.com") -> MediaPlatform.BANDCAMP
            else -> MediaPlatform.GENERIC_URL
        }

        val isDirect = platform.supportsLocalDirect
        val normalized = if (scheme == "http" && !isDirect) candidate.replaceFirst("http://", "https://") else candidate

        return InputClassification.ValidUrl(
            normalizedUrl = normalized,
            host = host,
            platform = platform,
            isPlaylist = isPlaylist,
            isDirectMedia = isDirect,
            fileExtension = extension,
        )
    }

    fun extractExtension(path: String): String? {
        val lastSegment = path.substringAfterLast('/', "")
        val dot = lastSegment.lastIndexOf('.')
        if (dot <= 0 || dot == lastSegment.length - 1) return null
        val ext = lastSegment.substring(dot + 1).lowercase(Locale.ROOT)
        return if (ext.length in 2..5 && ext.all { it.isLetterOrDigit() }) ext else null
    }

    fun suggestFilenameFromUrl(url: String, fallbackExt: String = "mp4"): String {
        val uri = try { URI(url) } catch (_: Exception) { return "vybe_media_${System.currentTimeMillis()}.$fallbackExt" }
        val raw = uri.path.orEmpty().substringAfterLast('/').ifBlank { "vybe_media_${System.currentTimeMillis()}" }
        return sanitizeFilename(
            if (raw.contains('.')) raw else "$raw.$fallbackExt"
        )
    }

    fun sanitizeFilename(name: String): String {
        val stripped = name
            .replace(Regex("""[\\/:*?"<>|\u0000-\u001F]"""), "_")
            .replace("..", "_")
            .trim()
            .trim('.')
        return stripped.take(120).ifBlank { "vybe_media_${System.currentTimeMillis()}" }
    }

    fun isBlockedPrivateHost(host: String): Boolean {
        val clean = host.trim().lowercase(Locale.ROOT).removeSurrounding("[", "]")
        if (clean == "localhost" ||
            clean.endsWith(".local") ||
            clean.endsWith(".internal") ||
            clean == "::1" ||
            clean == "0.0.0.0" ||
            clean.startsWith("fe80:") ||
            clean.startsWith("fc") ||
            clean.startsWith("fd")
        ) {
            return true
        }
        val ipv4 = Regex("""^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$""").matchEntire(clean) ?: return false
        val octets = ipv4.groupValues.drop(1).mapNotNull { it.toIntOrNull() }
        if (octets.size != 4 || octets.any { it !in 0..255 }) return true
        val (a, b) = octets[0] to octets[1]
        return when {
            a == 0 -> true
            a == 10 -> true
            a == 127 -> true
            a == 169 && b == 254 -> true // Link-local & cloud metadata
            a == 172 && b in 16..31 -> true
            a == 192 && b == 168 -> true
            a == 100 && b in 64..127 -> true // CGNAT
            else -> false
        }
    }

    fun extractYouTubeIds(rawUrl: String): Pair<String?, String?> {
        val uri = try { URI(rawUrl.trim()) } catch (_: Exception) { return null to null }
        val host = uri.host?.lowercase(Locale.ROOT)?.removePrefix("www.")?.removePrefix("m.") ?: return null to null
        if (host != "youtube.com" && host != "youtu.be" && host != "music.youtube.com" && !host.endsWith(".youtube.com")) {
            return null to null
        }
        val queryMap = uri.rawQuery.orEmpty()
            .split('&')
            .mapNotNull { part ->
                val idx = part.indexOf('=')
                if (idx <= 0) null
                else part.substring(0, idx).lowercase(Locale.ROOT) to part.substring(idx + 1)
            }
            .toMap()
        val playlistId = queryMap["list"]?.takeIf { it.isNotBlank() }
        val path = uri.path.orEmpty()
        val videoId = when {
            host == "youtu.be" -> path.trim('/').substringBefore('/').takeIf { it.isNotBlank() }
            path.startsWith("/shorts/") || path.startsWith("/live/") || path.startsWith("/embed/") ->
                path.split('/').filter { it.isNotBlank() }.getOrNull(1)
            path.startsWith("/watch") -> queryMap["v"]?.takeIf { it.isNotBlank() }
            else -> null
        }
        return videoId to playlistId
    }

    fun isValidBackendUrl(url: String): Boolean {
        val trimmed = url.trim().trimEnd('/')
        if (trimmed.isEmpty()) return false
        val uri = try { URI(trimmed) } catch (_: Exception) { return false }
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        if (scheme == "https") return true
        // Allow http ONLY for local developer loopback testing
        return scheme == "http" && (host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2")
    }

    fun isValidGitHubRepoUrl(url: String): Boolean {
        val trimmed = url.trim().trimEnd('/')
        if (trimmed.isEmpty()) return false
        val uri = try { URI(trimmed) } catch (_: Exception) { return false }
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
        val host = uri.host?.lowercase(Locale.ROOT)?.removePrefix("www.") ?: return false
        val segments = uri.path.orEmpty().split('/').filter { it.isNotBlank() }
        return scheme == "https" && host == "github.com" && segments.size >= 2
    }
}
