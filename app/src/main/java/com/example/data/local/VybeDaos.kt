package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadJobDao {
    @Query("SELECT * FROM download_jobs ORDER BY priority DESC, createdAt DESC")
    fun observeAll(): Flow<List<DownloadJobEntity>>

    @Query("SELECT * FROM download_jobs WHERE status IN ('QUEUED', 'DOWNLOADING') ORDER BY priority DESC, createdAt ASC")
    suspend fun getActiveOrQueued(): List<DownloadJobEntity>

    @Query("SELECT * FROM download_jobs WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DownloadJobEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(job: DownloadJobEntity)

    @Update
    suspend fun update(job: DownloadJobEntity)

    @Query("UPDATE download_jobs SET status = :status, errorMessage = :errorMessage, errorSuggestion = :errorSuggestion, speedBytesPerSec = 0, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateStatus(
        id: String,
        status: String,
        errorMessage: String? = null,
        errorSuggestion: String? = null,
        updatedAt: Long = System.currentTimeMillis(),
    )

    @Query("UPDATE download_jobs SET downloadedBytes = :downloadedBytes, totalBytes = :totalBytes, progress = :progress, speedBytesPerSec = :speedBytesPerSec, status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateProgress(
        id: String,
        downloadedBytes: Long,
        totalBytes: Long,
        progress: Float,
        speedBytesPerSec: Long,
        status: String = "DOWNLOADING",
        updatedAt: Long = System.currentTimeMillis(),
    )

    @Query("DELETE FROM download_jobs WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM download_jobs WHERE status IN ('COMPLETED', 'CANCELLED', 'FAILED')")
    suspend fun clearFinished()
}

@Dao
interface ConversionJobDao {
    @Query("SELECT * FROM conversion_jobs ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ConversionJobEntity>>

    @Query("SELECT * FROM conversion_jobs WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ConversionJobEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(job: ConversionJobEntity)

    @Query("UPDATE conversion_jobs SET progress = :progress, status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateProgress(
        id: String,
        progress: Float,
        status: String,
        updatedAt: Long = System.currentTimeMillis(),
    )

    @Query("UPDATE conversion_jobs SET status = :status, progress = :progress, outputPath = :outputPath, outputSizeBytes = :outputSizeBytes, errorMessage = :errorMessage, updatedAt = :updatedAt WHERE id = :id")
    suspend fun finishJob(
        id: String,
        status: String,
        progress: Float,
        outputPath: String?,
        outputSizeBytes: Long,
        errorMessage: String?,
        updatedAt: Long = System.currentTimeMillis(),
    )

    @Query("DELETE FROM conversion_jobs WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY timestamp DESC LIMIT 30")
    fun observeRecent(): Flow<List<SearchHistoryEntity>>

    @Query("DELETE FROM search_history WHERE query = :query")
    suspend fun deleteByQuery(query: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: SearchHistoryEntity)

    @Query("DELETE FROM search_history")
    suspend fun clearAll()
}

@Dao
interface MediaRecordDao {
    @Query("SELECT * FROM media_records ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<MediaRecordEntity>>

    @Query("SELECT * FROM media_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MediaRecordEntity?

    @Query("SELECT * FROM media_records WHERE sha256Hash = :hash AND sha256Hash IS NOT NULL")
    suspend fun findByHash(hash: String): List<MediaRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: MediaRecordEntity)

    @Query("UPDATE media_records SET title = :title WHERE id = :id")
    suspend fun rename(id: String, title: String)

    @Query("DELETE FROM media_records WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<PlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(playlist: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addItem(item: PlaylistItemEntity)

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId AND mediaId = :mediaId")
    suspend fun removeItem(playlistId: String, mediaId: String)

    @Query("SELECT mediaId FROM playlist_items WHERE playlistId = :playlistId ORDER BY sortOrder ASC, addedAt DESC")
    fun observeMediaIds(playlistId: String): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM playlist_items WHERE playlistId = :playlistId")
    fun observeItemCount(playlistId: String): Flow<Int>
}
