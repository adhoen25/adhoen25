package com.adun.musicplayer.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.adun.musicplayer.data.model.AudioFormat
import com.adun.musicplayer.data.model.Song
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

interface AudioPlaybackController {
    val playbackState: StateFlow<PlaybackState>

    fun connect()
    fun updateKnownSongs(songs: List<Song>)
    fun playQueue(songs: List<Song>, startIndex: Int = 0, enableShuffle: Boolean = false)
    fun playQueueIndex(index: Int)
    fun togglePlayPause()
    fun seekTo(positionMs: Long)
    fun skipNext()
    fun skipPrevious()
    fun toggleShuffle()
    fun cycleRepeatMode()
    fun clearError()
    fun release()
}

class Media3PlaybackController(
    private val context: Context
) : AudioPlaybackController {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _playbackState = MutableStateFlow(PlaybackState())
    override val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var positionTickerJob: Job? = null
    private var pendingAction: ((MediaController) -> Unit)? = null
    private var knownSongsById: Map<String, Song> = emptyMap()
    private var activeQueue: List<Song> = emptyList()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncStateFromPlayer()
            if (isPlaying) {
                startPositionTicker()
            } else {
                stopPositionTicker()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncStateFromPlayer()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncStateFromPlayer()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            syncStateFromPlayer()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            syncStateFromPlayer()
        }

        override fun onPlayerError(error: PlaybackException) {
            _playbackState.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    playbackError = error.localizedMessage ?: "Unable to play audio file"
                )
            }
            stopPositionTicker()
        }
    }

    override fun connect() {
        if (mediaController != null || controllerFuture != null) return

        val sessionToken = SessionToken(
            context,
            ComponentName(context, PlaybackService::class.java)
        )
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future

        future.addListener(
            {
                runCatching { future.get() }
                    .onSuccess { controller ->
                        mediaController = controller
                        controller.addListener(playerListener)
                        _playbackState.update { it.copy(isConnected = true) }
                        pendingAction?.let { action ->
                            pendingAction = null
                            action(controller)
                        }
                        syncStateFromPlayer()
                        if (controller.isPlaying) {
                            startPositionTicker()
                        }
                    }
                    .onFailure { throwable ->
                        controllerFuture = null
                        _playbackState.update {
                            it.copy(
                                isConnected = false,
                                playbackError = throwable.localizedMessage
                            )
                        }
                    }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    override fun updateKnownSongs(songs: List<Song>) {
        knownSongsById = songs.associateBy { it.id.toString() }
        syncStateFromPlayer()
    }

    override fun playQueue(songs: List<Song>, startIndex: Int, enableShuffle: Boolean) {
        if (songs.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, songs.lastIndex)
        knownSongsById = (knownSongsById + songs.associateBy { it.id.toString() })
        activeQueue = songs

        withController { controller ->
            val mediaItems = songs.map(::toMediaItem)
            val effectiveStartIndex = if (enableShuffle && songs.size > 1) {
                songs.indices.random()
            } else {
                safeIndex
            }
            controller.shuffleModeEnabled = enableShuffle
            controller.setMediaItems(mediaItems, effectiveStartIndex, 0L)
            controller.prepare()
            controller.play()
            syncStateFromPlayer()
        }
    }

    override fun playQueueIndex(index: Int) {
        withController { controller ->
            if (index in 0 until controller.mediaItemCount) {
                controller.seekToDefaultPosition(index)
                controller.play()
                syncStateFromPlayer()
            }
        }
    }

    override fun togglePlayPause() {
        withController { controller ->
            if (controller.isPlaying) {
                controller.pause()
            } else {
                if (controller.playbackState == Player.STATE_IDLE && controller.mediaItemCount > 0) {
                    controller.prepare()
                } else if (controller.playbackState == Player.STATE_ENDED && controller.mediaItemCount > 0) {
                    controller.seekTo(0, 0L)
                }
                controller.play()
            }
            syncStateFromPlayer()
        }
    }

    override fun seekTo(positionMs: Long) {
        withController { controller ->
            val target = positionMs.coerceAtLeast(0L)
            controller.seekTo(target)
            _playbackState.update { it.copy(currentPositionMs = target) }
        }
    }

    override fun skipNext() {
        withController { controller ->
            if (controller.hasNextMediaItem()) {
                controller.seekToNextMediaItem()
                controller.play()
            } else if (controller.mediaItemCount > 0) {
                controller.seekTo(0, 0L)
                controller.play()
            }
            syncStateFromPlayer()
        }
    }

    override fun skipPrevious() {
        withController { controller ->
            if (controller.currentPosition > 3000L || !controller.hasPreviousMediaItem()) {
                controller.seekTo(0L)
            } else {
                controller.seekToPreviousMediaItem()
            }
            controller.play()
            syncStateFromPlayer()
        }
    }

    override fun toggleShuffle() {
        withController { controller ->
            controller.shuffleModeEnabled = !controller.shuffleModeEnabled
            syncStateFromPlayer()
        }
    }

    override fun cycleRepeatMode() {
        withController { controller ->
            val nextMode = mapRepeatMode(controller.repeatMode).next()
            controller.repeatMode = when (nextMode) {
                RepeatMode.OFF -> Player.REPEAT_MODE_OFF
                RepeatMode.ALL -> Player.REPEAT_MODE_ALL
                RepeatMode.ONE -> Player.REPEAT_MODE_ONE
            }
            syncStateFromPlayer()
        }
    }

    override fun clearError() {
        _playbackState.update { it.copy(playbackError = null) }
    }

    override fun release() {
        stopPositionTicker()
        mediaController?.removeListener(playerListener)
        controllerFuture?.let(MediaController::releaseFuture)
        controllerFuture = null
        mediaController = null
        scope.cancel()
    }

    private inline fun withController(crossinline action: (MediaController) -> Unit) {
        val controller = mediaController
        if (controller != null) {
            action(controller)
        } else {
            pendingAction = { action(it) }
            connect()
        }
    }

    private fun startPositionTicker() {
        if (positionTickerJob?.isActive == true) return
        positionTickerJob = scope.launch {
            while (isActive) {
                val controller = mediaController ?: break
                val duration = controller.duration.takeIf { it > 0L }
                    ?: _playbackState.value.currentSong?.durationMs
                    ?: 0L
                val position = controller.currentPosition.coerceIn(0L, duration.coerceAtLeast(0L))
                _playbackState.update { state ->
                    state.copy(
                        currentPositionMs = position,
                        durationMs = duration
                    )
                }
                delay(250L)
            }
        }
    }

    private fun stopPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = null
    }

    private fun syncStateFromPlayer() {
        val controller = mediaController ?: return
        val currentIndex = controller.currentMediaItemIndex
        val currentMediaItem = controller.currentMediaItem
        val resolvedQueue = if (activeQueue.isNotEmpty() && activeQueue.size == controller.mediaItemCount) {
            activeQueue
        } else {
            buildQueueFromController(controller)
        }

        val currentSong = currentMediaItem?.let { item ->
            knownSongsById[item.mediaId]
                ?: resolvedQueue.getOrNull(currentIndex)
                ?: fallbackSongFromMediaItem(item)
        }

        val rawDuration = controller.duration
        val effectiveDuration = when {
            rawDuration > 0L -> rawDuration
            currentSong != null && currentSong.durationMs > 0L -> currentSong.durationMs
            else -> 0L
        }
        val effectivePosition = controller.currentPosition
            .coerceAtLeast(0L)
            .let { pos -> if (effectiveDuration > 0L) pos.coerceAtMost(effectiveDuration) else pos }

        _playbackState.update { previous ->
            previous.copy(
                currentSong = currentSong,
                queue = resolvedQueue,
                currentIndex = currentIndex,
                isPlaying = controller.isPlaying,
                isBuffering = controller.playbackState == Player.STATE_BUFFERING,
                currentPositionMs = effectivePosition,
                durationMs = effectiveDuration,
                shuffleEnabled = controller.shuffleModeEnabled,
                repeatMode = mapRepeatMode(controller.repeatMode),
                isConnected = true,
                playbackError = if (controller.playerError == null) null else previous.playbackError
            )
        }
    }

    private fun buildQueueFromController(controller: MediaController): List<Song> {
        val count = controller.mediaItemCount
        if (count == 0) return emptyList()
        return (0 until count).mapNotNull { index ->
            val item = controller.getMediaItemAt(index)
            knownSongsById[item.mediaId] ?: fallbackSongFromMediaItem(item)
        }
    }

    private fun fallbackSongFromMediaItem(item: MediaItem): Song? {
        val uri = item.localConfiguration?.uri?.toString() ?: return null
        val metadata = item.mediaMetadata
        val id = item.mediaId.toLongOrNull() ?: uri.hashCode().toLong()
        val format = AudioFormat.fromMetadata(
            displayName = metadata.title?.toString(),
            filePath = uri,
            mimeType = item.localConfiguration?.mimeType
        ) ?: AudioFormat.MP3

        return Song(
            id = id,
            title = metadata.title?.toString().orEmpty().ifBlank { "Untitled Track" },
            artist = metadata.artist?.toString().orEmpty().ifBlank { "Unknown Artist" },
            album = metadata.albumTitle?.toString().orEmpty().ifBlank { "Unknown Album" },
            albumId = -1L,
            durationMs = metadata.durationMs ?: 0L,
            format = format,
            contentUri = uri,
            albumArtUri = metadata.artworkUri?.toString(),
            sizeBytes = 0L,
            dateAddedSeconds = 0L,
            trackNumber = metadata.trackNumber ?: 0,
            displayName = metadata.title?.toString().orEmpty(),
            folderName = "Device Storage",
            isInDownloads = false
        )
    }

    private fun mapRepeatMode(playerRepeatMode: Int): RepeatMode = when (playerRepeatMode) {
        Player.REPEAT_MODE_ALL -> RepeatMode.ALL
        Player.REPEAT_MODE_ONE -> RepeatMode.ONE
        else -> RepeatMode.OFF
    }

    private fun toMediaItem(song: Song): MediaItem {
        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(song.title)
            .setArtist(song.artist)
            .setAlbumTitle(song.album)
            .setIsPlayable(true)
            .setIsBrowsable(false)

        if (song.trackNumber > 0) {
            metadataBuilder.setTrackNumber(song.trackNumber)
        }
        song.albumArtUri?.let { art ->
            metadataBuilder.setArtworkUri(Uri.parse(art))
        }

        return MediaItem.Builder()
            .setMediaId(song.id.toString())
            .setUri(Uri.parse(song.contentUri))
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }
}
