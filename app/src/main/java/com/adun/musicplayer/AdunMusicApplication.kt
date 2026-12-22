package com.adun.musicplayer

import android.app.Application
import android.content.Context
import com.adun.musicplayer.data.repository.LocalMusicRepository
import com.adun.musicplayer.data.repository.MusicRepository
import com.adun.musicplayer.data.scanner.LocalAudioScanner
import com.adun.musicplayer.playback.AudioPlaybackController
import com.adun.musicplayer.playback.Media3PlaybackController

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val audioScanner: LocalAudioScanner by lazy {
        LocalAudioScanner(appContext.contentResolver)
    }

    val musicRepository: MusicRepository by lazy {
        LocalMusicRepository(audioScanner)
    }

    val playbackController: AudioPlaybackController by lazy {
        Media3PlaybackController(appContext)
    }
}

class AdunMusicApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
