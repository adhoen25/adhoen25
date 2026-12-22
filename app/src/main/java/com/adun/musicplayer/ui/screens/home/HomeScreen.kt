package com.adun.musicplayer.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.adun.musicplayer.data.model.AudioFormat
import com.adun.musicplayer.data.model.Song
import com.adun.musicplayer.data.model.formatDuration
import com.adun.musicplayer.playback.PlaybackState
import com.adun.musicplayer.ui.MainUiState
import com.adun.musicplayer.ui.components.AlbumArtImage
import com.adun.musicplayer.ui.components.FormatBadge
import com.adun.musicplayer.ui.components.NotificationPermissionBanner
import com.adun.musicplayer.ui.components.PermissionPromptCard
import com.adun.musicplayer.ui.components.SongListItem
import com.adun.musicplayer.ui.theme.AquaCyan
import com.adun.musicplayer.ui.theme.ElectricViolet
import com.adun.musicplayer.ui.theme.ElectricVioletDark
import com.adun.musicplayer.ui.theme.ObsidianSurface
import com.adun.musicplayer.ui.theme.ObsidianSurfaceHighest
import com.adun.musicplayer.ui.theme.ObsidianSurfaceVariant
import com.adun.musicplayer.ui.theme.SubtleBorder
import com.adun.musicplayer.ui.theme.TextMuted
import com.adun.musicplayer.ui.theme.TextPrimary
import com.adun.musicplayer.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    uiState: MainUiState,
    playbackState: PlaybackState,
    permanentlyDeniedAudio: Boolean,
    onRequestAudioPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onDismissNotificationBanner: () -> Unit,
    onRefreshLibrary: () -> Unit,
    onSelectFormatFilter: (AudioFormat?) -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onPlayAll: (List<Song>, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HomeTopHeader(
                isScanning = uiState.isScanning,
                hasAudioPermission = uiState.hasAudioPermission,
                onRefreshLibrary = onRefreshLibrary
            )
        }

        if (!uiState.hasAudioPermission) {
            item {
                PermissionPromptCard(
                    permanentlyDenied = permanentlyDeniedAudio,
                    onRequestPermission = onRequestAudioPermission,
                    onOpenSettings = onOpenSettings
                )
            }
            return@LazyColumn
        }

        if (!uiState.hasNotificationPermission && !uiState.notificationBannerDismissed) {
            item {
                NotificationPermissionBanner(
                    onEnableNotifications = onRequestNotificationPermission,
                    onDismiss = onDismissNotificationBanner
                )
            }
        }

        item {
            HeroLibraryCard(
                totalSongs = uiState.allSongs.size,
                totalAlbums = uiState.albums.size,
                totalDurationMs = uiState.totalDurationMs,
                onPlayAll = { onPlayAll(uiState.allSongs, false) },
                onShuffleAll = { onPlayAll(uiState.allSongs, true) }
            )
        }

        if (uiState.isScanning && uiState.allSongs.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = AquaCyan)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Scanning device for MP3, FLAC, WAV, and M4A tracks...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
            return@LazyColumn
        }

        if (uiState.allSongs.isEmpty()) {
            item {
                EmptyLibraryCard(onRefreshLibrary = onRefreshLibrary)
            }
            return@LazyColumn
        }

        if (uiState.recentSongs.isNotEmpty()) {
            item {
                Text(
                    text = "Recently Added",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.recentSongs, key = { "recent_${it.id}" }) { song ->
                        RecentSongCard(
                            song = song,
                            isCurrentTrack = playbackState.currentSong?.id == song.id,
                            onClick = { onPlaySong(song, uiState.recentSongs) }
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Local Tracks",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    modifier = Modifier.padding(top = 4.dp)
                )
                FormatFilterRow(
                    selectedFormat = uiState.homeFormatFilter,
                    totalCount = uiState.allSongs.size,
                    formatCounts = uiState.formatCounts,
                    onSelectFormat = onSelectFormatFilter
                )
            }
        }

        val displayedSongs = uiState.homeSongs
        if (displayedSongs.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ObsidianSurface)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No ${uiState.homeFormatFilter?.displayName.orEmpty()} files found on this device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            items(displayedSongs, key = { "home_${it.id}" }) { song ->
                val isCurrent = playbackState.currentSong?.id == song.id
                SongListItem(
                    song = song,
                    isCurrentTrack = isCurrent,
                    isPlaying = isCurrent && playbackState.isPlaying,
                    onClick = { onPlaySong(song, displayedSongs) }
                )
            }
        }
    }
}

@Composable
private fun HomeTopHeader(
    isScanning: Boolean,
    hasAudioPermission: Boolean,
    onRefreshLibrary: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(ElectricViolet, AquaCyan)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "ADUN MUSIC PLAYER",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
                Text(
                    text = "Offline Hi-Fi Audio • MP3 · FLAC · WAV · M4A",
                    style = MaterialTheme.typography.labelMedium,
                    color = AquaCyan
                )
            }
        }

        if (hasAudioPermission) {
            IconButton(
                onClick = onRefreshLibrary,
                enabled = !isScanning
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = AquaCyan
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Rescan local audio",
                        tint = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroLibraryCard(
    totalSongs: Int,
    totalAlbums: Int,
    totalDurationMs: Long,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF1F163D),
                        ObsidianSurfaceHighest,
                        Color(0xFF102532)
                    )
                )
            )
            .border(1.dp, ElectricViolet.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
            .padding(18.dp)
    ) {
        Text(
            text = "Local Collection",
            style = MaterialTheme.typography.labelMedium,
            color = AquaCyan
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (totalSongs == 0) {
                "Ready for Your Music"
            } else {
                "$totalSongs Tracks • $totalAlbums Albums"
            },
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (totalSongs > 0) {
                "Total playtime ${formatDuration(totalDurationMs)} • Pure offline playback"
            } else {
                "Supports lossless FLAC & WAV alongside MP3 and M4A"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onPlayAll,
                enabled = totalSongs > 0,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricViolet,
                    contentColor = TextPrimary
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Play All")
            }

            OutlinedButton(
                onClick = onShuffleAll,
                enabled = totalSongs > 0,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = null,
                    tint = AquaCyan,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Shuffle", color = TextPrimary)
            }
        }
    }
}

@Composable
private fun RecentSongCard(
    song: Song,
    isCurrentTrack: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(144.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianSurface)
            .border(
                width = 1.dp,
                color = if (isCurrentTrack) AquaCyan.copy(alpha = 0.7f) else SubtleBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Box {
            AlbumArtImage(
                contentUri = song.contentUri,
                albumArtUri = song.albumArtUri,
                contentDescription = song.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(122.dp),
                cornerRadius = 12.dp,
                iconSize = 34.dp,
                targetSizePx = 280
            )
            FormatBadge(
                format = song.format,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = song.title,
            style = MaterialTheme.typography.titleMedium,
            color = if (isCurrentTrack) AquaCyan else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = song.artist,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FormatFilterRow(
    selectedFormat: AudioFormat?,
    totalCount: Int,
    formatCounts: Map<AudioFormat, Int>,
    onSelectFormat: (AudioFormat?) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            FilterChip(
                selected = selectedFormat == null,
                onClick = { onSelectFormat(null) },
                label = { Text("All ($totalCount)") },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = ObsidianSurfaceVariant,
                    labelColor = TextSecondary,
                    selectedContainerColor = ElectricViolet.copy(alpha = 0.25f),
                    selectedLabelColor = TextPrimary
                )
            )
        }
        items(AudioFormat.entries) { format ->
            val count = formatCounts[format] ?: 0
            FilterChip(
                selected = selectedFormat == format,
                onClick = {
                    onSelectFormat(if (selectedFormat == format) null else format)
                },
                label = { Text("${format.displayName} ($count)") },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = ObsidianSurfaceVariant,
                    labelColor = TextSecondary,
                    selectedContainerColor = ElectricViolet.copy(alpha = 0.25f),
                    selectedLabelColor = AquaCyan
                )
            )
        }
    }
}

@Composable
private fun EmptyLibraryCard(onRefreshLibrary: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ObsidianSurface)
            .border(1.dp, SubtleBorder, RoundedCornerShape(20.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(ElectricVioletDark.copy(alpha = 0.25f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Headphones,
                contentDescription = null,
                tint = AquaCyan,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "No Local Audio Files Found",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Copy MP3, FLAC, WAV, or M4A music files onto your device storage and tap Scan Again.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted
        )
        Spacer(modifier = Modifier.height(14.dp))
        Button(
            onClick = onRefreshLibrary,
            colors = ButtonDefaults.buttonColors(
                containerColor = ElectricViolet,
                contentColor = TextPrimary
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Scan Again")
        }
    }
}
