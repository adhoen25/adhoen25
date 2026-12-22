package com.adun.musicplayer.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioFormatTest {

    @Test
    fun `resolves supported formats from file extension`() {
        assertEquals(AudioFormat.MP3, AudioFormat.fromMetadata("track.mp3", null, null))
        assertEquals(AudioFormat.FLAC, AudioFormat.fromMetadata("MASTER.FLAC", null, null))
        assertEquals(AudioFormat.WAV, AudioFormat.fromMetadata("studio_mix.wav", null, "application/octet-stream"))
        assertEquals(AudioFormat.M4A, AudioFormat.fromMetadata(null, "/storage/emulated/0/Music/song.m4a", null))
    }

    @Test
    fun `rejects unsupported extensions even with generic or similar mime`() {
        assertNull(AudioFormat.fromMetadata("voice.ogg", null, "audio/ogg"))
        assertNull(AudioFormat.fromMetadata("video.mp4", null, "audio/mp4"))
        assertNull(AudioFormat.fromMetadata("clip.opus", null, "audio/opus"))
        assertNull(AudioFormat.fromMetadata("note.txt", null, "text/plain"))
    }

    @Test
    fun `falls back to mime type when extension is absent`() {
        assertEquals(AudioFormat.MP3, AudioFormat.fromMetadata("track", null, "audio/mpeg"))
        assertEquals(AudioFormat.FLAC, AudioFormat.fromMetadata("track", null, "audio/x-flac"))
        assertEquals(AudioFormat.WAV, AudioFormat.fromMetadata("track", null, "audio/x-wav"))
        assertEquals(AudioFormat.M4A, AudioFormat.fromMetadata("track", null, "audio/x-m4a"))
    }

    @Test
    fun `identifies lossless formats accurately`() {
        assertTrue(AudioFormat.FLAC.isLossless)
        assertTrue(AudioFormat.WAV.isLossless)
        assertFalse(AudioFormat.MP3.isLossless)
        assertFalse(AudioFormat.M4A.isLossless)
    }
}
