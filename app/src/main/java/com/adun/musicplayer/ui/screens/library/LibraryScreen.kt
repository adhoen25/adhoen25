package com.adun.musicplayer.ui.screens.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.adun.musicplayer.data.model.Album
import com.adun.musicplayer.data.model.Artist
import com.adun.musicplayer.data.model.Song
import com.adun.musicplayer.data.model.formatDuration
import com.adun.musicplayer.playback.PlaybackState
import com.adun.musicplayer.ui.LibrarySortOption
import com.adun.musicplayer.ui.LibraryTab
import com.adun.musicplayer.ui.MainUiState
import com.adun.musicplayer.ui.components.AlbumArtImage
import com.adun.musicplayer.ui.components.PermissionPromptCard
import com.adun.musicplayer.ui.components.SongListItem
import com.adun.musicplayer.ui.theme.AquaCyan
import com.adun.musicplayer.ui.theme.ElectricViolet
import com.adun.musicplayer.ui.theme.ObsidianSurface
import com.adun.musicplayer.ui.theme.ObsidianSurfaceHighest
import com.adun.musicplayer.ui.theme.ObsidianSurfaceVariant
import com.adun.musicplayer.ui.theme.SubtleBorder
import com.adun.musicplayer.ui.theme.TextMuted
import com.adun.musicplayer.ui.theme.TextPrimary
import com.adun.musicplayer.ui.theme.TextSecondary

@Composable
fun LibraryScreen(
    uiState: MainUiState,
    playbackState: PlaybackState,
    permanentlyDeniedAudio: Boolean,
    onRequestAudioPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectTab: (LibraryTab) -> Unit,
    onSelectSort: (LibrarySortOption) -> Unit,
    onOpenAlbum: (Album?) -> Unit,
    onOpenArtist: (Artist?) -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onPlayAll: (List<Song>, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedAlbum = uiState.selectedAlbum
    val selectedArtist = uiState.selectedArtist

    BackHandler(enabled = selectedAlbum != null || selectedArtist != null) {
        when {
            selectedAlbum != null -> onOpenAlbum(null)
            selectedArtist != null -> onOpenArtist(null)
        }
    }

    if (selectedAlbum != null) {
        AlbumDetailView(
            album = selectedAlbum,
            playbackState = playbackState,
            onBack = { onOpenAlbum(null) },
            onPlaySong = { song -> onPlaySong(song, selectedAlbum.songs) },
            onPlayAll = { shuffle -> onPlayAll(selectedAlbum.songs, shuffle) },
            modifier = modifier
        )
        return
    }

    if (selectedArtist != null) {
        ArtistDetailView(
            artist = selectedArtist,
            playbackState = playbackState,
            onBack = { onOpenArtist(null) },
            onPlaySong = { song -> onPlaySong(song, selectedArtist.songs) },
            onPlayAll = { shuffle -> onPlayAll(selectedArtist.songs, shuffle) },
            modifier = modifier
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Library",
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary
        )
        Text(
            text = "${uiState.allSongs.size} songs • ${uiState.albums.size} albums • ${uiState.artists.size} artists",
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LibraryTab.entries.forEach { tab ->
                FilterChip(
                    selected = uiState.selectedLibraryTab == tab,
                    onClick = { onSelectTab(tab) },
                    label = { Text(tab.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = ObsidianSurfaceVariant,
                        labelColor = TextSecondary,
                        selectedContainerColor = ElectricViolet.copy(alpha = 0.28f),
                        selectedLabelColor = TextPrimary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (uiState.selectedLibraryTab) {
            LibraryTab.SONGS -> SongsTabContent(
                songs = uiState.sortedLibrarySongs,
                sortOption = uiState.librarySortOption,
                playbackState = playbackState,
                onSelectSort = onSelectSort,
                onPlaySong = onPlaySong
            )
            LibraryTab.ALBUMS -> AlbumsTabContent(
                albums = uiState.albums,
                onOpenAlbum = onOpenAlbum
            )
            LibraryTab.ARTISTS -> ArtistsTabContent(
                artists = uiState.artists,
                onOpenArtist = onOpenArtist
            )
        }
    }
}

@Composable
private fun SongsTabContent(
    songs: List<Song>,
    sortOption: LibrarySortOption,
    playbackState: PlaybackState,
    onSelectSort: (LibrarySortOption) -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${songs.size} tracks",
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted
            )

            Box {
                TextButton(onClick = { sortMenuExpanded = true }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                        contentDescription = null,
                        tint = AquaCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = sortOption.label,
                        color = AquaCyan
                    )
                }

                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { sortMenuExpanded = false },
                    modifier = Modifier.background(ObsidianSurfaceHighest)
                ) {
                    LibrarySortOption.entries.forEach { option ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = option.label,
                                    color = if (option == sortOption) AquaCyan else TextPrimary
                                )
                            },
                            onClick = {
                                sortMenuExpanded = false
                                onSelectSort(option)
                            }
                        )
                    }
                }
            }
        }

        if (songs.isEmpty()) {
            LibraryEmptyPlaceholder("No local audio tracks found yet.")
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(songs, key = { "lib_song_${it.id}" }) { song ->
                    val isCurrent = playbackState.currentSong?.id == song.id
                    SongListItem(
                        song = song,
                        isCurrentTrack = isCurrent,
                        isPlaying = isCurrent && playbackState.isPlaying,
                        onClick = { onPlaySong(song, songs) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AlbumsTabContent(
    albums: List<Album>,
    onOpenAlbum: (Album) -> Unit
) {
    if (albums.isEmpty()) {
        LibraryEmptyPlaceholder("No albums indexed yet.")
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(albums, key = { "album_${it.id}_${it.name}" }) { album ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, SubtleBorder, RoundedCornerShape(16.dp))
                    .clickable { onOpenAlbum(album) }
                    .padding(10.dp)
            ) {
                AlbumArtImage(
                    contentUri = album.songs.firstOrNull()?.contentUri,
                    albumArtUri = album.albumArtUri,
                    contentDescription = album.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f),
                    cornerRadius = 12.dp,
                    iconSize = 36.dp,
                    targetSizePx = 300
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = album.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = album.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${album.trackCount} ${if (album.trackCount == 1) "track" else "tracks"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted
                )
            }
        }
    }
}

@Composable
private fun ArtistsTabContent(
    artists: List<Artist>,
    onOpenArtist: (Artist) -> Unit
) {
    if (artists.isEmpty()) {
        LibraryEmptyPlaceholder("No artists indexed yet.")
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(artists, key = { "artist_${it.name}" }) { artist ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, SubtleBorder, RoundedCornerShape(16.dp))
                    .clickable { onOpenArtist(artist) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AlbumArtImage(
                    contentUri = artist.representativeSongUri,
                    albumArtUri = artist.representativeArtUri,
                    contentDescription = artist.name,
                    modifier = Modifier.size(52.dp),
                    cornerRadius = 26.dp,
                    iconSize = 24.dp,
                    targetSizePx = 192
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = artist.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${artist.albumCount} ${if (artist.albumCount == 1) "album" else "albums"} • ${artist.trackCount} ${if (artist.trackCount == 1) "song" else "songs"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = TextMuted
                )
            }
        }
    }
}

@Composable
private fun AlbumDetailView(
    album: Album,
    playbackState: PlaybackState,
    onBack: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onPlayAll: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    CollectionDetailView(
        title = album.name,
        subtitle = "${album.artist} • ${album.trackCount} tracks • ${formatDuration(album.totalDurationMs)}",
        contentUri = album.songs.firstOrNull()?.contentUri,
        albumArtUri = album.albumArtUri,
        songs = album.songs,
        showTrackNumbers = true,
        playbackState = playbackState,
        onBack = onBack,
        onPlaySong = onPlaySong,
        onPlayAll = onPlayAll,
        modifier = modifier
    )
}

@Composable
private fun ArtistDetailView(
    artist: Artist,
    playbackState: PlaybackState,
    onBack: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onPlayAll: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    CollectionDetailView(
        title = artist.name,
        subtitle = "${artist.albumCount} albums • ${artist.trackCount} tracks • ${formatDuration(artist.totalDurationMs)}",
        contentUri = artist.representativeSongUri,
        albumArtUri = artist.representativeArtUri,
        songs = artist.songs,
        showTrackNumbers = false,
        playbackState = playbackState,
        onBack = onBack,
        onPlaySong = onPlaySong,
        onPlayAll = onPlayAll,
        modifier = modifier
    )
}

@Composable
private fun CollectionDetailView(
    title: String,
    subtitle: String,
    contentUri: String?,
    albumArtUri: String?,
    songs: List<Song>,
    showTrackNumbers: Boolean,
    playbackState: PlaybackState,
    onBack: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onPlayAll: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }
                Text(
                    text = if (showTrackNumbers) "Album" else "Artist",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextSecondary
                )
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, SubtleBorder, RoundedCornerShape(20.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AlbumArtImage(
                    contentUri = contentUri,
                    albumArtUri = albumArtUri,
                    contentDescription = title,
                    modifier = Modifier.size(160.dp),
                    cornerRadius = 18.dp,
                    iconSize = 48.dp,
                    targetSizePx = 420
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onPlayAll(false) },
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
                        onClick = { onPlayAll(true) },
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

        items(songs, key = { "detail_${it.id}" }) { song ->
            val isCurrent = playbackState.currentSong?.id == song.id
            SongListItem(
                song = song,
                isCurrentTrack = isCurrent,
                isPlaying = isCurrent && playbackState.isPlaying,
                trackPrefix = if (showTrackNumbers && song.trackNumber > 0) song.trackNumber.toString() else null,
                onClick = { onPlaySong(song) }
            )
        }
    }
}

@Composable
private fun LibraryEmptyPlaceholder(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(ObsidianSurface)
            .border(1.dp, SubtleBorder, RoundedCornerShape(18.dp))
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.Album,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}
