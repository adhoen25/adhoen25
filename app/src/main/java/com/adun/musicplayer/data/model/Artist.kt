package com.adun.musicplayer.data.model

data class Artist(
    val name: String,
    val songs: List<Song>,
    val albumCount: Int
) {
    val trackCount: Int get() = songs.size
    val totalDurationMs: Long get() = songs.sumOf { it.durationMs }
    val representativeArtUri: String? get() = songs.firstNotNullOfOrNull { it.albumArtUri }
    val representativeSongUri: String? get() = songs.firstOrNull()?.contentUri
}
