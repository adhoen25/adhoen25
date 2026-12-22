package com.adun.musicplayer.data.scanner

import android.content.ContentResolver
import android.content.ContentUris
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.adun.musicplayer.data.model.AudioFormat
import com.adun.musicplayer.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface AudioScanner {
    suspend fun scanAudioFiles(): List<Song>
}

class LocalAudioScanner(
    private val contentResolver: ContentResolver
) : AudioScanner {
    override suspend fun scanAudioFiles(): List<Song> = withContext(Dispatchers.IO) {
        val songs = mutableListOf<Song>()
        val projection = buildProjection()
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC, ${MediaStore.Audio.Media.TITLE} ASC"

        try {
            contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val indices = ColumnIndices.from(cursor)
                while (cursor.moveToNext()) {
                    parseRow(cursor, indices)?.let(songs::add)
                }
            }
        } catch (_: SecurityException) {
            return@withContext emptyList()
        }

        songs
    }

    private fun buildProjection(): Array<String> {
        val columns = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.IS_MUSIC,
            MediaStore.Audio.Media.IS_RINGTONE,
            MediaStore.Audio.Media.IS_ALARM,
            MediaStore.Audio.Media.IS_NOTIFICATION,
            @Suppress("DEPRECATION")
            MediaStore.Audio.Media.DATA
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            columns.add(MediaStore.Audio.Media.RELATIVE_PATH)
        }
        return columns.toTypedArray()
    }

    private fun parseRow(cursor: Cursor, indices: ColumnIndices): Song? {
        val id = cursor.getLong(indices.id)
        val displayName = indices.displayName.takeIf { it >= 0 }?.let(cursor::getString).orEmpty()
        val mimeType = indices.mimeType.takeIf { it >= 0 }?.let(cursor::getString)
        val filePath = indices.data.takeIf { it >= 0 }?.let(cursor::getString)
        val relativePath = indices.relativePath.takeIf { it >= 0 }?.let(cursor::getString)

        val format = AudioFormat.fromMetadata(
            displayName = displayName,
            filePath = filePath,
            mimeType = mimeType
        ) ?: return null

        val sizeBytes = indices.size.takeIf { it >= 0 }?.let(cursor::getLong) ?: 0L
        val durationMs = indices.duration.takeIf { it >= 0 }?.let(cursor::getLong) ?: 0L
        val isMusic = (indices.isMusic.takeIf { it >= 0 }?.let(cursor::getInt) ?: 1) != 0
        val isRingtone = (indices.isRingtone.takeIf { it >= 0 }?.let(cursor::getInt) ?: 0) != 0
        val isAlarm = (indices.isAlarm.takeIf { it >= 0 }?.let(cursor::getInt) ?: 0) != 0
        val isNotification = (indices.isNotification.takeIf { it >= 0 }?.let(cursor::getInt) ?: 0) != 0
        val isInDownloads = MediaStoreQueryHelper.isDownloadPath(relativePath, filePath)

        if (!MediaStoreQueryHelper.shouldIncludeAudioEntry(
                isMusic = isMusic,
                isNotificationOrAlarmOrRingtone = isRingtone || isAlarm || isNotification,
                isInDownloads = isInDownloads,
                durationMs = durationMs,
                sizeBytes = sizeBytes
            )
        ) {
            return null
        }

        val albumId = indices.albumId.takeIf { it >= 0 }?.let(cursor::getLong) ?: -1L
        val contentUri = ContentUris.withAppendedId(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            id
        ).toString()
        val albumArtUri = if (albumId > 0L) {
            ContentUris.withAppendedId(ALBUM_ART_CONTENT_URI, albumId).toString()
        } else {
            null
        }

        val rawTitle = indices.title.takeIf { it >= 0 }?.let(cursor::getString)
        val rawArtist = indices.artist.takeIf { it >= 0 }?.let(cursor::getString)
        val rawAlbum = indices.album.takeIf { it >= 0 }?.let(cursor::getString)
        val dateAdded = indices.dateAdded.takeIf { it >= 0 }?.let(cursor::getLong) ?: 0L
        val trackRaw = indices.track.takeIf { it >= 0 }?.let(cursor::getInt) ?: 0

        return Song(
            id = id,
            title = MediaStoreQueryHelper.normalizeTitle(rawTitle, displayName),
            artist = MediaStoreQueryHelper.normalizeArtist(rawArtist),
            album = MediaStoreQueryHelper.normalizeAlbum(rawAlbum),
            albumId = albumId,
            durationMs = durationMs,
            format = format,
            contentUri = contentUri,
            albumArtUri = albumArtUri,
            sizeBytes = sizeBytes,
            dateAddedSeconds = dateAdded,
            trackNumber = MediaStoreQueryHelper.decodeTrackNumber(trackRaw),
            displayName = displayName.ifBlank { "$id.${format.displayName.lowercase()}" },
            folderName = MediaStoreQueryHelper.extractFolderName(relativePath, filePath),
            isInDownloads = isInDownloads
        )
    }

    private data class ColumnIndices(
        val id: Int,
        val title: Int,
        val artist: Int,
        val album: Int,
        val albumId: Int,
        val duration: Int,
        val size: Int,
        val dateAdded: Int,
        val mimeType: Int,
        val displayName: Int,
        val track: Int,
        val isMusic: Int,
        val isRingtone: Int,
        val isAlarm: Int,
        val isNotification: Int,
        val data: Int,
        val relativePath: Int
    ) {
        companion object {
            @Suppress("DEPRECATION")
            fun from(cursor: Cursor): ColumnIndices = ColumnIndices(
                id = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID),
                title = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE),
                artist = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST),
                album = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM),
                albumId = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID),
                duration = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION),
                size = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE),
                dateAdded = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED),
                mimeType = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE),
                displayName = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME),
                track = cursor.getColumnIndex(MediaStore.Audio.Media.TRACK),
                isMusic = cursor.getColumnIndex(MediaStore.Audio.Media.IS_MUSIC),
                isRingtone = cursor.getColumnIndex(MediaStore.Audio.Media.IS_RINGTONE),
                isAlarm = cursor.getColumnIndex(MediaStore.Audio.Media.IS_ALARM),
                isNotification = cursor.getColumnIndex(MediaStore.Audio.Media.IS_NOTIFICATION),
                data = cursor.getColumnIndex(MediaStore.Audio.Media.DATA),
                relativePath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else {
                    -1
                }
            )
        }
    }

    private companion object {
        val ALBUM_ART_CONTENT_URI: Uri = Uri.parse("content://media/external/audio/albumart")
    }
}
