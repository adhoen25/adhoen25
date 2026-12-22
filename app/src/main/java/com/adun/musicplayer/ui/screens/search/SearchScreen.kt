package com.adun.musicplayer.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.adun.musicplayer.data.model.AudioFormat
import com.adun.musicplayer.data.model.Song
import com.adun.musicplayer.playback.PlaybackState
import com.adun.musicplayer.ui.MainUiState
import com.adun.musicplayer.ui.components.PermissionPromptCard
import com.adun.musicplayer.ui.components.SongListItem
import com.adun.musicplayer.ui.theme.AquaCyan
import com.adun.musicplayer.ui.theme.ElectricViolet
import com.adun.musicplayer.ui.theme.ObsidianSurface
import com.adun.musicplayer.ui.theme.ObsidianSurfaceVariant
import com.adun.musicplayer.ui.theme.SubtleBorder
import com.adun.musicplayer.ui.theme.TextMuted
import com.adun.musicplayer.ui.theme.TextPrimary
import com.adun.musicplayer.ui.theme.TextSecondary

@Composable
fun SearchScreen(
    uiState: MainUiState,
    results: List<Song>,
    playbackState: PlaybackState,
    permanentlyDeniedAudio: Boolean,
    onRequestAudioPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onQueryChanged: (String) -> Unit,
    onSelectFormatFilter: (AudioFormat?) -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Search",
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary
        )
        Text(
            text = "Find local tracks by title, artist, album, or format",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (!uiState.hasAudioPermission) {
            PermissionPromptCard(
                permanentlyDenied = permanentlyDeniedAudio,
                onRequestPermission = onRequestAudioPermission,
                onOpenSettings = onOpenSettings
            )
            return
        }

        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onQueryChanged,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    text = "Search songs, artists, albums...",
                    color = TextMuted
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = AquaCyan
                )
            },
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onQueryChanged("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = TextSecondary
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = ObsidianSurfaceVariant,
                unfocusedContainerColor = ObsidianSurface,
                focusedBorderColor = ElectricViolet,
                unfocusedBorderColor = SubtleBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = AquaCyan
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = uiState.searchFormatFilter == null,
                    onClick = { onSelectFormatFilter(null) },
                    label = { Text("All Formats") },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = ObsidianSurfaceVariant,
                        labelColor = TextSecondary,
                        selectedContainerColor = ElectricViolet.copy(alpha = 0.25f),
                        selectedLabelColor = TextPrimary
                    )
                )
            }
            items(AudioFormat.entries) { format ->
                FilterChip(
                    selected = uiState.searchFormatFilter == format,
                    onClick = {
                        onSelectFormatFilter(
                            if (uiState.searchFormatFilter == format) null else format
                        )
                    },
                    label = { Text(format.displayName) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = ObsidianSurfaceVariant,
                        labelColor = TextSecondary,
                        selectedContainerColor = ElectricViolet.copy(alpha = 0.25f),
                        selectedLabelColor = AquaCyan
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "${results.size} ${if (results.size == 1) "match" else "matches"}",
            style = MaterialTheme.typography.labelMedium,
            color = TextMuted
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (results.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, SubtleBorder, RoundedCornerShape(18.dp))
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (uiState.allSongs.isEmpty()) {
                            "No local audio files available to search."
                        } else {
                            "No tracks match \"${uiState.searchQuery.ifBlank { uiState.searchFormatFilter?.displayName.orEmpty() }}\""
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(results, key = { "search_${it.id}" }) { song ->
                    val isCurrent = playbackState.currentSong?.id == song.id
                    SongListItem(
                        song = song,
                        isCurrentTrack = isCurrent,
                        isPlaying = isCurrent && playbackState.isPlaying,
                        onClick = { onPlaySong(song, results) }
                    )
                }
            }
        }
    }
}
