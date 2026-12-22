package com.adun.musicplayer.data.scanner

object MediaStoreQueryHelper {
    const val UNKNOWN_ARTIST = "Unknown Artist"
    const val UNKNOWN_ALBUM = "Unknown Album"
    const val ROOT_FOLDER = "Device Storage"

    fun normalizeTitle(rawTitle: String?, displayName: String?): String {
        val trimmedTitle = rawTitle?.trim().orEmpty()
        if (trimmedTitle.isNotEmpty() && !trimmedTitle.equals("<unknown>", ignoreCase = true)) {
            return trimmedTitle
        }
        val cleanName = displayName?.trim().orEmpty()
        if (cleanName.isNotEmpty()) {
            return cleanName.substringBeforeLast('.', cleanName)
        }
        return "Untitled Track"
    }

    fun normalizeArtist(rawArtist: String?): String {
        val trimmed = rawArtist?.trim().orEmpty()
        return if (trimmed.isEmpty() || trimmed.equals("<unknown>", ignoreCase = true)) {
            UNKNOWN_ARTIST
        } else {
            trimmed
        }
    }

    fun normalizeAlbum(rawAlbum: String?): String {
        val trimmed = rawAlbum?.trim().orEmpty()
        return if (trimmed.isEmpty() || trimmed.equals("<unknown>", ignoreCase = true)) {
            UNKNOWN_ALBUM
        } else {
            trimmed
        }
    }

    fun decodeTrackNumber(rawTrack: Int): Int {
        if (rawTrack <= 0) return 0
        return rawTrack % 1000
    }

    fun isDownloadPath(relativePath: String?, filePath: String?): Boolean {
        val normalizedRelative = relativePath
            ?.replace('\\', '/')
            ?.trim()
            ?.trim('/')
            ?.lowercase()
        if (!normalizedRelative.isNullOrEmpty()) {
            val firstSegment = normalizedRelative.substringBefore('/')
            if (firstSegment == "download" || firstSegment == "downloads") {
                return true
            }
        }

        val normalizedFilePath = filePath
            ?.replace('\\', '/')
            ?.lowercase()
        if (!normalizedFilePath.isNullOrEmpty()) {
            if (normalizedFilePath.contains("/download/") || normalizedFilePath.contains("/downloads/")) {
                return true
            }
        }
        return false
    }

    fun extractFolderName(relativePath: String?, filePath: String?): String {
        val relSegments = relativePath
            ?.replace('\\', '/')
            ?.trim('/')
            ?.split('/')
            ?.filter { it.isNotBlank() }
        if (!relSegments.isNullOrEmpty()) {
            return relSegments.last()
        }

        val pathParent = filePath
            ?.replace('\\', '/')
            ?.substringBeforeLast('/', "")
            ?.trim('/')
            ?.substringAfterLast('/', "")
            ?.trim()
        if (!pathParent.isNullOrEmpty()) {
            return pathParent
        }
        return ROOT_FOLDER
    }

    fun shouldIncludeAudioEntry(
        isMusic: Boolean,
        isNotificationOrAlarmOrRingtone: Boolean,
        isInDownloads: Boolean,
        durationMs: Long,
        sizeBytes: Long
    ): Boolean {
        if (sizeBytes <= 0L) return false
        if (durationMs < 0L) return false
        if (isNotificationOrAlarmOrRingtone && !isMusic && !isInDownloads) {
            return false
        }
        return true
    }
}
