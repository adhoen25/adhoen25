package com.adun.musicplayer.ui.screens.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.adun.musicplayer.data.model.formatDuration
import com.adun.musicplayer.playback.PlaybackState
import com.adun.musicplayer.playback.RepeatMode
import com.adun.musicplayer.ui.components.AccentGlowRing
import com.adun.musicplayer.ui.components.AlbumArtImage
import com.adun.musicplayer.ui.components.FormatBadge
import com.adun.musicplayer.ui.components.SongListItem
import com.adun.musicplayer.ui.theme.AquaCyan
import com.adun.musicplayer.ui.theme.ElectricViolet
import com.adun.musicplayer.ui.theme.ObsidianBackground
import com.adun.musicplayer.ui.theme.ObsidianSurfaceHighest
import com.adun.musicplayer.ui.theme.SubtleBorder
import com.adun.musicplayer.ui.theme.TextMuted
import com.adun.musicplayer.ui.theme.TextPrimary
import com.adun.musicplayer.ui.theme.TextSecondary

@Composable
fun NowPlayingScreen(
    playbackState: PlaybackState,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeatMode: () -> Unit,
    onPlayQueueIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onCollapse)

    val song = playbackState.currentSong
    var showQueue by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = ObsidianBackground
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1A1434),
                            ObsidianBackground,
                            Color(0xFF0B1520)
                        )
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onCollapse) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Minimize player",
                            tint = TextPrimary,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (showQueue) "UP NEXT QUEUE" else "NOW PLAYING",
                            style = MaterialTheme.typography.labelMedium,
                            color = AquaCyan
                        )
                        if (song != null) {
                            Text(
                                text = song.folderName,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(onClick = { showQueue = !showQueue }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = "Toggle queue",
                            tint = if (showQueue) AquaCyan else TextSecondary
                        )
                    }
                }

                if (song == null) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Select any local track to begin playback.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextSecondary
                        )
                    }
                    return@Column
                }

                if (showQueue) {
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(
                            items = playbackState.queue,
                            key = { index, item -> "queue_${index}_${item.id}" }
                        ) { index, queueSong ->
                            val isCurrent = index == playbackState.currentIndex
                            SongListItem(
                                song = queueSong,
                                isCurrentTrack = isCurrent,
                                isPlaying = isCurrent && playbackState.isPlaying,
                                trackPrefix = "${index + 1}",
                                onClick = { onPlayQueueIndex(index) }
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.weight(0.5f))

                    Box(
                        modifier = Modifier
                            .widthIn(max = 320.dp)
                            .fillMaxWidth(0.84f)
                            .aspectRatio(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        AccentGlowRing(modifier = Modifier.fillMaxSize())
                        AlbumArtImage(
                            contentUri = song.contentUri,
                            albumArtUri = song.albumArtUri,
                            contentDescription = song.title,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            cornerRadius = 26.dp,
                            iconSize = 72.dp,
                            targetSizePx = 640
                        )
                    }

                    Spacer(modifier = Modifier.weight(0.6f))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FormatBadge(format = song.format)
                            if (song.sizeBytes > 0L) {
                                Text(
                                    text = song.formattedSize,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextMuted
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${song.artist} • ${song.album}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                }

                // Seek bar & timestamps
                val totalDurationMs = playbackState.durationMs.coerceAtLeast(song.durationMs).coerceAtLeast(1L)
                var isScrubbing by remember(song.id) { mutableStateOf(false) }
                var scrubPositionMs by remember(song.id) { mutableLongStateOf(0L) }
                val activePositionMs = if (isScrubbing) {
                    scrubPositionMs
                } else {
                    playbackState.currentPositionMs.coerceIn(0L, totalDurationMs)
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    Slider(
                        value = activePositionMs.toFloat(),
                        onValueChange = { newValue ->
                            isScrubbing = true
                            scrubPositionMs = newValue.toLong().coerceIn(0L, totalDurationMs)
                        },
                        onValueChangeFinished = {
                            onSeekTo(scrubPositionMs)
                            isScrubbing = false
                        },
                        valueRange = 0f..totalDurationMs.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = AquaCyan,
                            activeTrackColor = ElectricViolet,
                            inactiveTrackColor = ObsidianSurfaceHighest
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDuration(activePositionMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = formatDuration(totalDurationMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Main transport controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IconButton(onClick = onToggleShuffle) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (playbackState.shuffleEnabled) AquaCyan else TextMuted,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    IconButton(
                        onClick = onSkipPrevious,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous track",
                            tint = TextPrimary,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(ElectricViolet, AquaCyan)
                                )
                            )
                            .border(1.dp, SubtleBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(
                            onClick = onTogglePlayPause,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = if (playbackState.isPlaying) {
                                    Icons.Rounded.Pause
                                } else {
                                    Icons.Rounded.PlayArrow
                                },
                                contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                                tint = TextPrimary,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onSkipNext,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next track",
                            tint = TextPrimary,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    IconButton(onClick = onCycleRepeatMode) {
                        val icon = when (playbackState.repeatMode) {
                            RepeatMode.ONE -> Icons.Rounded.RepeatOne
                            else -> Icons.Rounded.Repeat
                        }
                        val tint = when (playbackState.repeatMode) {
                            RepeatMode.OFF -> TextMuted
                            RepeatMode.ALL, RepeatMode.ONE -> AquaCyan
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = "Repeat mode",
                            tint = tint,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
