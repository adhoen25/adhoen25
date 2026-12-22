package com.adun.musicplayer.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.adun.musicplayer.data.model.Album
import com.adun.musicplayer.data.model.Artist
import com.adun.musicplayer.data.model.AudioFormat
import com.adun.musicplayer.data.model.Song
import com.adun.musicplayer.data.repository.MusicRepository
import com.adun.musicplayer.playback.AudioPlaybackController
import com.adun.musicplayer.playback.PlaybackState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LibraryTab(val label: String) {
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists")
}

enum class LibrarySortOption(val label: String) {
    TITLE("Title (A-Z)"),
    ARTIST("Artist"),
    ALBUM("Album"),
    DURATION("Duration"),
    DATE_ADDED("Recently Added")
}

data class MainUiState(
    val hasAudioPermission: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val isScanning: Boolean = false,
    val hasScannedOnce: Boolean = false,
    val allSongs: List<Song> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val downloadedSongs: List<Song> = emptyList(),
    val homeFormatFilter: AudioFormat? = null,
    val searchQuery: String = "",
    val searchFormatFilter: AudioFormat? = null,
    val selectedLibraryTab: LibraryTab = LibraryTab.SONGS,
    val librarySortOption: LibrarySortOption = LibrarySortOption.TITLE,
    val selectedAlbum: Album? = null,
    val selectedArtist: Artist? = null,
    val notificationBannerDismissed: Boolean = false,
    val scanError: String? = null
) {
    val homeSongs: List<Song>
        get() = if (homeFormatFilter == null) {
            allSongs
        } else {
            allSongs.filter { it.format == homeFormatFilter }
        }

    val recentSongs: List<Song>
        get() = allSongs
            .sortedByDescending { it.dateAddedSeconds }
            .take(10)

    val sortedLibrarySongs: List<Song>
        get() = when (librarySortOption) {
            LibrarySortOption.TITLE -> allSongs.sortedBy { it.title.lowercase() }
            LibrarySortOption.ARTIST -> allSongs.sortedWith(
                compareBy<Song> { it.artist.lowercase() }.thenBy { it.title.lowercase() }
            )
            LibrarySortOption.ALBUM -> allSongs.sortedWith(
                compareBy<Song> { it.album.lowercase() }
                    .thenBy { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
                    .thenBy { it.title.lowercase() }
            )
            LibrarySortOption.DURATION -> allSongs.sortedByDescending { it.durationMs }
            LibrarySortOption.DATE_ADDED -> allSongs.sortedByDescending { it.dateAddedSeconds }
        }

    val totalDurationMs: Long
        get() = allSongs.sumOf { it.durationMs }

    val formatCounts: Map<AudioFormat, Int>
        get() = AudioFormat.entries.associateWith { format ->
            allSongs.count { it.format == format }
        }
}

class MainViewModel(
    private val repository: MusicRepository,
    private val playbackController: AudioPlaybackController
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    val playbackState: StateFlow<PlaybackState> = playbackController.playbackState

    init {
        playbackController.connect()
    }

    fun onPermissionStateChanged(audioGranted: Boolean, notificationGranted: Boolean) {
        val previouslyGranted = _uiState.value.hasAudioPermission
        _uiState.update {
            it.copy(
                hasAudioPermission = audioGranted,
                hasNotificationPermission = notificationGranted
            )
        }
        if (audioGranted && (!previouslyGranted || !_uiState.value.hasScannedOnce)) {
            refreshLibrary()
        } else if (!audioGranted) {
            _uiState.update {
                it.copy(
                    allSongs = emptyList(),
                    albums = emptyList(),
                    artists = emptyList(),
                    downloadedSongs = emptyList(),
                    selectedAlbum = null,
                    selectedArtist = null
                )
            }
        }
    }

    fun refreshLibrary() {
        if (!_uiState.value.hasAudioPermission || _uiState.value.isScanning) return

        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true, scanError = null) }
            runCatching {
                val songs = repository.scanLocalMusic()
                val albums = repository.buildAlbums(songs)
                val artists = repository.buildArtists(songs)
                val downloads = repository.filterDownloads(songs)
                Triple(songs, albums to artists, downloads)
            }.onSuccess { (songs, albumArtist, downloads) ->
                val (albums, artists) = albumArtist
                playbackController.updateKnownSongs(songs)
                _uiState.update { current ->
                    val updatedAlbum = current.selectedAlbum?.let { prev ->
                        albums.firstOrNull { it.id == prev.id }
                    }
                    val updatedArtist = current.selectedArtist?.let { prev ->
                        artists.firstOrNull { it.name.equals(prev.name, ignoreCase = true) }
                    }
                    current.copy(
                        isScanning = false,
                        hasScannedOnce = true,
                        allSongs = songs,
                        albums = albums,
                        artists = artists,
                        downloadedSongs = downloads,
                        selectedAlbum = updatedAlbum,
                        selectedArtist = updatedArtist
                    )
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isScanning = false,
                        hasScannedOnce = true,
                        scanError = throwable.localizedMessage ?: "Failed to scan local audio files"
                    )
                }
            }
        }
    }

    fun filteredSearchSongs(): List<Song> {
        val state = _uiState.value
        return repository.searchSongs(
            songs = state.allSongs,
            query = state.searchQuery,
            formatFilter = state.searchFormatFilter
        )
    }

    fun onHomeFormatSelected(format: AudioFormat?) {
        _uiState.update { it.copy(homeFormatFilter = format) }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onSearchFormatSelected(format: AudioFormat?) {
        _uiState.update { it.copy(searchFormatFilter = format) }
    }

    fun onLibraryTabSelected(tab: LibraryTab) {
        _uiState.update { it.copy(selectedLibraryTab = tab) }
    }

    fun onLibrarySortSelected(option: LibrarySortOption) {
        _uiState.update { it.copy(librarySortOption = option) }
    }

    fun openAlbum(album: Album?) {
        _uiState.update { it.copy(selectedAlbum = album) }
    }

    fun openArtist(artist: Artist?) {
        _uiState.update { it.copy(selectedArtist = artist) }
    }

    fun dismissNotificationBanner() {
        _uiState.update { it.copy(notificationBannerDismissed = true) }
    }

    fun playSong(song: Song, queue: List<Song>) {
        val effectiveQueue = if (queue.isNotEmpty()) queue else listOf(song)
        val index = effectiveQueue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        playbackController.playQueue(effectiveQueue, startIndex = index, enableShuffle = false)
    }

    fun playAll(songs: List<Song>, shuffle: Boolean = false) {
        if (songs.isEmpty()) return
        playbackController.playQueue(songs, startIndex = 0, enableShuffle = shuffle)
    }

    fun playQueueIndex(index: Int) {
        playbackController.playQueueIndex(index)
    }

    fun togglePlayPause() {
        playbackController.togglePlayPause()
    }

    fun seekTo(positionMs: Long) {
        playbackController.seekTo(positionMs)
    }

    fun skipNext() {
        playbackController.skipNext()
    }

    fun skipPrevious() {
        playbackController.skipPrevious()
    }

    fun toggleShuffle() {
        playbackController.toggleShuffle()
    }

    fun cycleRepeatMode() {
        playbackController.cycleRepeatMode()
    }

    fun clearPlaybackError() {
        playbackController.clearError()
    }

    class Factory(
        private val repository: MusicRepository,
        private val playbackController: AudioPlaybackController
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
                return MainViewModel(repository, playbackController) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
