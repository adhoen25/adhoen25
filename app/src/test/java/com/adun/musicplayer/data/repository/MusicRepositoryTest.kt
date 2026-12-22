package com.adun.musicplayer.data.repository

import com.adun.musicplayer.data.model.AudioFormat
import com.adun.musicplayer.data.model.Song
import com.adun.musicplayer.data.scanner.AudioScanner
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class MusicRepositoryTest {

    private val sampleSongs = listOf(
        song(id = 1, title = "Luv(sic)", artist = "Nujabes", album = "Modal Soul", albumId = 10, format = AudioFormat.FLAC, track = 2, inDownloads = false),
        song(id = 2, title = "Feather", artist = "Nujabes", album = "Modal Soul", albumId = 10, format = AudioFormat.MP3, track = 1, inDownloads = true),
        song(id = 3, title = "Nights", artist = "Frank Ocean", album = "Blonde", albumId = 20, format = AudioFormat.M4A, track = 8, inDownloads = false),
        song(id = 4, title = "Acoustic Test", artist = "Studio Session", album = "Masters", albumId = 30, format = AudioFormat.WAV, track = 1, inDownloads = true)
    )

    private val repository: MusicRepository = LocalMusicRepository(
        scanner = object : AudioScanner {
            override suspend fun scanAudioFiles(): List<Song> = sampleSongs
        }
    )

    @Test
    fun `scanLocalMusic returns scanner results`() = runTest {
        assertEquals(sampleSongs, repository.scanLocalMusic())
    }

    @Test
    fun `builds albums sorted with tracks ordered by track number`() {
        val albums = repository.buildAlbums(sampleSongs)
        assertEquals(3, albums.size)

        val modalSoul = albums.first { it.name == "Modal Soul" }
        assertEquals(2, modalSoul.trackCount)
        assertEquals("Feather", modalSoul.songs[0].title)
        assertEquals("Luv(sic)", modalSoul.songs[1].title)
    }

    @Test
    fun `builds artists aggregating tracks and distinct albums`() {
        val artists = repository.buildArtists(sampleSongs)
        assertEquals(3, artists.size)

        val nujabes = artists.first { it.name == "Nujabes" }
        assertEquals(2, nujabes.trackCount)
        assertEquals(1, nujabes.albumCount)
    }

    @Test
    fun `filters downloaded songs and searches by metadata and format`() {
        val downloads = repository.filterDownloads(sampleSongs)
        assertEquals(listOf(2L, 4L), downloads.map { it.id })

        val nujabesFlac = repository.searchSongs(sampleSongs, query = "nujabes", formatFilter = AudioFormat.FLAC)
        assertEquals(listOf(1L), nujabesFlac.map { it.id })

        val byAlbum = repository.searchSongs(sampleSongs, query = "blonde", formatFilter = null)
        assertEquals(listOf(3L), byAlbum.map { it.id })

        val byFormatText = repository.searchSongs(sampleSongs, query = "wav", formatFilter = null)
        assertEquals(listOf(4L), byFormatText.map { it.id })
    }

    private fun song(
        id: Long,
        title: String,
        artist: String,
        album: String,
        albumId: Long,
        format: AudioFormat,
        track: Int,
        inDownloads: Boolean
    ) = Song(
        id = id,
        title = title,
        artist = artist,
        album = album,
        albumId = albumId,
        durationMs = 200_000L,
        format = format,
        contentUri = "content://media/external/audio/media/$id",
        albumArtUri = null,
        sizeBytes = 4_000_000L,
        dateAddedSeconds = 1_700_000_000L + id,
        trackNumber = track,
        displayName = "$title.${format.displayName.lowercase()}",
        folderName = if (inDownloads) "Download" else "Music",
        isInDownloads = inDownloads
    )
}
