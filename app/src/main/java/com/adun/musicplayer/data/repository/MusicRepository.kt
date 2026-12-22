package com.adun.musicplayer.data.repository

import com.adun.musicplayer.data.model.Album
import com.adun.musicplayer.data.model.Artist
import com.adun.musicplayer.data.model.AudioFormat
import com.adun.musicplayer.data.model.Song
import com.adun.musicplayer.data.scanner.AudioScanner

interface MusicRepository {
    suspend fun scanLocalMusic(): List<Song>
    fun buildAlbums(songs: List<Song>): List<Album>
    fun buildArtists(songs: List<Song>): List<Artist>
    fun filterDownloads(songs: List<Song>): List<Song>
    fun searchSongs(songs: List<Song>, query: String, formatFilter: AudioFormat? = null): List<Song>
}

class LocalMusicRepository(
    private val scanner: AudioScanner
) : MusicRepository {

    override suspend fun scanLocalMusic(): List<Song> = scanner.scanAudioFiles()

    override fun buildAlbums(songs: List<Song>): List<Album> {
        return songs
            .groupBy { song ->
                if (song.albumId > 0L) song.albumId else song.album.lowercase().hashCode().toLong()
            }
            .map { (albumKey, albumSongs) ->
                val sorted = albumSongs.sortedWith(
                    compareBy<Song> { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
                        .thenBy { it.title.lowercase() }
                )
                val first = sorted.first()
                Album(
                    id = albumKey,
                    name = first.album,
                    artist = first.artist,
                    albumArtUri = sorted.firstNotNullOfOrNull { it.albumArtUri },
                    songs = sorted
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    override fun buildArtists(songs: List<Song>): List<Artist> {
        return songs
            .groupBy { it.artist }
            .map { (artistName, artistSongs) ->
                val sorted = artistSongs.sortedBy { it.title.lowercase() }
                val albumCount = artistSongs.map { it.album.lowercase() }.distinct().size
                Artist(
                    name = artistName,
                    songs = sorted,
                    albumCount = albumCount
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    override fun filterDownloads(songs: List<Song>): List<Song> {
        return songs.filter { it.isInDownloads }
    }

    override fun searchSongs(
        songs: List<Song>,
        query: String,
        formatFilter: AudioFormat?
    ): List<Song> {
        val trimmedQuery = query.trim().lowercase()
        return songs.filter { song ->
            val matchesFormat = formatFilter == null || song.format == formatFilter
            val matchesQuery = trimmedQuery.isEmpty() ||
                song.title.lowercase().contains(trimmedQuery) ||
                song.artist.lowercase().contains(trimmedQuery) ||
                song.album.lowercase().contains(trimmedQuery) ||
                song.format.displayName.lowercase().contains(trimmedQuery)
            matchesFormat && matchesQuery
        }
    }
}
