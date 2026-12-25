package com.example.core

sealed class VybeError(
    val title: String,
    val message: String,
    val suggestion: String,
    val canSwitchEngine: Boolean = false,
) {
    class UnsupportedSource(platform: String) : VybeError(
        title = "Unsupported Source",
        message = "$platform is not currently supported by the active engine.",
        suggestion = "Check the URL or enable a VYBE Cloud backend with updated yt-dlp extractors.",
        canSwitchEngine = true,
    )

    class ExpiredUrl : VybeError(
        title = "Link Expired",
        message = "This media URL is no longer valid or has expired.",
        suggestion = "Copy a fresh link from the source and inspect it again.",
    )

    class NetworkUnavailable : VybeError(
        title = "No Network Connection",
        message = "Unable to reach the source without an active internet connection.",
        suggestion = "Connect to Wi-Fi or mobile data and retry.",
    )

    class BackendOffline(reason: String? = null) : VybeError(
        title = "Cloud Engine Offline",
        message = reason ?: "No reachable VYBE FastAPI backend is configured.",
        suggestion = "Configure your server URL in Settings → Processing, or paste a direct media URL (.mp4, .mp3, .m4a, .wav) to download locally.",
        canSwitchEngine = true,
    )

    class ExtractionFailed(detail: String) : VybeError(
        title = "Extraction Failed",
        message = detail,
        suggestion = "The source may be private, region-locked, or DRM-protected. VYBE only accesses authorized public media.",
    )

    class MissingCodec(format: String) : VybeError(
        title = "Codec Requires Cloud FFmpeg",
        message = "Encoding to $format is not natively available in Android MediaMuxer on this device.",
        suggestion = "Choose M4A (AAC), MP4, or WAV for local processing, or connect your Cloud FFmpeg backend.",
        canSwitchEngine = true,
    )

    class StorageFull : VybeError(
        title = "Insufficient Storage",
        message = "Not enough free space to save the output file.",
        suggestion = "Clear cache or free device storage in Settings → Storage.",
    )

    class PermissionDenied(detail: String) : VybeError(
        title = "Permission Required",
        message = detail,
        suggestion = "Grant the requested permission or choose a file using the system picker.",
    )

    class InvalidMedia(detail: String) : VybeError(
        title = "Invalid Media File",
        message = detail,
        suggestion = "Ensure the source file is intact and not corrupted.",
    )

    class Interrupted(detail: String) : VybeError(
        title = "Transfer Interrupted",
        message = detail,
        suggestion = "Tap Retry to resume or restart the transfer.",
    )
}

enum class EngineMode(val label: String, val description: String) {
    AUTOMATIC("Automatic", "Uses local engine for direct links & native codecs; cloud engine for platform extractors & FFmpeg"),
    PREFER_LOCAL("Prefer Local", "Processes directly on device whenever possible; never sends local files to cloud"),
    PREFER_CLOUD("Prefer Cloud", "Routes supported extraction & conversion jobs through your configured FastAPI backend"),
}

enum class EngineType(val label: String) {
    LOCAL_DIRECT("Local HTTP"),
    LOCAL_MEDIA_CODEC("Local MediaCodec"),
    CLOUD_YTDLP("Cloud yt-dlp"),
    CLOUD_FFMPEG("Cloud FFmpeg"),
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
    val engineUsed: EngineType,
    val formats: List<MediaFormatOption>,
    val subtitles: List<MediaFormatOption> = emptyList(),
)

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
