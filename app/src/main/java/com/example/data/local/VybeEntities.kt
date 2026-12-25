package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "download_jobs")
data class DownloadJobEntity(
    @PrimaryKey val id: String,
    val sourceUrl: String,
    val title: String,
    val creator: String = "",
    val thumbnailUrl: String? = null,
    val platformCode: String = "WEB",
    val engineUsed: String = "LOCAL_DIRECT",
    val selectedFormatId: String = "best",
    val selectedFormatLabel: String = "Original",
    val fileExtension: String = "mp4",
    val mimeType: String = "video/mp4",
    val mediaKind: String = "video", // "video", "audio", "subtitle"
    val totalBytes: Long = -1L,
    val downloadedBytes: Long = 0L,
    val speedBytesPerSec: Long = 0L,
    val progress: Float = 0f,
    val status: String = "QUEUED", // QUEUED, DOWNLOADING, PAUSED, COMPLETED, FAILED, CANCELLED
    val priority: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val outputPath: String? = null,
    val outputUri: String? = null,
    val remoteJobId: String? = null,
    val errorMessage: String? = null,
    val errorSuggestion: String? = null,
)

@Entity(tableName = "conversion_jobs")
data class ConversionJobEntity(
    @PrimaryKey val id: String,
    val inputUri: String,
    val inputName: String,
    val inputFormat: String,
    val outputName: String,
    val outputFormat: String,
    val targetAudioCodec: String = "aac",
    val targetAudioBitrateKbps: Int = 192,
    val targetSampleRateHz: Int = 44100,
    val targetVideoCodec: String? = null,
    val targetResolution: String? = null,
    val targetFrameRate: Int? = null,
    val engineUsed: String = "LOCAL_MEDIA_CODEC",
    val progress: Float = 0f,
    val status: String = "QUEUED", // QUEUED, CONVERTING, COMPLETED, FAILED, CANCELLED
    val outputPath: String? = null,
    val outputSizeBytes: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val errorMessage: String? = null,
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val query: String,
    val platformCode: String,
    val isUrl: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "media_records")
data class MediaRecordEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String = "",
    val album: String = "",
    val category: String = "OTHER", // MUSIC, VIDEO, CONVERTED, SUBTITLE, OTHER
    val filePath: String? = null,
    val contentUri: String,
    val thumbnailUri: String? = null,
    val mimeType: String = "application/octet-stream",
    val fileExtension: String = "",
    val sizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val sourceUrl: String? = null,
    val sha256Hash: String? = null,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "playlist_items",
    primaryKeys = ["playlistId", "mediaId"],
)
data class PlaylistItemEntity(
    val playlistId: String,
    val mediaId: String,
    val sortOrder: Int = 0,
    val addedAt: Long = System.currentTimeMillis(),
)
