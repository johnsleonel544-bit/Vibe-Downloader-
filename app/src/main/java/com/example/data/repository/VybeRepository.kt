package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.core.DownloadStatus
import com.example.core.EngineMode
import com.example.core.EngineType
import com.example.core.FormatUtils
import com.example.core.InputClassification
import com.example.core.InspectedMedia
import com.example.core.MediaCategory
import com.example.core.MediaFormatOption
import com.example.core.MediaPlatform
import com.example.core.PlaylistEntry
import com.example.core.SearchResultItem
import com.example.core.UrlAnalyzer
import com.example.core.VybeError
import com.example.data.backend.BackendClient
import com.example.data.backend.BackendDiagnostics
import com.example.data.backend.CreateDownloadRequest
import com.example.data.backend.InspectRequest
import com.example.data.backend.SearchRequest
import com.example.data.engine.EngineRouter
import com.example.data.engine.LocalMediaEngine
import com.example.data.engine.RoutingDecision
import com.example.data.local.ConversionJobEntity
import com.example.data.local.DownloadJobEntity
import com.example.data.local.MediaRecordEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistItemEntity
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.VybeDatabase
import com.example.data.local.VybePreferences
import com.example.data.local.VybeSettings
import com.example.data.worker.DownloadWorker
import com.example.data.worker.VybeTransferService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

sealed interface InspectResult {
    data class Success(val media: InspectedMedia, val engineNote: String) : InspectResult
    data class Failure(val error: VybeError) : InspectResult
}

sealed interface SearchOutcome {
    data class Success(val items: List<SearchResultItem>, val sourceNote: String) : SearchOutcome
    data class Failure(val error: VybeError) : SearchOutcome
}

class VybeRepository(
    private val context: Context,
    private val database: VybeDatabase,
    val preferences: VybePreferences,
    val localEngine: LocalMediaEngine,
    val backendClient: BackendClient,
    val engineRouter: EngineRouter,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeDownloadJobs = ConcurrentHashMap<String, Job>()
    private val activeConversionJobs = ConcurrentHashMap<String, Job>()
    private var concurrencySemaphore = Semaphore(2)

    val downloadsFlow: Flow<List<DownloadJobEntity>> = database.downloadJobDao().observeAll()
    val conversionsFlow: Flow<List<ConversionJobEntity>> = database.conversionJobDao().observeAll()
    val searchHistoryFlow: Flow<List<SearchHistoryEntity>> = database.searchHistoryDao().observeRecent()
    val libraryFlow: Flow<List<MediaRecordEntity>> = database.mediaRecordDao().observeAll()
    val playlistsFlow: Flow<List<PlaylistEntity>> = database.playlistDao().observeAll()
    val settingsFlow: Flow<VybeSettings> = preferences.settingsFlow
    val backendDiagnosticsFlow: StateFlow<BackendDiagnostics> = backendClient.diagnostics

    init {
        scope.launch {
            var checkedOnce = false
            preferences.settingsFlow.collect { settings ->
                backendClient.configure(settings.backendBaseUrl, settings.backendApiToken)
                concurrencySemaphore = Semaphore(settings.maxConcurrentDownloads.coerceIn(1, 5))
                if (!checkedOnce && backendClient.isConfiguredAndValid()) {
                    checkedOnce = true
                    backendClient.checkHealth()
                }
            }
        }
        // Recover interrupted downloads on startup by pausing them cleanly so user can resume
        scope.launch {
            val stuck = database.downloadJobDao().getActiveOrQueued()
            stuck.forEach { job ->
                if (job.status == DownloadStatus.DOWNLOADING.name) {
                    database.downloadJobDao().updateStatus(
                        id = job.id,
                        status = DownloadStatus.PAUSED.name,
                        errorMessage = "Paused after app restart. Tap Resume to continue.",
                    )
                }
            }
        }
    }

    suspend fun refreshBackendDiagnostics(): BackendDiagnostics {
        val settings = preferences.settingsFlow.first()
        backendClient.configure(settings.backendBaseUrl, settings.backendApiToken)
        return backendClient.checkHealth()
    }

    suspend fun recordSearch(query: String, platform: MediaPlatform, isUrl: Boolean) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        database.searchHistoryDao().deleteByQuery(trimmed)
        database.searchHistoryDao().insert(
            SearchHistoryEntity(
                query = trimmed,
                platformCode = platform.badgeCode,
                isUrl = isUrl,
            ),
        )
    }

    suspend fun deleteSearchHistoryItem(query: String) {
        database.searchHistoryDao().deleteByQuery(query)
    }

    suspend fun clearSearchHistory() {
        database.searchHistoryDao().clearAll()
    }

    suspend fun inspectMedia(rawUrl: String): InspectResult {
        val classification = UrlAnalyzer.classify(rawUrl)
        if (classification is InputClassification.InvalidOrBlockedUrl) {
            return InspectResult.Failure(VybeError.ExtractionFailed(classification.reason))
        }
        if (classification !is InputClassification.ValidUrl) {
            return InspectResult.Failure(VybeError.UnsupportedSource("Text query"))
        }

        if (!isNetworkAvailable()) {
            return InspectResult.Failure(VybeError.NetworkUnavailable())
        }

        recordSearch(classification.normalizedUrl, classification.platform, isUrl = true)

        val settings = preferences.settingsFlow.first()
        if (backendClient.isConfiguredAndValid() && !backendClient.isOnline()) {
            backendClient.checkHealth()
        }

        return when (val decision = engineRouter.routeInspection(classification, settings.engineMode)) {
            is RoutingDecision.Blocked -> InspectResult.Failure(decision.error)
            is RoutingDecision.Selected -> {
                if (decision.engine == EngineType.LOCAL_DIRECT) {
                    try {
                        val inspected = localEngine.inspectDirectUrl(classification)
                        InspectResult.Success(inspected, decision.explanation)
                    } catch (e: Exception) {
                        InspectResult.Failure(
                            VybeError.Interrupted(e.message ?: "Failed to probe direct media URL."),
                        )
                    }
                } else {
                    try {
                        val service = backendClient.getService()
                            ?: return InspectResult.Failure(VybeError.BackendOffline())
                        val resp = service.inspectMedia(InspectRequest(classification.normalizedUrl))
                        val inspected = InspectedMedia(
                            id = resp.id,
                            sourceUrl = resp.sourceUrl,
                            title = resp.title,
                            creator = resp.creator,
                            platform = classification.platform,
                            durationSec = resp.durationSec,
                            thumbnailUrl = resp.thumbnailUrl,
                            description = resp.description,
                            isPlaylist = resp.isPlaylist || resp.entries.isNotEmpty(),
                            playlistTitle = resp.playlistTitle,
                            entries = resp.entries.map { entry ->
                                PlaylistEntry(
                                    id = entry.id,
                                    url = entry.url,
                                    title = entry.title,
                                    creator = entry.creator,
                                    durationSec = entry.durationSec,
                                    thumbnailUrl = entry.thumbnailUrl,
                                )
                            },
                            engineUsed = EngineType.CLOUD_YTDLP,
                            formats = resp.formats.map { dto ->
                                val rawSize = dto.filesizeBytes?.takeIf { it > 0L }
                                val parsedHeight = dto.resolution?.substringAfter('x', dto.resolution)?.trimEnd('p')?.toIntOrNull()
                                    ?: Regex("""(\d{3,4})p""").find(dto.label)?.groupValues?.getOrNull(1)?.toIntOrNull()
                                val fallbackEst = if (rawSize == null && resp.durationSec > 0L) {
                                    if (dto.kind == "audio") {
                                        FormatUtils.estimateSizeBytes(resp.durationSec, dto.abrKbps ?: 192)
                                    } else {
                                        FormatUtils.estimateVideoSizeBytes(resp.durationSec, parsedHeight)
                                    }
                                } else null
                                MediaFormatOption(
                                    formatId = dto.formatId,
                                    label = dto.label,
                                    ext = dto.ext,
                                    kind = dto.kind,
                                    resolution = dto.resolution,
                                    vcodec = dto.vcodec,
                                    acodec = dto.acodec,
                                    abrKbps = dto.abrKbps,
                                    fileSizeBytes = rawSize ?: fallbackEst,
                                    isEstimatedSize = if (rawSize != null) dto.isEstimatedSize else fallbackEst != null,
                                    hasAudio = dto.hasAudio,
                                    hasVideo = dto.hasVideo,
                                    needsMerge = dto.needsMerge,
                                    language = dto.language,
                                    directUrl = dto.directUrl,
                                )
                            },
                            subtitles = resp.subtitles.map {
                                MediaFormatOption(
                                    formatId = it.formatId,
                                    label = it.label,
                                    ext = it.ext,
                                    kind = "subtitle",
                                    language = it.language,
                                    fileSizeBytes = it.filesizeBytes,
                                    directUrl = it.directUrl,
                                )
                            },
                        )
                        InspectResult.Success(inspected, decision.explanation)
                    } catch (e: Exception) {
                        InspectResult.Failure(mapInspectError(e))
                    }
                }
            }
        }
    }

    private fun mapInspectError(e: Exception): VybeError {
        if (e is retrofit2.HttpException) {
            val code = e.code()
            val rawBody = runCatching { e.response()?.errorBody()?.string() }.getOrNull().orEmpty()
            val detail = Regex(""""detail"\s*:\s*"([^"]+)"""").find(rawBody)?.groupValues?.getOrNull(1)
                ?.replace("\\n", " ")
                ?: e.message()

            return when (code) {
                401, 403 -> VybeError.PermissionDenied("Access denied — check the API token in Settings.")
                429 -> VybeError.BackendOffline("Too many requests. Please wait a minute and retry.")
                502, 503, 504 -> VybeError.BackendOffline("Service is waking up. Please wait a few seconds and retry.")
                else -> {
                    val low = detail.lowercase(Locale.ROOT)
                    when {
                        low.contains("not a bot") || low.contains("sign in to confirm") ->
                            VybeError.BackendOffline(
                                "YouTube temporarily blocked this cloud server. Retry shortly or add server cookies/proxy.",
                            )
                        low.contains("private") || low.contains("removed") || low.contains("unavailable") ->
                            VybeError.ExtractionFailed("This video appears to be private, removed, or unavailable.")
                        else -> VybeError.ExtractionFailed(detail.take(180).ifBlank { "Unable to load this link." })
                    }
                }
            }
        }
        return VybeError.BackendOffline("Couldn't reach the service. Wait a moment and retry.")
    }

    suspend fun searchSource(query: String, source: String, recordInHistory: Boolean = true): SearchOutcome {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return SearchOutcome.Success(emptyList(), "")
        if (recordInHistory) {
            recordSearch(trimmed, MediaPlatform.SEARCH_QUERY, isUrl = false)
        }

        if (!isNetworkAvailable()) {
            return SearchOutcome.Failure(VybeError.NetworkUnavailable())
        }
        val settings = preferences.settingsFlow.first()
        backendClient.configure(settings.backendBaseUrl, settings.backendApiToken)
        if (!backendClient.isConfiguredAndValid()) {
            return SearchOutcome.Failure(
                VybeError.BackendOffline(
                    "Search is temporarily unavailable. You can still paste a direct video or audio link.",
                ),
            )
        }
        if (!backendClient.isOnline()) {
            backendClient.checkHealth()
        }
        val service = backendClient.getService() ?: return SearchOutcome.Failure(VybeError.BackendOffline())
        return try {
            val resp = service.searchMedia(SearchRequest(query = trimmed, source = source, limit = 20))
            val items = resp.results.map { dto ->
                SearchResultItem(
                    id = dto.id,
                    url = dto.url,
                    title = dto.title,
                    creator = dto.creator,
                    durationSec = dto.durationSec,
                    thumbnailUrl = dto.thumbnailUrl,
                    platform = (UrlAnalyzer.classify(dto.url) as? InputClassification.ValidUrl)?.platform
                        ?: MediaPlatform.YOUTUBE,
                    viewCount = dto.viewCount,
                    isPlaylist = dto.isPlaylist,
                )
            }
            SearchOutcome.Success(items, "")
        } catch (e: Exception) {
            SearchOutcome.Failure(VybeError.BackendOffline("Service is waking up. Please try again in a moment."))
        }
    }

    private fun canonicalMediaKey(url: String): String {
        val (ytVideoId, _) = UrlAnalyzer.extractYouTubeIds(url)
        return if (!ytVideoId.isNullOrBlank()) "yt:$ytVideoId" else url.trim().trimEnd('/')
    }

    suspend fun findDuplicateJob(sourceUrl: String, mediaKind: String): DownloadJobEntity? {
        val key = canonicalMediaKey(sourceUrl)
        return downloadsFlow.first().firstOrNull { existing ->
            existing.status in setOf(
                DownloadStatus.QUEUED.name,
                DownloadStatus.DOWNLOADING.name,
                DownloadStatus.COMPLETED.name,
            ) && existing.mediaKind == mediaKind && canonicalMediaKey(existing.sourceUrl) == key
        }
    }

    suspend fun enqueueDownload(
        media: InspectedMedia,
        format: MediaFormatOption,
    ): String? {
        val targetUrl = format.directUrl ?: media.sourceUrl
        if (findDuplicateJob(targetUrl, format.kind) != null) {
            return null
        }
        val id = UUID.randomUUID().toString()
        val ext = format.ext.lowercase(Locale.ROOT).ifBlank { if (format.kind == "audio") "mp3" else "mp4" }
        val mime = guessMime(ext, format.kind)
        val job = DownloadJobEntity(
            id = id,
            sourceUrl = targetUrl,
            title = media.title,
            creator = media.creator,
            thumbnailUrl = media.thumbnailUrl,
            platformCode = media.platform.badgeCode,
            engineUsed = media.engineUsed.name,
            selectedFormatId = format.formatId,
            selectedFormatLabel = format.label,
            fileExtension = ext,
            mimeType = mime,
            mediaKind = format.kind,
            totalBytes = format.fileSizeBytes ?: -1L,
            status = DownloadStatus.QUEUED.name,
        )
        database.downloadJobDao().upsert(job)
        launchDownload(id)
        return id
    }

    suspend fun enqueuePlaylistEntries(
        entries: List<PlaylistEntry>,
        platform: MediaPlatform,
        audioOnly: Boolean = false,
    ): Pair<Int, Int> {
        var added = 0
        var skipped = 0
        val ext = if (audioOnly) "mp3" else "mp4"
        val kind = if (audioOnly) "audio" else "video"
        val fmtId = if (audioOnly) "bestaudio_mp3_192" else "best"
        val fmtLabel = if (audioOnly) "MP3 · 192 kbps" else "MP4 · Best"
        val mime = guessMime(ext, kind)

        for (entry in entries) {
            if (findDuplicateJob(entry.url, kind) != null) {
                skipped++
                continue
            }
            val id = UUID.randomUUID().toString()
            val estBytes = if (entry.durationSec > 0L) {
                if (audioOnly) FormatUtils.estimateSizeBytes(entry.durationSec, 192)
                else FormatUtils.estimateVideoSizeBytes(entry.durationSec, 720)
            } else null
            database.downloadJobDao().upsert(
                DownloadJobEntity(
                    id = id,
                    sourceUrl = entry.url,
                    title = entry.title,
                    creator = entry.creator,
                    thumbnailUrl = entry.thumbnailUrl,
                    platformCode = platform.badgeCode,
                    engineUsed = EngineType.CLOUD_YTDLP.name,
                    selectedFormatId = fmtId,
                    selectedFormatLabel = fmtLabel,
                    fileExtension = ext,
                    mimeType = mime,
                    mediaKind = kind,
                    totalBytes = estBytes ?: -1L,
                    status = DownloadStatus.QUEUED.name,
                ),
            )
            launchDownload(id)
            added++
        }
        return added to skipped
    }

    suspend fun clearFinishedDownloads() {
        database.downloadJobDao().clearFinished()
    }

    fun launchDownload(jobId: String) {
        if (activeDownloadJobs.containsKey(jobId)) return
        val job = scope.launch {
            try {
                executeDownloadJob(jobId)
            } finally {
                activeDownloadJobs.remove(jobId)
                if (activeDownloadJobs.isEmpty() && activeConversionJobs.isEmpty()) {
                    VybeTransferService.stop(context)
                }
            }
        }
        activeDownloadJobs[jobId] = job

        // Also schedule WorkManager constraint-aware fallback for persistence if process dies
        runCatching {
            val req = OneTimeWorkRequestBuilder<DownloadWorker>()
                .setInputData(workDataOf(DownloadWorker.KEY_JOB_ID to jobId))
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build(),
                )
                .build()
            // Keep lightweight in-process transfer primary; WorkManager is available for explicit deferrals
            WorkManager.getInstance(context).pruneWork()
            req.id
        }
    }

    suspend fun executeDownloadJob(jobId: String) {
        val entity = database.downloadJobDao().getById(jobId) ?: return
        val settings = preferences.settingsFlow.first()

        if (settings.wifiOnlyDownloads && !isOnWifi()) {
            database.downloadJobDao().updateStatus(
                id = jobId,
                status = DownloadStatus.PAUSED.name,
                errorMessage = "Waiting for Wi-Fi (Wi-Fi-only mode is enabled).",
            )
            return
        }

        concurrencySemaphore.withPermit {
            val current = database.downloadJobDao().getById(jobId) ?: return@withPermit
            if (current.status == DownloadStatus.CANCELLED.name || current.status == DownloadStatus.PAUSED.name) {
                return@withPermit
            }

            database.downloadJobDao().updateStatus(jobId, DownloadStatus.DOWNLOADING.name)
            if (settings.downloadNotifications) {
                VybeTransferService.updateNotification(context, current.title, "Starting transfer…", 0)
            }

            val targetDir = when (current.mediaKind) {
                "subtitle" -> localEngine.getSubtitlesDir()
                else -> localEngine.getDownloadsDir()
            }
            val filename = UrlAnalyzer.sanitizeFilename("${current.title}.${current.fileExtension}")

            try {
                if (current.engineUsed == EngineType.CLOUD_YTDLP.name) {
                    executeCloudDownload(current, targetDir, filename, settings)
                } else {
                    val result = localEngine.downloadDirect(
                        url = current.sourceUrl,
                        targetDir = targetDir,
                        filename = filename,
                        onProgress = { downloaded, total, speed, pct ->
                            database.downloadJobDao().updateProgress(
                                id = jobId,
                                downloadedBytes = downloaded,
                                totalBytes = total,
                                progress = pct,
                                speedBytesPerSec = speed,
                            )
                            if (settings.downloadNotifications) {
                                VybeTransferService.updateNotification(
                                    context,
                                    current.title,
                                    "${(pct * 100).toInt()}% • Local HTTP",
                                    (pct * 100).toInt(),
                                )
                            }
                        },
                    )
                    finishSuccessfulDownload(current, result.file, result.mimeType, result.sha256)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                database.downloadJobDao().updateStatus(
                    id = jobId,
                    status = DownloadStatus.FAILED.name,
                    errorMessage = e.message ?: "Download failed.",
                    errorSuggestion = "Check your connection or tap Retry.",
                )
            }
        }
    }

    private suspend fun executeCloudDownload(
        current: DownloadJobEntity,
        targetDir: File,
        filename: String,
        settings: VybeSettings,
    ) {
        val service = backendClient.getService() ?: throw IllegalStateException("Cloud backend is offline.")
        val parsedBitrate = Regex("""(\d{2,3})""").find(
            current.selectedFormatId.takeIf { it.contains("mp3") } ?: current.selectedFormatLabel.takeIf { current.mediaKind == "audio" }.orEmpty()
        )?.groupValues?.getOrNull(1)?.toIntOrNull()?.takeIf { it in 64..320 }
        val remoteJob = if (current.remoteJobId.isNullOrBlank()) {
            service.createDownload(
                CreateDownloadRequest(
                    url = current.sourceUrl,
                    formatId = current.selectedFormatId,
                    ext = current.fileExtension,
                    kind = current.mediaKind,
                    extractAudio = current.mediaKind == "audio",
                    audioBitrateKbps = if (current.mediaKind == "audio") parsedBitrate else null,
                ),
            ).also { created ->
                database.downloadJobDao().upsert(current.copy(remoteJobId = created.id))
            }
        } else {
            service.getDownload(current.remoteJobId)
        }

        var jobState = remoteJob
        while (jobState.status !in setOf("completed", "failed", "cancelled")) {
            database.downloadJobDao().updateProgress(
                id = current.id,
                downloadedBytes = jobState.downloadedBytes,
                totalBytes = jobState.totalBytes,
                progress = (jobState.progress * 0.85f).coerceIn(0f, 0.85f),
                speedBytesPerSec = jobState.speedBps,
            )
            if (settings.downloadNotifications) {
                VybeTransferService.updateNotification(
                    context,
                    current.title,
                    "Cloud yt-dlp ${(jobState.progress * 100).toInt()}%",
                    (jobState.progress * 85).toInt(),
                )
            }
            delay(1000L)
            jobState = service.getDownload(remoteJob.id)
        }

        if (jobState.status != "completed" || jobState.artifactUrl.isNullOrBlank()) {
            throw IllegalStateException(jobState.errorMessage ?: "Cloud download ended with status: ${jobState.status}")
        }

        val artifactUrl = backendClient.resolveArtifactUrl(jobState.artifactUrl)
        val result = localEngine.downloadDirect(
            url = artifactUrl,
            targetDir = targetDir,
            filename = jobState.filename ?: filename,
            authToken = settings.backendApiToken.takeIf { it.isNotBlank() },
            onProgress = { downloaded, total, speed, pct ->
                database.downloadJobDao().updateProgress(
                    id = current.id,
                    downloadedBytes = downloaded,
                    totalBytes = total,
                    progress = 0.85f + (pct * 0.15f),
                    speedBytesPerSec = speed,
                )
            },
        )
        finishSuccessfulDownload(current, result.file, result.mimeType, result.sha256)
    }

    private suspend fun finishSuccessfulDownload(
        current: DownloadJobEntity,
        file: File,
        mimeType: String,
        sha256: String,
    ) {
        if (!file.exists() || file.length() <= 0L) {
            throw IllegalStateException("Saved file is missing or empty. Please retry the download.")
        }
        val contentUri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file).toString()
        }.getOrDefault(Uri.fromFile(file).toString())

        val updated = current.copy(
            status = DownloadStatus.COMPLETED.name,
            progress = 1f,
            downloadedBytes = file.length(),
            totalBytes = file.length(),
            speedBytesPerSec = 0L,
            outputPath = file.absolutePath,
            outputUri = contentUri,
            errorMessage = null,
            errorSuggestion = null,
            updatedAt = System.currentTimeMillis(),
        )
        database.downloadJobDao().upsert(updated)

        val (durationMs, probedMime) = localEngine.inspectLocalFileMetadata(Uri.fromFile(file))
        val category = when (current.mediaKind) {
            "audio" -> MediaCategory.MUSIC
            "subtitle" -> MediaCategory.SUBTITLE
            "video" -> MediaCategory.VIDEO
            else -> MediaCategory.OTHER
        }

        database.mediaRecordDao().upsert(
            MediaRecordEntity(
                id = UUID.randomUUID().toString(),
                title = current.title,
                artist = current.creator,
                category = category.name,
                filePath = file.absolutePath,
                contentUri = Uri.fromFile(file).toString(),
                thumbnailUri = current.thumbnailUrl,
                mimeType = probedMime.ifBlank { mimeType },
                fileExtension = current.fileExtension,
                sizeBytes = file.length(),
                durationMs = durationMs,
                sourceUrl = current.sourceUrl,
                sha256Hash = sha256.takeIf { it.isNotBlank() },
            ),
        )
    }

    suspend fun pauseDownload(jobId: String) {
        activeDownloadJobs.remove(jobId)?.cancel()
        database.downloadJobDao().updateStatus(jobId, DownloadStatus.PAUSED.name)
    }

    suspend fun resumeDownload(jobId: String) {
        database.downloadJobDao().updateStatus(jobId, DownloadStatus.QUEUED.name)
        launchDownload(jobId)
    }

    suspend fun cancelDownload(jobId: String) {
        activeDownloadJobs.remove(jobId)?.cancel()
        val job = database.downloadJobDao().getById(jobId)
        job?.remoteJobId?.let { remoteId ->
            runCatching { backendClient.getService()?.cancelDownload(remoteId) }
        }
        database.downloadJobDao().updateStatus(jobId, DownloadStatus.CANCELLED.name)
    }

    suspend fun removeDownload(jobId: String) {
        activeDownloadJobs.remove(jobId)?.cancel()
        database.downloadJobDao().deleteById(jobId)
    }

    suspend fun startConversion(
        inputUri: Uri,
        outputBaseName: String,
        targetFormat: String,
        audioBitrateKbps: Int,
        sampleRateHz: Int,
        resolution: String?,
    ): Result<String> {
        val settings = preferences.settingsFlow.first()
        val decision = engineRouter.routeConversion(targetFormat, settings.engineMode)
        if (decision is RoutingDecision.Blocked) {
            return Result.failure(IllegalStateException(decision.error.message))
        }
        val selectedEngine = (decision as RoutingDecision.Selected).engine
        val inputName = queryDisplayName(inputUri) ?: "input_media"
        val inputExt = inputName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val jobId = UUID.randomUUID().toString()

        val entity = ConversionJobEntity(
            id = jobId,
            inputUri = inputUri.toString(),
            inputName = inputName,
            inputFormat = inputExt,
            outputName = "${UrlAnalyzer.sanitizeFilename(outputBaseName)}.${targetFormat.lowercase(Locale.ROOT)}",
            outputFormat = targetFormat.lowercase(Locale.ROOT),
            targetAudioBitrateKbps = audioBitrateKbps,
            targetSampleRateHz = sampleRateHz,
            targetResolution = resolution,
            engineUsed = selectedEngine.name,
            status = "CONVERTING",
        )
        database.conversionJobDao().upsert(entity)

        val job = scope.launch {
            try {
                if (selectedEngine == EngineType.LOCAL_MEDIA_CODEC) {
                    val outFile = localEngine.convertLocalMedia(
                        inputUri = inputUri,
                        outputFilename = outputBaseName,
                        outputFormat = targetFormat,
                        onProgress = { pct ->
                            database.conversionJobDao().updateProgress(jobId, pct, "CONVERTING")
                        },
                    )
                    val (durMs, mime) = localEngine.inspectLocalFileMetadata(Uri.fromFile(outFile))
                    database.conversionJobDao().finishJob(
                        id = jobId,
                        status = "COMPLETED",
                        progress = 1f,
                        outputPath = outFile.absolutePath,
                        outputSizeBytes = outFile.length(),
                        errorMessage = null,
                    )
                    database.mediaRecordDao().upsert(
                        MediaRecordEntity(
                            id = UUID.randomUUID().toString(),
                            title = outFile.nameWithoutExtension,
                            artist = "Converted (${targetFormat.uppercase(Locale.ROOT)})",
                            category = MediaCategory.CONVERTED.name,
                            filePath = outFile.absolutePath,
                            contentUri = Uri.fromFile(outFile).toString(),
                            mimeType = mime.ifBlank { guessMime(targetFormat, "audio") },
                            fileExtension = targetFormat.lowercase(Locale.ROOT),
                            sizeBytes = outFile.length(),
                            durationMs = durMs,
                            sha256Hash = localEngine.computeSha256(outFile),
                        ),
                    )
                } else {
                    // Copy SAF URI into temp cache file, upload to Cloud FFmpeg, retrieve converted artifact
                    val tempInput = File(context.cacheDir, "conv_${jobId}_${UrlAnalyzer.sanitizeFilename(inputName)}")
                    context.contentResolver.openInputStream(inputUri)?.use { input ->
                        tempInput.outputStream().use { output -> input.copyTo(output) }
                    } ?: throw IllegalStateException("Cannot read selected input file.")
                    try {
                        val remote = backendClient.uploadConversion(
                            file = tempInput,
                            outputFormat = targetFormat,
                            audioBitrateKbps = audioBitrateKbps,
                            sampleRateHz = sampleRateHz,
                            resolution = resolution,
                        )
                        val service = backendClient.getService() ?: error("Backend disconnected.")
                        var state = remote
                        while (state.status !in setOf("completed", "failed", "cancelled")) {
                            database.conversionJobDao().updateProgress(jobId, state.progress * 0.9f, "CONVERTING")
                            delay(1000L)
                            state = service.getConversion(remote.id)
                        }
                        if (state.status != "completed" || state.artifactUrl.isNullOrBlank()) {
                            throw IllegalStateException(state.errorMessage ?: "Cloud conversion failed.")
                        }
                        val dl = localEngine.downloadDirect(
                            url = backendClient.resolveArtifactUrl(state.artifactUrl),
                            targetDir = localEngine.getConvertedDir(),
                            filename = entity.outputName,
                            authToken = settings.backendApiToken.takeIf { it.isNotBlank() },
                            onProgress = { _, _, _, pct ->
                                database.conversionJobDao().updateProgress(jobId, 0.9f + pct * 0.1f, "CONVERTING")
                            },
                        )
                        database.conversionJobDao().finishJob(
                            id = jobId,
                            status = "COMPLETED",
                            progress = 1f,
                            outputPath = dl.file.absolutePath,
                            outputSizeBytes = dl.totalBytes,
                            errorMessage = null,
                        )
                    } finally {
                        tempInput.delete()
                    }
                }
            } catch (ce: CancellationException) {
                database.conversionJobDao().finishJob(jobId, "CANCELLED", 0f, null, 0L, "Cancelled by user")
                throw ce
            } catch (e: Exception) {
                database.conversionJobDao().finishJob(
                    id = jobId,
                    status = "FAILED",
                    progress = 0f,
                    outputPath = null,
                    outputSizeBytes = 0L,
                    errorMessage = e.message ?: "Conversion failed.",
                )
            } finally {
                activeConversionJobs.remove(jobId)
            }
        }
        activeConversionJobs[jobId] = job
        return Result.success(jobId)
    }

    suspend fun cancelConversion(jobId: String) {
        activeConversionJobs.remove(jobId)?.cancel()
        database.conversionJobDao().finishJob(jobId, "CANCELLED", 0f, null, 0L, "Cancelled by user")
    }

    suspend fun removeConversion(jobId: String) {
        activeConversionJobs.remove(jobId)?.cancel()
        database.conversionJobDao().deleteById(jobId)
    }

    suspend fun importLocalMediaToLibrary(uri: Uri): MediaRecordEntity = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        val name = queryDisplayName(uri) ?: "Imported Media"
        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val (durationMs, mime) = localEngine.inspectLocalFileMetadata(uri)
        val sizeBytes = queryFileSize(uri)
        val category = when {
            mime.startsWith("audio/") || ext in setOf("mp3", "m4a", "aac", "wav", "flac", "opus", "ogg") -> MediaCategory.MUSIC
            mime.startsWith("video/") || ext in setOf("mp4", "mkv", "webm", "mov", "avi") -> MediaCategory.VIDEO
            ext in setOf("srt", "vtt", "ass", "ssa") -> MediaCategory.SUBTITLE
            else -> MediaCategory.OTHER
        }
        val record = MediaRecordEntity(
            id = UUID.randomUUID().toString(),
            title = name.substringBeforeLast('.').ifBlank { name },
            artist = "Local File",
            category = category.name,
            contentUri = uri.toString(),
            mimeType = mime.ifBlank { guessMime(ext, "other") },
            fileExtension = ext,
            sizeBytes = sizeBytes,
            durationMs = durationMs,
        )
        database.mediaRecordDao().upsert(record)
        record
    }

    suspend fun renameMedia(id: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isNotEmpty()) database.mediaRecordDao().rename(id, clean)
    }

    suspend fun deleteMedia(record: MediaRecordEntity) {
        record.filePath?.let { path ->
            runCatching { File(path).takeIf { it.exists() }?.delete() }
        }
        database.mediaRecordDao().deleteById(record.id)
    }

    suspend fun createPlaylist(name: String, description: String = "") {
        val clean = name.trim()
        if (clean.isEmpty()) return
        database.playlistDao().upsert(
            PlaylistEntity(id = UUID.randomUUID().toString(), name = clean, description = description.trim()),
        )
    }

    suspend fun deletePlaylist(id: String) = database.playlistDao().deletePlaylist(id)

    suspend fun addMediaToPlaylist(playlistId: String, mediaId: String) {
        database.playlistDao().addItem(PlaylistItemEntity(playlistId = playlistId, mediaId = mediaId))
    }

    suspend fun getShareUriForPath(path: String): Uri? {
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull()
    }

    suspend fun clearCacheBytes(): Long = withContext(Dispatchers.IO) {
        val before = localEngine.calculateFolderSize(context.cacheDir)
        context.cacheDir.listFiles()?.forEach { runCatching { it.deleteRecursively() } }
        before
    }

    fun getStorageStats(): Triple<Long, Long, Long> {
        val usedByApp = localEngine.calculateFolderSize(localEngine.getDownloadsDir()) +
            localEngine.calculateFolderSize(localEngine.getConvertedDir()) +
            localEngine.calculateFolderSize(localEngine.getSubtitlesDir())
        val cacheBytes = localEngine.calculateFolderSize(context.cacheDir)
        val stat = android.os.StatFs((context.getExternalFilesDir(null) ?: context.filesDir).absolutePath)
        val freeBytes = stat.availableBlocksLong * stat.blockSizeLong
        return Triple(usedByApp, cacheBytes, freeBytes)
    }

    fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    private fun queryFileSize(uri: Uri): Long {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getLong(0) else 0L
            } ?: 0L
        }.getOrDefault(0L)
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun isOnWifi(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    private fun guessMime(ext: String, kind: String): String = when (ext.lowercase(Locale.ROOT)) {
        "mp4" -> "video/mp4"
        "mkv" -> "video/x-matroska"
        "webm" -> "video/webm"
        "mov" -> "video/quicktime"
        "avi" -> "video/x-msvideo"
        "mp3" -> "audio/mpeg"
        "m4a" -> "audio/mp4"
        "aac" -> "audio/aac"
        "wav" -> "audio/wav"
        "flac" -> "audio/flac"
        "opus" -> "audio/opus"
        "ogg" -> "audio/ogg"
        "srt" -> "application/x-subrip"
        "vtt" -> "text/vtt"
        "ass", "ssa" -> "text/x-ssa"
        else -> if (kind == "audio") "audio/*" else if (kind == "video") "video/*" else "application/octet-stream"
    }
}
