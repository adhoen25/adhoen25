package com.adun.musicplayer.ui

import com.adun.musicplayer.data.model.Album
import com.adun.musicplayer.data.model.Artist
import com.adun.musicplayer.data.model.AudioFormat
import com.adun.musicplayer.data.model.Song
import com.adun.musicplayer.data.repository.MusicRepository
import com.adun.musicplayer.playback.AudioPlaybackController
import com.adun.musicplayer.playback.PlaybackState
import com.adun.musicplayer.playback.RepeatMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val testSongs = listOf(
        Song(
            id = 1L,
            title = "Beta Track",
            artist = "Artist B",
            album = "Album One",
            albumId = 100L,
            durationMs = 180_000L,
            format = AudioFormat.MP3,
            contentUri = "content://audio/1",
            albumArtUri = null,
            sizeBytes = 3_000_000L,
            dateAddedSeconds = 100L,
            trackNumber = 1,
            displayName = "beta.mp3",
            folderName = "Music",
            isInDownloads = false
        ),
        Song(
            id = 2L,
            title = "Alpha Lossless",
            artist = "Artist A",
            album = "Album Two",
            albumId = 200L,
            durationMs = 240_000L,
            format = AudioFormat.FLAC,
            contentUri = "content://audio/2",
            albumArtUri = null,
            sizeBytes = 24_000_000L,
            dateAddedSeconds = 200L,
            trackNumber = 1,
            displayName = "alpha.flac",
            folderName = "Download",
            isInDownloads = true
        )
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `granting permission scans songs and populates library and downloads`() = runTest {
        val repo = FakeMusicRepository(testSongs)
        val controller = FakePlaybackController()
        val viewModel = MainViewModel(repo, controller)

        assertTrue(controller.connected)
        viewModel.onPermissionStateChanged(audioGranted = true, notificationGranted = true)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.hasAudioPermission)
        assertEquals(2, state.allSongs.size)
        assertEquals(1, state.downloadedSongs.size)
        assertEquals(2, state.albums.size)
        assertEquals(2, state.artists.size)
        assertEquals(1, state.formatCounts[AudioFormat.FLAC])
        assertEquals(1, state.formatCounts[AudioFormat.MP3])
    }

    @Test
    fun `revoking permission clears library state`() = runTest {
        val viewModel = MainViewModel(FakeMusicRepository(testSongs), FakePlaybackController())
        viewModel.onPermissionStateChanged(audioGranted = true, notificationGranted = true)
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.allSongs.size)

        viewModel.onPermissionStateChanged(audioGranted = false, notificationGranted = true)
        assertTrue(viewModel.uiState.value.allSongs.isEmpty())
    }

    @Test
    fun `playback actions delegate cleanly to playback controller`() = runTest {
        val controller = FakePlaybackController()
        val viewModel = MainViewModel(FakeMusicRepository(testSongs), controller)
        viewModel.onPermissionStateChanged(audioGranted = true, notificationGranted = true)
        advanceUntilIdle()

        viewModel.playSong(testSongs[1], testSongs)
        assertEquals(testSongs[1], viewModel.playbackState.value.currentSong)
        assertTrue(viewModel.playbackState.value.isPlaying)

        viewModel.togglePlayPause()
        assertFalse(viewModel.playbackState.value.isPlaying)

        viewModel.seekTo(45_000L)
        assertEquals(45_000L, viewModel.playbackState.value.currentPositionMs)

        viewModel.toggleShuffle()
        assertTrue(viewModel.playbackState.value.shuffleEnabled)

        viewModel.cycleRepeatMode()
        assertEquals(RepeatMode.ALL, viewModel.playbackState.value.repeatMode)
    }

    @Test
    fun `format filter and sorting update derived song lists`() = runTest {
        val viewModel = MainViewModel(FakeMusicRepository(testSongs), FakePlaybackController())
        viewModel.onPermissionStateChanged(audioGranted = true, notificationGranted = true)
        advanceUntilIdle()

        viewModel.onHomeFormatSelected(AudioFormat.FLAC)
        assertEquals(listOf(2L), viewModel.uiState.value.homeSongs.map { it.id })

        viewModel.onLibrarySortSelected(LibrarySortOption.TITLE)
        assertEquals(listOf("Alpha Lossless", "Beta Track"), viewModel.uiState.value.sortedLibrarySongs.map { it.title })

        viewModel.onLibrarySortSelected(LibrarySortOption.DURATION)
        assertEquals(listOf(2L, 1L), viewModel.uiState.value.sortedLibrarySongs.map { it.id })
    }
}

private class FakeMusicRepository(
    private val songs: List<Song>
) : MusicRepository {
    override suspend fun scanLocalMusic(): List<Song> = songs

    override fun buildAlbums(songs: List<Song>): List<Album> =
        songs.groupBy { it.albumId }.map { (id, list) ->
            Album(id, list.first().album, list.first().artist, null, list)
        }

    override fun buildArtists(songs: List<Song>): List<Artist> =
        songs.groupBy { it.artist }.map { (name, list) ->
            Artist(name, list, list.map { it.album }.distinct().size)
        }

    override fun filterDownloads(songs: List<Song>): List<Song> = songs.filter { it.isInDownloads }

    override fun searchSongs(songs: List<Song>, query: String, formatFilter: AudioFormat?): List<Song> =
        songs.filter {
            (formatFilter == null || it.format == formatFilter) &&
                (query.isBlank() || it.title.contains(query, ignoreCase = true))
        }
}

private class FakePlaybackController : AudioPlaybackController {
    var connected = false
    private val _state = MutableStateFlow(PlaybackState())
    override val playbackState: StateFlow<PlaybackState> = _state.asStateFlow()

    override fun connect() {
        connected = true
    }

    override fun updateKnownSongs(songs: List<Song>) = Unit

    override fun playQueue(songs: List<Song>, startIndex: Int, enableShuffle: Boolean) {
        val safeIdx = startIndex.coerceIn(0, songs.lastIndex)
        _state.update {
            it.copy(
                queue = songs,
                currentIndex = safeIdx,
                currentSong = songs[safeIdx],
                isPlaying = true,
                shuffleEnabled = enableShuffle,
                durationMs = songs[safeIdx].durationMs
            )
        }
    }

    override fun playQueueIndex(index: Int) {
        val queue = _state.value.queue
        if (index in queue.indices) {
            _state.update { it.copy(currentIndex = index, currentSong = queue[index], isPlaying = true) }
        }
    }

    override fun togglePlayPause() {
        _state.update { it.copy(isPlaying = !it.isPlaying) }
    }

    override fun seekTo(positionMs: Long) {
        _state.update { it.copy(currentPositionMs = positionMs) }
    }

    override fun skipNext() {
        val next = (_state.value.currentIndex + 1).coerceAtMost(_state.value.queue.lastIndex)
        playQueueIndex(next)
    }

    override fun skipPrevious() {
        val prev = (_state.value.currentIndex - 1).coerceAtLeast(0)
        playQueueIndex(prev)
    }

    override fun toggleShuffle() {
        _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    override fun cycleRepeatMode() {
        _state.update { it.copy(repeatMode = it.repeatMode.next()) }
    }

    override fun clearError() {
        _state.update { it.copy(playbackError = null) }
    }

    override fun release() = Unit
}
