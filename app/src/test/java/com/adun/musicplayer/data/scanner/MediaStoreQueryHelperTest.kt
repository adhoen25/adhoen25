package com.adun.musicplayer.data.scanner

import com.adun.musicplayer.data.model.formatDuration
import com.adun.musicplayer.data.model.formatFileSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaStoreQueryHelperTest {

    @Test
    fun `normalizes missing or unknown metadata cleanly`() {
        assertEquals("Midnight Riff", MediaStoreQueryHelper.normalizeTitle("  Midnight Riff ", "file.mp3"))
        assertEquals("my_demo", MediaStoreQueryHelper.normalizeTitle("<unknown>", "my_demo.flac"))
        assertEquals("Untitled Track", MediaStoreQueryHelper.normalizeTitle("", null))

        assertEquals("Unknown Artist", MediaStoreQueryHelper.normalizeArtist("<unknown>"))
        assertEquals("Unknown Artist", MediaStoreQueryHelper.normalizeArtist("   "))
        assertEquals("Nujabes", MediaStoreQueryHelper.normalizeArtist("Nujabes"))

        assertEquals("Unknown Album", MediaStoreQueryHelper.normalizeAlbum(null))
        assertEquals("Modal Soul", MediaStoreQueryHelper.normalizeAlbum("Modal Soul"))
    }

    @Test
    fun `decodes track numbers stripping disc offset`() {
        assertEquals(0, MediaStoreQueryHelper.decodeTrackNumber(0))
        assertEquals(4, MediaStoreQueryHelper.decodeTrackNumber(4))
        assertEquals(4, MediaStoreQueryHelper.decodeTrackNumber(1004))
        assertEquals(12, MediaStoreQueryHelper.decodeTrackNumber(2012))
    }

    @Test
    fun `detects downloads directory across scoped and legacy storage paths`() {
        assertTrue(MediaStoreQueryHelper.isDownloadPath("Download/", null))
        assertTrue(MediaStoreQueryHelper.isDownloadPath("Download/HiRes/", null))
        assertTrue(MediaStoreQueryHelper.isDownloadPath("Downloads", null))
        assertTrue(MediaStoreQueryHelper.isDownloadPath(null, "/storage/emulated/0/Download/album.flac"))

        assertFalse(MediaStoreQueryHelper.isDownloadPath("Music/Jazz/", null))
        assertFalse(MediaStoreQueryHelper.isDownloadPath(null, "/storage/emulated/0/Music/track.mp3"))
    }

    @Test
    fun `filters zero-byte entries and non-music system tones`() {
        assertFalse(
            MediaStoreQueryHelper.shouldIncludeAudioEntry(
                isMusic = true,
                isNotificationOrAlarmOrRingtone = false,
                isInDownloads = false,
                durationMs = 120_000L,
                sizeBytes = 0L
            )
        )
        assertFalse(
            MediaStoreQueryHelper.shouldIncludeAudioEntry(
                isMusic = false,
                isNotificationOrAlarmOrRingtone = true,
                isInDownloads = false,
                durationMs = 2_000L,
                sizeBytes = 100_000L
            )
        )
        assertTrue(
            MediaStoreQueryHelper.shouldIncludeAudioEntry(
                isMusic = false,
                isNotificationOrAlarmOrRingtone = false,
                isInDownloads = true,
                durationMs = 180_000L,
                sizeBytes = 5_000_000L
            )
        )
    }

    @Test
    fun `formats durations and file sizes accurately`() {
        assertEquals("0:00", formatDuration(0L))
        assertEquals("3:05", formatDuration(185_000L))
        assertEquals("1:02:09", formatDuration(3_729_000L))

        assertEquals("0 B", formatFileSize(0L))
        assertEquals("512 KB", formatFileSize(512 * 1024L))
        assertEquals("2.5 MB", formatFileSize((2.5 * 1024 * 1024).toLong()))
    }
}
