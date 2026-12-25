package com.example.data.backend

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class HealthResponse(
    val status: String,
    val version: String? = null,
    @Json(name = "ytdlp_version") val ytdlpVersion: String? = null,
    @Json(name = "ffmpeg_version") val ffmpegVersion: String? = null,
    @Json(name = "deno_version") val denoVersion: String? = null,
    val engines: List<String> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class EnginesResponse(
    @Json(name = "ytdlp_available") val ytdlpAvailable: Boolean = false,
    @Json(name = "ytdlp_version") val ytdlpVersion: String? = null,
    @Json(name = "ffmpeg_available") val ffmpegAvailable: Boolean = false,
    @Json(name = "ffmpeg_version") val ffmpegVersion: String? = null,
    @Json(name = "deno_version") val denoVersion: String? = null,
    @Json(name = "audio_formats") val audioFormats: List<String> = emptyList(),
    @Json(name = "video_formats") val videoFormats: List<String> = emptyList(),
    @Json(name = "supported_extractors") val supportedExtractors: List<String> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class InspectRequest(
    val url: String,
)

@JsonClass(generateAdapter = true)
data class SearchRequest(
    val query: String,
    val source: String = "youtube",
    val limit: Int = 20,
)

@JsonClass(generateAdapter = true)
data class PlaylistEntryDto(
    val id: String,
    val url: String,
    val title: String,
    val creator: String = "",
    @Json(name = "duration_sec") val durationSec: Long = 0L,
    @Json(name = "thumbnail_url") val thumbnailUrl: String? = null,
)

@JsonClass(generateAdapter = true)
data class FormatDto(
    @Json(name = "format_id") val formatId: String,
    val label: String,
    val ext: String,
    val kind: String,
    val resolution: String? = null,
    val vcodec: String? = null,
    val acodec: String? = null,
    @Json(name = "abr_kbps") val abrKbps: Int? = null,
    @Json(name = "filesize_bytes") val filesizeBytes: Long? = null,
    @Json(name = "is_estimated_size") val isEstimatedSize: Boolean = false,
    @Json(name = "has_audio") val hasAudio: Boolean = true,
    @Json(name = "has_video") val hasVideo: Boolean = true,
    @Json(name = "needs_merge") val needsMerge: Boolean = false,
    val language: String? = null,
    @Json(name = "direct_url") val directUrl: String? = null,
)

@JsonClass(generateAdapter = true)
data class InspectResponse(
    val id: String,
    @Json(name = "source_url") val sourceUrl: String,
    val title: String,
    val creator: String = "Unknown",
    val platform: String = "WEB",
    @Json(name = "duration_sec") val durationSec: Long = 0L,
    @Json(name = "thumbnail_url") val thumbnailUrl: String? = null,
    val description: String = "",
    @Json(name = "is_playlist") val isPlaylist: Boolean = false,
    @Json(name = "playlist_title") val playlistTitle: String? = null,
    val entries: List<PlaylistEntryDto> = emptyList(),
    val formats: List<FormatDto> = emptyList(),
    val subtitles: List<FormatDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class SearchResultDto(
    val id: String,
    val url: String,
    val title: String,
    val creator: String = "",
    @Json(name = "duration_sec") val durationSec: Long = 0L,
    @Json(name = "thumbnail_url") val thumbnailUrl: String? = null,
    val platform: String = "YT",
    @Json(name = "view_count") val viewCount: Long? = null,
    @Json(name = "is_playlist") val isPlaylist: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class SearchResponse(
    val query: String,
    val results: List<SearchResultDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class CreateDownloadRequest(
    val url: String,
    @Json(name = "format_id") val formatId: String = "best",
    val ext: String = "mp4",
    val kind: String = "video",
    @Json(name = "extract_audio") val extractAudio: Boolean = false,
    @Json(name = "audio_bitrate_kbps") val audioBitrateKbps: Int? = null,
)

@JsonClass(generateAdapter = true)
data class DownloadJobDto(
    val id: String,
    val status: String,
    val progress: Float = 0f,
    @Json(name = "downloaded_bytes") val downloadedBytes: Long = 0L,
    @Json(name = "total_bytes") val totalBytes: Long = -1L,
    @Json(name = "speed_bps") val speedBps: Long = 0L,
    val title: String = "",
    val filename: String? = null,
    @Json(name = "artifact_url") val artifactUrl: String? = null,
    @Json(name = "error_message") val errorMessage: String? = null,
)

@JsonClass(generateAdapter = true)
data class ConversionJobDto(
    val id: String,
    val status: String,
    val progress: Float = 0f,
    @Json(name = "artifact_url") val artifactUrl: String? = null,
    @Json(name = "output_size_bytes") val outputSizeBytes: Long = 0L,
    @Json(name = "error_message") val errorMessage: String? = null,
)
