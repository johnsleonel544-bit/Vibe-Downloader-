package com.example.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.core.FormatUtils
import com.example.player.PlaybackUiState
import com.example.ui.components.VybeMediaThumbnail
import com.example.ui.theme.VybeAccent
import com.example.ui.theme.VybeBackground
import com.example.ui.theme.VybeBorder
import com.example.ui.theme.VybeError
import com.example.ui.theme.VybeOnAccent
import com.example.ui.theme.VybeSurface
import com.example.ui.theme.VybeSurfaceElevated
import com.example.ui.theme.VybeTextSecondary

@Composable
fun MediaPlayerScreen(
    playback: PlaybackUiState,
    exoPlayer: ExoPlayer,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val media = playback.currentMedia
    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VybeBackground)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 20.dp),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("player_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (playback.isVideo) "VIDEO PLAYER" else "NOW PLAYING",
                    style = MaterialTheme.typography.labelSmall,
                    color = VybeAccent,
                )
                Text(
                    text = media?.fileExtension?.uppercase().orEmpty().ifBlank { "MEDIA3" },
                    style = MaterialTheme.typography.bodySmall,
                    color = VybeTextSecondary,
                )
            }
            Spacer(Modifier.size(48.dp))
        }

        Spacer(Modifier.height(12.dp))

        // Artwork or live Media3 Video PlayerView
        if (playback.isVideo) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(VybeSurface),
            ) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = true
                        }
                    },
                    update = { view ->
                        if (view.player != exoPlayer) view.player = exoPlayer
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        } else {
            VybeMediaThumbnail(
                model = media?.thumbnailUri,
                contentDescription = media?.title ?: "Album artwork",
                cornerRadiusDp = 24,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .padding(horizontal = 16.dp),
            )
        }

        Spacer(Modifier.height(24.dp))

        // Track metadata
        Text(
            text = media?.title ?: "No track selected",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = media?.artist?.ifBlank { "Local Media" } ?: "Select an item from your library",
            style = MaterialTheme.typography.bodyLarge,
            color = VybeTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        playback.errorMessage?.let { err ->
            Spacer(Modifier.height(8.dp))
            Text(text = err, style = MaterialTheme.typography.bodySmall, color = VybeError)
        }

        Spacer(Modifier.height(20.dp))

        // Seek bar
        val duration = playback.durationMs.coerceAtLeast(1L)
        Slider(
            value = (playback.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f),
            onValueChange = { fraction -> onSeekTo((fraction * duration).toLong()) },
            colors = SliderDefaults.colors(
                thumbColor = VybeAccent,
                activeTrackColor = VybeAccent,
                inactiveTrackColor = VybeSurfaceElevated,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(FormatUtils.formatDuration(playback.positionMs), style = MaterialTheme.typography.labelSmall, color = VybeTextSecondary)
            Text(FormatUtils.formatDuration(playback.durationMs), style = MaterialTheme.typography.labelSmall, color = VybeTextSecondary)
        }

        Spacer(Modifier.height(16.dp))

        // Main transport controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onToggleShuffle) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (playback.shuffleEnabled) VybeAccent else VybeTextSecondary,
                )
            }
            IconButton(onClick = onPrevious) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(30.dp))
            }
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(VybeAccent)
                    .clickable(onClick = onTogglePlayPause)
                    .testTag("player_play_pause_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playback.isPlaying) "Pause" else "Play",
                    tint = VybeOnAccent,
                    modifier = Modifier.size(34.dp),
                )
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(30.dp))
            }
            IconButton(onClick = onCycleRepeat) {
                Icon(
                    imageVector = if (playback.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = "Repeat mode",
                    tint = if (playback.repeatMode != Player.REPEAT_MODE_OFF) VybeAccent else VybeTextSecondary,
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // -10s / +10s / Speed row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { onSeekBy(-10_000L) }) {
                Icon(Icons.Rounded.Replay10, contentDescription = "Rewind 10 seconds", tint = VybeTextSecondary)
            }
            Spacer(Modifier.width(12.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = VybeSurface,
                border = BorderStroke(1.dp, VybeBorder),
                modifier = Modifier.clickable {
                    val idx = speeds.indexOfFirst { it == playback.playbackSpeed }
                    val next = speeds[(idx + 1) % speeds.size]
                    onSetSpeed(next)
                },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = VybeAccent, modifier = Modifier.size(16.dp))
                    Text("${playback.playbackSpeed}x", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.width(12.dp))
            IconButton(onClick = { onSeekBy(10_000L) }) {
                Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10 seconds", tint = VybeTextSecondary)
            }
        }
    }
}
