package com.adun.musicplayer.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.adun.musicplayer.ui.theme.AquaCyan
import com.adun.musicplayer.ui.theme.ElectricViolet
import com.adun.musicplayer.ui.theme.ObsidianSurfaceHighest
import com.adun.musicplayer.ui.theme.ObsidianSurfaceVariant
import com.adun.musicplayer.ui.theme.SubtleBorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object AlbumArtCache {
    private val cache = object : LruCache<String, ImageBitmap>(72) {}
    private val missingKeys = mutableSetOf<String>()

    fun get(key: String): ImageBitmap? = cache.get(key)

    fun isKnownMissing(key: String): Boolean = synchronized(missingKeys) { key in missingKeys }

    fun put(key: String, bitmap: ImageBitmap?) {
        if (bitmap != null) {
            cache.put(key, bitmap)
        } else {
            synchronized(missingKeys) {
                if (missingKeys.size > 400) missingKeys.clear()
                missingKeys.add(key)
            }
        }
    }
}

@Composable
fun AlbumArtImage(
    contentUri: String?,
    albumArtUri: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
    iconSize: Dp = 26.dp,
    targetSizePx: Int = 360
) {
    val context = LocalContext.current
    val cacheKey = remember(contentUri, albumArtUri, targetSizePx) {
        "${contentUri.orEmpty()}|${albumArtUri.orEmpty()}|$targetSizePx"
    }

    var bitmap by remember(cacheKey) {
        mutableStateOf(AlbumArtCache.get(cacheKey))
    }

    LaunchedEffect(cacheKey) {
        if (bitmap == null && !AlbumArtCache.isKnownMissing(cacheKey)) {
            val loaded = withContext(Dispatchers.IO) {
                loadAlbumArtwork(
                    context = context.applicationContext,
                    contentUri = contentUri,
                    albumArtUri = albumArtUri,
                    targetSizePx = targetSizePx
                )
            }
            AlbumArtCache.put(cacheKey, loaded)
            bitmap = loaded
        }
    }

    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        ObsidianSurfaceHighest,
                        ObsidianSurfaceVariant,
                        Color(0xFF1D1736)
                    )
                )
            )
            .border(width = 1.dp, color = SubtleBorder.copy(alpha = 0.7f), shape = shape),
        contentAlignment = Alignment.Center
    ) {
        val currentBitmap = bitmap
        if (currentBitmap != null) {
            Image(
                bitmap = currentBitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = contentDescription,
                tint = BrushTintFallback,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

private val BrushTintFallback = ElectricViolet.copy(alpha = 0.85f)

private fun loadAlbumArtwork(
    context: Context,
    contentUri: String?,
    albumArtUri: String?,
    targetSizePx: Int
): ImageBitmap? {
    // 1. Embedded artwork directly inside MP3/FLAC/M4A tags
    if (!contentUri.isNullOrBlank()) {
        val embedded = loadEmbeddedArtwork(context, Uri.parse(contentUri), targetSizePx)
        if (embedded != null) return embedded.asImageBitmap()
    }

    // 2. Android Q+ MediaStore thumbnail
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !contentUri.isNullOrBlank()) {
        runCatching {
            context.contentResolver.loadThumbnail(
                Uri.parse(contentUri),
                Size(targetSizePx, targetSizePx),
                null
            )
        }.getOrNull()?.let { return it.asImageBitmap() }
    }

    // 3. MediaStore album art URI stream fallback
    if (!albumArtUri.isNullOrBlank()) {
        runCatching {
            context.contentResolver.openInputStream(Uri.parse(albumArtUri))?.use { stream ->
                val bytes = stream.readBytes()
                decodeSampledBitmap(bytes, targetSizePx)
            }
        }.getOrNull()?.let { return it.asImageBitmap() }
    }

    return null
}

private fun loadEmbeddedArtwork(context: Context, uri: Uri, targetSizePx: Int): Bitmap? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        val picture = retriever.embeddedPicture ?: return null
        decodeSampledBitmap(picture, targetSizePx)
    } catch (_: Exception) {
        null
    } finally {
        runCatching { retriever.release() }
    }
}

private fun decodeSampledBitmap(bytes: ByteArray, reqSize: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    while (bounds.outWidth / sampleSize > reqSize * 2 || bounds.outHeight / sampleSize > reqSize * 2) {
        sampleSize *= 2
    }

    val decodeOpts = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
}

@Composable
fun AccentGlowRing(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        ElectricViolet.copy(alpha = 0.25f),
                        AquaCyan.copy(alpha = 0.08f),
                        Color.Transparent
                    )
                )
            )
    )
}
