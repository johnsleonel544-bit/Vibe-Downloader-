package com.example.player

import android.content.Context
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.local.MediaRecordEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackUiState(
    val currentMedia: MediaRecordEntity? = null,
    val queue: List<MediaRecordEntity> = emptyList(),
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val isVideo: Boolean = false,
    val errorMessage: String? = null,
)

class VybePlayerController(context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val player: ExoPlayer = ExoPlayer.Builder(context.applicationContext)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build(),
            true,
        )
        .setHandleAudioBecomingNoisy(true)
        .build()

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var tickerJob: Job? = null

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying, durationMs = player.duration.coerceAtLeast(0L)) }
            if (isPlaying) startTicker() else stopTicker()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY) {
                _state.update { it.copy(durationMs = player.duration.coerceAtLeast(0L), errorMessage = null) }
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val idx = player.currentMediaItemIndex
            val queue = _state.value.queue
            val current = queue.getOrNull(idx)
            _state.update {
                it.copy(
                    currentMedia = current ?: it.currentMedia,
                    isVideo = current?.mimeType?.startsWith("video/") == true || current?.category == "VIDEO",
                    durationMs = player.duration.coerceAtLeast(0L),
                    positionMs = player.currentPosition.coerceAtLeast(0L),
                )
            }
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    errorMessage = error.localizedMessage ?: "Unable to play this media file.",
                )
            }
        }
    }

    init {
        player.addListener(listener)
    }

    fun playItem(item: MediaRecordEntity, queue: List<MediaRecordEntity> = listOf(item)) {
        val items = if (queue.any { it.id == item.id }) queue else listOf(item)
        val startIdx = items.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
        val mediaItems = items.map { rec ->
            MediaItem.Builder()
                .setMediaId(rec.id)
                .setUri(Uri.parse(rec.contentUri))
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(rec.title)
                        .setArtist(rec.artist.ifBlank { "Local Media" })
                        .setAlbumTitle(rec.album.ifBlank { "VYBE Library" })
                        .build(),
                )
                .build()
        }
        _state.update {
            it.copy(
                currentMedia = item,
                queue = items,
                isVideo = item.mimeType.startsWith("video/") || item.category == "VIDEO",
                positionMs = 0L,
                errorMessage = null,
            )
        }
        player.setMediaItems(mediaItems, startIdx, 0L)
        player.prepare()
        player.play()
    }

    fun togglePlayPause() {
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_IDLE && _state.value.currentMedia != null) {
                player.prepare()
            }
            player.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val safe = positionMs.coerceIn(0L, player.duration.coerceAtLeast(0L))
        player.seekTo(safe)
        _state.update { it.copy(positionMs = safe) }
    }

    fun seekBy(deltaMs: Long) {
        seekTo(player.currentPosition + deltaMs)
    }

    fun next() {
        if (player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
        }
    }

    fun previous() {
        if (player.currentPosition > 3000L || !player.hasPreviousMediaItem()) {
            player.seekTo(0L)
        } else {
            player.seekToPreviousMediaItem()
        }
    }

    fun setSpeed(speed: Float) {
        val safe = speed.coerceIn(0.5f, 2.5f)
        player.playbackParameters = PlaybackParameters(safe)
        _state.update { it.copy(playbackSpeed = safe) }
    }

    fun toggleShuffle() {
        val next = !player.shuffleModeEnabled
        player.shuffleModeEnabled = next
        _state.update { it.copy(shuffleEnabled = next) }
    }

    fun cycleRepeatMode() {
        val next = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        player.repeatMode = next
        _state.update { it.copy(repeatMode = next) }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                _state.update {
                    it.copy(
                        positionMs = player.currentPosition.coerceAtLeast(0L),
                        durationMs = player.duration.coerceAtLeast(0L),
                    )
                }
                delay(250L)
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    fun release() {
        stopTicker()
        player.removeListener(listener)
        player.release()
    }
}
