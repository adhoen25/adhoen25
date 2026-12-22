package com.adun.musicplayer

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adun.musicplayer.ui.AdunMusicApp
import com.adun.musicplayer.ui.MainViewModel
import com.adun.musicplayer.ui.theme.AdunMusicTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        val appContainer = (application as AdunMusicApplication).container

        setContent {
            val viewModel: MainViewModel = viewModel(
                factory = MainViewModel.Factory(
                    repository = appContainer.musicRepository,
                    playbackController = appContainer.playbackController
                )
            )
            AdunMusicTheme {
                AdunMusicApp(viewModel = viewModel)
            }
        }
    }
}
