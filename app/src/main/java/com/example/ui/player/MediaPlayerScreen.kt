package com.example.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.rounded.Equalizer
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.core.FormatUtils
import com.example.data.local.MediaRecordEntity
import com.example.player.PlaybackUiState
import com.example.ui.components.VybeMediaThumbnail
import com.example.ui.theme.VybeAccent
import com.example.ui.theme.VybeBackground
import com.example.ui.theme.VybeError
import com.example.ui.theme.VybeOnAccent
import com.example.ui.theme.VybeSurfaceElevated
import com.example.ui.theme.VybeTextMuted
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
    onSelectQueueItem: (MediaRecordEntity) -> Unit = {},
    onShareCurrent: ((MediaRecordEntity) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val media = playback.currentMedia
    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    val duration = playback.durationMs.coerceAtLeast(1L)
    val progressFraction = (playback.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VybeBackground)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 28.dp),
        ) {
            // Edge-to-edge 16:9 Video Player or Artwork with thin yellow progress line (Image 7)
            item {
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (playback.isVideo) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .background(Color.Black),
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
                            cornerRadiusDp = 0,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 11f),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f)),
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("player_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(Color.White.copy(alpha = 0.25f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressFraction)
                                .height(2.dp)
                                .background(VybeAccent),
                        )
                    }
                }
            }

            // Circular avatar + title row (Image 7)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(VybeSurfaceElevated),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (playback.isVideo) Icons.Rounded.PlayArrow else Icons.Outlined.Headphones,
                            contentDescription = null,
                            tint = VybeAccent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = media?.title ?: "No media selected",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = media?.artist?.ifBlank { "Local Media" } ?: "Open an item from Play",
                            style = MaterialTheme.typography.bodySmall,
                            color = VybeTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Prominent yellow pill CTA + audio/speed controls
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onTogglePlayPause,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = VybeAccent, contentColor = VybeOnAccent),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("player_play_pause_button"),
                    ) {
                        Icon(
                            imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (playback.isPlaying) "Pause" else "Play",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF1E1E1E),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable {
                                val idx = speeds.indexOfFirst { it == playback.playbackSpeed }
                                onSetSpeed(speeds[(idx + 1) % speeds.size])
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.Speed, contentDescription = null, tint = VybeAccent, modifier = Modifier.size(16.dp))
                            Text("${playback.playbackSpeed}x", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                    }
                }
            }

            playback.errorMessage?.let { err ->
                item {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = VybeError,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }
            }

            // Seek slider & transport controls
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Slider(
                        value = progressFraction,
                        onValueChange = { fraction -> onSeekTo((fraction * duration).toLong()) },
                        colors = SliderDefaults.colors(
                            thumbColor = VybeAccent,
                            activeTrackColor = VybeAccent,
                            inactiveTrackColor = Color(0xFF2B2B2B),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(FormatUtils.formatDuration(playback.positionMs), style = MaterialTheme.typography.labelSmall, color = VybeTextSecondary)
                        Text(FormatUtils.formatDuration(playback.durationMs), style = MaterialTheme.typography.labelSmall, color = VybeTextSecondary)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onToggleShuffle) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = if (playback.shuffleEnabled) VybeAccent else VybeTextSecondary)
                        }
                        IconButton(onClick = { onSeekBy(-10_000L) }) {
                            Icon(Icons.Rounded.Replay10, contentDescription = "Back 10 seconds", tint = VybeTextSecondary)
                        }
                        IconButton(onClick = onPrevious) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                        IconButton(onClick = onNext) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                        IconButton(onClick = { onSeekBy(10_000L) }) {
                            Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10 seconds", tint = VybeTextSecondary)
                        }
                        IconButton(onClick = onCycleRepeat) {
                            Icon(
                                imageVector = if (playback.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                contentDescription = "Repeat",
                                tint = if (playback.repeatMode != Player.REPEAT_MODE_OFF) VybeAccent else VybeTextSecondary,
                            )
                        }
                    }
                }
            }

            // Up Next / Queue rows matching Image 7
            if (playback.queue.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Text(
                            text = "Up Next",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                        Text(
                            text = "${playback.queue.size} ${if (playback.queue.size == 1) "item" else "items"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = VybeTextSecondary,
                        )
                    }
                }
                itemsIndexed(playback.queue, key = { idx, item -> "${item.id}_$idx" }) { _, item ->
                    val isActive = item.id == media?.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectQueueItem(item) }
                            .padding(start = 6.dp, end = 12.dp, top = 7.dp, bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.width(12.dp), contentAlignment = Alignment.Center) {
                            if (isActive) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(VybeAccent),
                                )
                            }
                        }
                        Box(modifier = Modifier.size(width = 108.dp, height = 62.dp)) {
                            VybeMediaThumbnail(
                                model = item.thumbnailUri,
                                contentDescription = item.title,
                                cornerRadiusDp = 6,
                                modifier = Modifier.fillMaxSize(),
                            )
                            if (isActive) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(4.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.Black.copy(alpha = 0.65f))
                                        .padding(2.dp),
                                ) {
                                    Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isActive) VybeAccent else Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.artist.ifBlank { item.fileExtension.uppercase() },
                                style = MaterialTheme.typography.labelSmall,
                                color = VybeTextSecondary,
                                maxLines = 1,
                            )
                            if (item.durationMs > 0L) {
                                Text(
                                    text = FormatUtils.formatDuration(item.durationMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VybeTextMuted,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
