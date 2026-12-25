package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.clipboard.ClipboardMonitor
import com.example.clipboard.ClipboardSuggestion
import com.example.core.EngineMode
import com.example.core.InputClassification
import com.example.core.InspectedMedia
import com.example.core.MediaFormatOption
import com.example.core.MediaPlatform
import com.example.core.PlaylistEntry
import com.example.core.SearchResultItem
import com.example.core.UrlAnalyzer
import com.example.core.VybeError
import com.example.data.backend.BackendDiagnostics
import com.example.data.local.ConversionJobEntity
import com.example.data.local.DownloadJobEntity
import com.example.data.local.MediaRecordEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.VybeSettings
import com.example.data.repository.InspectResult
import com.example.data.repository.SearchOutcome
import com.example.data.repository.VybeRepository
import com.example.player.PlaybackUiState
import com.example.player.VybePlayerController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class DiscoveryTab(val label: String) {
    SEARCH("Search"),
    YOUTUBE("YouTube"),
    MUSIC("Music"),
    MORE("More"),
    SUB("Sub"),
}

sealed interface InspectUiState {
    data object Idle : InspectUiState
    data class Loading(val input: String) : InspectUiState
    data class Success(val media: InspectedMedia, val engineNote: String) : InspectUiState
    data class Error(val error: VybeError) : InspectUiState
}

sealed interface SearchResultsUiState {
    data object Idle : SearchResultsUiState
    data class Loading(val query: String, val source: String) : SearchResultsUiState
    data class Success(val query: String, val source: String, val items: List<SearchResultItem>, val note: String) : SearchResultsUiState
    data class Error(val error: VybeError) : SearchResultsUiState
}

sealed interface FeedUiState {
    data object Idle : FeedUiState
    data object Loading : FeedUiState
    data class Success(val items: List<SearchResultItem>, val shortsOrAlt: List<SearchResultItem> = emptyList()) : FeedUiState
    data class Error(val error: VybeError) : FeedUiState
}

class VybeViewModel(
    val repository: VybeRepository,
    val clipboardMonitor: ClipboardMonitor,
    val playerController: VybePlayerController,
) : ViewModel() {

    val downloads: StateFlow<List<DownloadJobEntity>> = repository.downloadsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val conversions: StateFlow<List<ConversionJobEntity>> = repository.conversionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchHistory: StateFlow<List<SearchHistoryEntity>> = repository.searchHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val library: StateFlow<List<MediaRecordEntity>> = repository.libraryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<PlaylistEntity>> = repository.playlistsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<VybeSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VybeSettings())

    val backendDiagnostics: StateFlow<BackendDiagnostics> = repository.backendDiagnosticsFlow
    val clipboardSuggestion: StateFlow<ClipboardSuggestion?> = clipboardMonitor.suggestion
    val playbackState: StateFlow<PlaybackUiState> = playerController.state

    private val _selectedDiscoveryTab = MutableStateFlow(DiscoveryTab.SEARCH)
    val selectedDiscoveryTab: StateFlow<DiscoveryTab> = _selectedDiscoveryTab.asStateFlow()

    private val _searchInput = MutableStateFlow("")
    val searchInput: StateFlow<String> = _searchInput.asStateFlow()

    private val _inputClassification = MutableStateFlow<InputClassification>(InputClassification.SearchQuery(""))
    val inputClassification: StateFlow<InputClassification> = _inputClassification.asStateFlow()

    private val _inspectState = MutableStateFlow<InspectUiState>(InspectUiState.Idle)
    val inspectState: StateFlow<InspectUiState> = _inspectState.asStateFlow()

    private val _searchResultsState = MutableStateFlow<SearchResultsUiState>(SearchResultsUiState.Idle)
    val searchResultsState: StateFlow<SearchResultsUiState> = _searchResultsState.asStateFlow()

    private val _youtubeFeedState = MutableStateFlow<FeedUiState>(FeedUiState.Idle)
    val youtubeFeedState: StateFlow<FeedUiState> = _youtubeFeedState.asStateFlow()

    private val _musicFeedState = MutableStateFlow<FeedUiState>(FeedUiState.Idle)
    val musicFeedState: StateFlow<FeedUiState> = _musicFeedState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _showClipboardSheet = MutableStateFlow(false)
    val showClipboardSheet: StateFlow<Boolean> = _showClipboardSheet.asStateFlow()

    fun selectDiscoveryTab(tab: DiscoveryTab) {
        _selectedDiscoveryTab.value = tab
        if (tab == DiscoveryTab.YOUTUBE && _youtubeFeedState.value is FeedUiState.Idle) {
            loadYoutubeFeed()
        } else if (tab == DiscoveryTab.MUSIC && _musicFeedState.value is FeedUiState.Idle) {
            loadMusicFeed()
        }
    }

    fun loadYoutubeFeed(force: Boolean = false) {
        if (!force && _youtubeFeedState.value is FeedUiState.Loading) return
        viewModelScope.launch {
            _youtubeFeedState.value = FeedUiState.Loading
            val main = repository.searchSource("trending music video mix", "youtube", recordInHistory = false)
            val shorts = repository.searchSource("#shorts trending", "youtube", recordInHistory = false)
            when (main) {
                is SearchOutcome.Success -> {
                    val altItems = (shorts as? SearchOutcome.Success)?.items.orEmpty().take(9)
                    _youtubeFeedState.value = FeedUiState.Success(main.items, altItems)
                }
                is SearchOutcome.Failure -> {
                    _youtubeFeedState.value = FeedUiState.Error(main.error)
                }
            }
        }
    }

    fun loadMusicFeed(force: Boolean = false) {
        if (!force && _musicFeedState.value is FeedUiState.Loading) return
        viewModelScope.launch {
            _musicFeedState.value = FeedUiState.Loading
            val main = repository.searchSource("official audio top songs", "music", recordInHistory = false)
            val mixes = repository.searchSource("music mix playlist 2025", "music", recordInHistory = false)
            when (main) {
                is SearchOutcome.Success -> {
                    val mixItems = (mixes as? SearchOutcome.Success)?.items.orEmpty().take(10)
                    _musicFeedState.value = FeedUiState.Success(main.items, mixItems)
                }
                is SearchOutcome.Failure -> {
                    _musicFeedState.value = FeedUiState.Error(main.error)
                }
            }
        }
    }

    fun updateSearchInput(text: String) {
        _searchInput.value = text
        _inputClassification.value = UrlAnalyzer.classify(text)
    }

    fun submitInput(overrideInput: String? = null, sourceHint: String = "youtube", onOpenDetails: () -> Unit = {}) {
        val raw = (overrideInput ?: _searchInput.value).trim()
        if (raw.isEmpty()) return
        if (overrideInput != null) {
            updateSearchInput(overrideInput)
        }
        val classified = UrlAnalyzer.classify(raw)
        when (classified) {
            is InputClassification.ValidUrl -> inspectUrl(
                url = classified.normalizedUrl,
                isVerticalHint = false,
                onOpenDetails = onOpenDetails,
            )
            is InputClassification.InvalidOrBlockedUrl -> {
                _inspectState.value = InspectUiState.Error(VybeError.ExtractionFailed(classified.reason))
            }
            is InputClassification.SearchQuery -> performSearch(classified.query, sourceHint)
        }
    }

    fun inspectUrl(
        url: String,
        isVerticalHint: Boolean = false,
        onOpenDetails: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _inspectState.value = InspectUiState.Loading(url)
            when (val result = repository.inspectMedia(url)) {
                is InspectResult.Success -> {
                    val media = if (isVerticalHint) {
                        result.media.copy(isVerticalHint = true)
                    } else {
                        result.media
                    }
                    _inspectState.value = InspectUiState.Success(media, result.engineNote)
                    onOpenDetails()
                }
                is InspectResult.Failure -> {
                    _inspectState.value = InspectUiState.Error(result.error)
                }
            }
        }
    }

    fun performSearch(query: String, source: String) {
        viewModelScope.launch {
            _searchResultsState.value = SearchResultsUiState.Loading(query, source)
            when (val outcome = repository.searchSource(query, source)) {
                is SearchOutcome.Success -> {
                    _searchResultsState.value = SearchResultsUiState.Success(
                        query = query,
                        source = source,
                        items = outcome.items,
                        note = outcome.sourceNote,
                    )
                }
                is SearchOutcome.Failure -> {
                    _searchResultsState.value = SearchResultsUiState.Error(outcome.error)
                }
            }
        }
    }

    fun clearInspectState() {
        _inspectState.value = InspectUiState.Idle
    }

    fun clearSearchResults() {
        _searchResultsState.value = SearchResultsUiState.Idle
    }

    fun pasteFromClipboard(): Boolean {
        val text = clipboardMonitor.readPrimaryClipText() ?: run {
            showMessage("Clipboard is empty")
            return false
        }
        val extracted = UrlAnalyzer.extractFirstUrl(text) ?: text
        updateSearchInput(extracted)
        showMessage("Pasted from clipboard")
        return true
    }

    fun checkClipboardOnForeground() {
        val current = settings.value
        clipboardMonitor.checkClipboardOnForeground(
            enabled = current.clipboardDetectionEnabled,
            ignoreDuplicates = current.clipboardIgnoreDuplicates,
            lastPersistedDismissedHash = current.lastDismissedClipboardHash,
        )
        if (clipboardMonitor.suggestion.value != null) {
            _showClipboardSheet.value = true
        }
    }

    fun openClipboardSheet() {
        if (clipboardMonitor.suggestion.value != null) {
            _showClipboardSheet.value = true
        }
    }

    fun dismissClipboardSuggestion() {
        _showClipboardSheet.value = false
        val hash = clipboardMonitor.dismissCurrent()
        if (hash != null) {
            viewModelScope.launch {
                repository.preferences.setLastDismissedClipboardHash(hash)
            }
        }
    }

    fun enqueueDownload(media: InspectedMedia, format: MediaFormatOption, onQueued: () -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.enqueueDownload(media, format)
            if (id == null) {
                showMessage("Already queued or downloaded")
            } else {
                showMessage("Queued: ${media.title} (${format.label})")
                onQueued()
            }
        }
    }

    fun enqueuePlaylistAll(
        entries: List<PlaylistEntry>,
        platform: MediaPlatform,
        audioOnly: Boolean = false,
        onQueued: () -> Unit = {},
    ) {
        if (entries.isEmpty()) return
        viewModelScope.launch {
            val (added, skipped) = repository.enqueuePlaylistEntries(entries, platform, audioOnly)
            when {
                added == 0 && skipped > 0 -> showMessage("All $skipped items are already queued or downloaded")
                skipped > 0 -> showMessage("Queued $added items ($skipped duplicates skipped)")
                else -> showMessage("Queued $added items for download")
            }
            if (added > 0) onQueued()
        }
    }

    fun enqueueSingleEntry(entry: PlaylistEntry, platform: MediaPlatform, audioOnly: Boolean = false) {
        enqueuePlaylistAll(listOf(entry), platform, audioOnly)
    }

    fun pauseDownload(id: String) = viewModelScope.launch { repository.pauseDownload(id) }
    fun resumeDownload(id: String) = viewModelScope.launch { repository.resumeDownload(id) }
    fun cancelDownload(id: String) = viewModelScope.launch { repository.cancelDownload(id) }
    fun removeDownload(id: String) = viewModelScope.launch { repository.removeDownload(id) }
    fun clearFinishedDownloads() = viewModelScope.launch {
        repository.clearFinishedDownloads()
        showMessage("Cleared finished downloads")
    }

    fun deleteSearchHistory(query: String) = viewModelScope.launch {
        repository.deleteSearchHistoryItem(query)
    }

    fun clearSearchHistory() = viewModelScope.launch {
        repository.clearSearchHistory()
        showMessage("Search history cleared")
    }

    fun startConversion(
        inputUri: Uri,
        outputBaseName: String,
        targetFormat: String,
        audioBitrateKbps: Int,
        sampleRateHz: Int,
        resolution: String?,
        onStarted: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val result = repository.startConversion(
                inputUri = inputUri,
                outputBaseName = outputBaseName,
                targetFormat = targetFormat,
                audioBitrateKbps = audioBitrateKbps,
                sampleRateHz = sampleRateHz,
                resolution = resolution,
            )
            result.onSuccess {
                showMessage("Conversion started ($targetFormat)")
                onStarted()
            }.onFailure { err ->
                showMessage(err.message ?: "Unable to start conversion")
            }
        }
    }

    fun cancelConversion(id: String) = viewModelScope.launch { repository.cancelConversion(id) }
    fun removeConversion(id: String) = viewModelScope.launch { repository.removeConversion(id) }

    fun importLocalMedia(uri: Uri) {
        viewModelScope.launch {
            val rec = repository.importLocalMediaToLibrary(uri)
            showMessage("Added to Library: ${rec.title}")
        }
    }

    fun renameMedia(id: String, title: String) = viewModelScope.launch { repository.renameMedia(id, title) }
    fun deleteMedia(record: MediaRecordEntity) = viewModelScope.launch {
        repository.deleteMedia(record)
        showMessage("Removed ${record.title}")
    }

    fun createPlaylist(name: String) = viewModelScope.launch {
        repository.createPlaylist(name)
        showMessage("Created playlist \"$name\"")
    }

    fun deletePlaylist(id: String) = viewModelScope.launch { repository.deletePlaylist(id) }

    fun addMediaToPlaylist(playlistId: String, mediaId: String) = viewModelScope.launch {
        repository.addMediaToPlaylist(playlistId, mediaId)
        showMessage("Added to playlist")
    }

    fun playMedia(item: MediaRecordEntity, queue: List<MediaRecordEntity> = listOf(item)) {
        playerController.playItem(item, queue)
    }

    // Settings updates
    fun setEngineMode(mode: EngineMode) = viewModelScope.launch { repository.preferences.setEngineMode(mode) }
    fun verifyConfigPin(pin: String): Boolean {
        return com.example.data.local.hashPin(pin) == settings.value.configPinHash
    }
    fun updateConfigPin(newPin: String) = viewModelScope.launch {
        repository.preferences.setConfigPin(newPin)
        showMessage("Passcode updated")
    }
    fun saveBackendConfig(url: String, token: String) = viewModelScope.launch {
        repository.preferences.setBackendConfig(url, token)
        val diag = repository.refreshBackendDiagnostics()
        showMessage(if (diag.isOnline) "Connected" else diag.error ?: "Saved — unable to connect")
    }
    fun setGithubRepoUrl(url: String) = viewModelScope.launch {
        val clean = url.trim().trimEnd('/')
        if (clean.isNotEmpty() && !UrlAnalyzer.isValidGitHubRepoUrl(clean)) {
            showMessage("Enter a valid https://github.com/owner/repo URL")
            return@launch
        }
        repository.preferences.setGithubRepoUrl(clean)
        showMessage(if (clean.isEmpty()) "GitHub link cleared" else "GitHub link saved")
    }
    fun refreshDiagnostics() = viewModelScope.launch {
        val diag = repository.refreshBackendDiagnostics()
        showMessage(if (diag.isOnline) "Connected" else diag.error ?: "Unable to connect")
    }
    fun setDefaultAudioFormat(ext: String) = viewModelScope.launch { repository.preferences.setDefaultAudioFormat(ext) }
    fun setDefaultVideoFormat(ext: String) = viewModelScope.launch { repository.preferences.setDefaultVideoFormat(ext) }
    fun setDefaultQuality(q: String) = viewModelScope.launch { repository.preferences.setDefaultQuality(q) }
    fun setMaxConcurrent(n: Int) = viewModelScope.launch { repository.preferences.setMaxConcurrentDownloads(n) }
    fun setWifiOnly(enabled: Boolean) = viewModelScope.launch { repository.preferences.setWifiOnly(enabled) }
    fun setDownloadNotifications(enabled: Boolean) = viewModelScope.launch { repository.preferences.setDownloadNotifications(enabled) }
    fun setClipboardDetection(enabled: Boolean) = viewModelScope.launch { repository.preferences.setClipboardDetection(enabled) }
    fun setClipboardDedup(enabled: Boolean) = viewModelScope.launch { repository.preferences.setClipboardIgnoreDuplicates(enabled) }
    fun setDefaultPlaybackSpeed(speed: Float) = viewModelScope.launch {
        repository.preferences.setDefaultPlaybackSpeed(speed)
        playerController.setSpeed(speed)
    }
    fun setCustomDownloadLocation(label: String, treeUri: String?) = viewModelScope.launch {
        repository.preferences.setCustomDownloadLocation(label, treeUri)
    }
    fun clearCache() = viewModelScope.launch {
        val cleared = repository.clearCacheBytes()
        showMessage("Cleared ${com.example.core.FormatUtils.formatBytes(cleared)} cache")
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun clearMessage() {
        _snackbarMessage.value = null
    }

    class Factory(
        private val repository: VybeRepository,
        private val clipboardMonitor: ClipboardMonitor,
        private val playerController: VybePlayerController,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return VybeViewModel(repository, clipboardMonitor, playerController) as T
        }
    }
}
