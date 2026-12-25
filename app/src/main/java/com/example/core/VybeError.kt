package com.example.core

sealed class VybeError(
    val title: String,
    val message: String,
    val suggestion: String,
    val canSwitchEngine: Boolean = false,
) {
    class UnsupportedSource(platform: String) : VybeError(
        title = "Unsupported Link",
        message = "$platform isn't supported right now.",
        suggestion = "Check the link or try another source.",
    )

    class ExpiredUrl : VybeError(
        title = "Link Expired",
        message = "This link is no longer valid.",
        suggestion = "Copy a fresh link and try again.",
    )

    class NetworkUnavailable : VybeError(
        title = "No Internet",
        message = "Check your connection and try again.",
        suggestion = "Connect to Wi-Fi or mobile data.",
    )

    class BackendOffline(reason: String? = null) : VybeError(
        title = "Service Starting Up",
        message = reason ?: "We couldn't reach the service right now.",
        suggestion = "Please wait a few seconds and tap Retry.",
    )

    class ExtractionFailed(detail: String) : VybeError(
        title = "Couldn't Load Media",
        message = detail,
        suggestion = "Make sure the link is public and valid.",
    )

    class MissingCodec(format: String) : VybeError(
        title = "Format Unavailable",
        message = "$format conversion needs an active connection.",
        suggestion = "Pick M4A, MP4, or WAV for offline conversion, or retry once connected.",
    )

    class StorageFull : VybeError(
        title = "Storage Full",
        message = "Not enough free space to save this file.",
        suggestion = "Clear temporary files in Settings.",
    )

    class PermissionDenied(detail: String) : VybeError(
        title = "Permission Needed",
        message = detail,
        suggestion = "Allow access to continue.",
    )

    class InvalidMedia(detail: String) : VybeError(
        title = "Invalid File",
        message = detail,
        suggestion = "Try selecting another media file.",
    )

    class Interrupted(detail: String) : VybeError(
        title = "Download Interrupted",
        message = detail,
        suggestion = "Tap Retry to continue.",
    )
}

enum class EngineMode(val label: String, val description: String) {
    AUTOMATIC("Automatic", "Uses the best option for each download and conversion"),
    PREFER_LOCAL("Prefer Local", "Processes directly on device whenever possible"),
    PREFER_CLOUD("Prefer Cloud", "Routes supported tasks through the cloud service"),
}

enum class EngineType(val label: String) {
    LOCAL_DIRECT("Local"),
    LOCAL_MEDIA_CODEC("Local"),
    CLOUD_YTDLP("Cloud"),
    CLOUD_FFMPEG("Cloud"),
}

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED,
}

enum class ConversionStatus {
    QUEUED,
    CONVERTING,
    COMPLETED,
    FAILED,
    CANCELLED,
}

enum class MediaCategory {
    MUSIC,
    VIDEO,
    CONVERTED,
    SUBTITLE,
    OTHER,
}

data class PlaylistEntry(
    val id: String,
    val url: String,
    val title: String,
    val creator: String = "",
    val durationSec: Long = 0L,
    val thumbnailUrl: String? = null,
)

data class MediaFormatOption(
    val formatId: String,
    val label: String,
    val ext: String,
    val kind: String, // "video", "audio", "subtitle"
    val resolution: String? = null,
    val vcodec: String? = null,
    val acodec: String? = null,
    val abrKbps: Int? = null,
    val fileSizeBytes: Long? = null,
    val isEstimatedSize: Boolean = false,
    val hasAudio: Boolean = true,
    val hasVideo: Boolean = true,
    val needsMerge: Boolean = false,
    val language: String? = null,
    val directUrl: String? = null,
)

data class InspectedMedia(
    val id: String,
    val sourceUrl: String,
    val title: String,
    val creator: String,
    val platform: MediaPlatform,
    val durationSec: Long,
    val thumbnailUrl: String?,
    val description: String,
    val isPlaylist: Boolean = false,
    val playlistTitle: String? = null,
    val entries: List<PlaylistEntry> = emptyList(),
    val engineUsed: EngineType,
    val formats: List<MediaFormatOption>,
    val subtitles: List<MediaFormatOption> = emptyList(),
    val isVerticalHint: Boolean = false,
) {
    /** Returns true for YouTube Shorts, Reels, TikToks, or portrait-aspect videos. */
    fun isVerticalVideo(): Boolean {
        if (isVerticalHint) return true
        val lowUrl = sourceUrl.lowercase()
        if (lowUrl.contains("/shorts/") || lowUrl.contains("/reel/") || lowUrl.contains("/reels/")) {
            return true
        }
        if (platform == MediaPlatform.TIKTOK) return true
        val lowTitle = title.lowercase()
        if (lowTitle.contains("#shorts") || lowTitle.contains("#short ")) return true
        val firstVideo = formats.firstOrNull { it.kind == "video" && !it.resolution.isNullOrBlank() }
        val res = firstVideo?.resolution
        if (res != null && res.contains('x', ignoreCase = true)) {
            val parts = res.lowercase().split('x')
            val w = parts.getOrNull(0)?.toIntOrNull()
            val h = parts.getOrNull(1)?.toIntOrNull()
            if (w != null && h != null && w > 0 && h > 0 && w < h) return true
        }
        return false
    }
}

data class SearchResultItem(
    val id: String,
    val url: String,
    val title: String,
    val creator: String,
    val durationSec: Long,
    val thumbnailUrl: String?,
    val platform: MediaPlatform,
    val viewCount: Long? = null,
    val isPlaylist: Boolean = false,
)
