package com.adun.musicplayer.data.model

enum class AudioFormat(
    val displayName: String,
    val extensions: Set<String>,
    val mimeTypes: Set<String>,
    val isLossless: Boolean
) {
    MP3(
        displayName = "MP3",
        extensions = setOf("mp3"),
        mimeTypes = setOf("audio/mpeg", "audio/mp3", "audio/mpeg3", "audio/x-mpeg-3"),
        isLossless = false
    ),
    FLAC(
        displayName = "FLAC",
        extensions = setOf("flac"),
        mimeTypes = setOf("audio/flac", "audio/x-flac"),
        isLossless = true
    ),
    WAV(
        displayName = "WAV",
        extensions = setOf("wav"),
        mimeTypes = setOf("audio/wav", "audio/x-wav", "audio/vnd.wave", "audio/wave"),
        isLossless = true
    ),
    M4A(
        displayName = "M4A",
        extensions = setOf("m4a"),
        mimeTypes = setOf("audio/mp4", "audio/x-m4a", "audio/m4a", "audio/mp4a-latm"),
        isLossless = false
    );

    companion object {
        fun fromMetadata(
            displayName: String?,
            filePath: String?,
            mimeType: String?
        ): AudioFormat? {
            val extension = extractExtension(displayName)
                ?: extractExtension(filePath)

            if (!extension.isNullOrBlank()) {
                return entries.firstOrNull { extension in it.extensions }
            }

            val normalizedMime = mimeType
                ?.substringBefore(';')
                ?.trim()
                ?.lowercase()
                ?.takeIf { it.isNotBlank() }
                ?: return null

            return entries.firstOrNull { normalizedMime in it.mimeTypes }
        }

        private fun extractExtension(nameOrPath: String?): String? {
            val clean = nameOrPath?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            val fileName = clean.substringAfterLast('/').substringAfterLast('\\')
            val dotIndex = fileName.lastIndexOf('.')
            if (dotIndex <= 0 || dotIndex == fileName.lastIndex) return null
            return fileName.substring(dotIndex + 1).lowercase()
        }
    }
}
