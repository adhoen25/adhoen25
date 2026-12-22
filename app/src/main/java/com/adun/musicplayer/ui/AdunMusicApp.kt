package com.adun.musicplayer.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.adun.musicplayer.ui.components.MiniPlayerBar
import com.adun.musicplayer.ui.navigation.AdunDestination
import com.adun.musicplayer.ui.permissions.AudioPermissionHelper
import com.adun.musicplayer.ui.screens.downloads.DownloadsScreen
import com.adun.musicplayer.ui.screens.home.HomeScreen
import com.adun.musicplayer.ui.screens.library.LibraryScreen
import com.adun.musicplayer.ui.screens.player.NowPlayingScreen
import com.adun.musicplayer.ui.screens.search.SearchScreen
import com.adun.musicplayer.ui.theme.AquaCyan
import com.adun.musicplayer.ui.theme.ElectricViolet
import com.adun.musicplayer.ui.theme.ObsidianBackground
import com.adun.musicplayer.ui.theme.ObsidianSurface
import com.adun.musicplayer.ui.theme.TextMuted
import com.adun.musicplayer.ui.theme.TextPrimary

@Composable
fun AdunMusicApp(
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AdunDestination.HOME.route

    val snackbarHostState = remember { SnackbarHostState() }
    var showNowPlaying by rememberSaveable { mutableStateOf(false) }
    var hasPromptedPermissionOnce by rememberSaveable { mutableStateOf(false) }
    var permanentlyDeniedAudio by rememberSaveable { mutableStateOf(false) }

    val syncPermissions = remember(context, viewModel) {
        {
            val audioGranted = AudioPermissionHelper.hasAudioPermission(context)
            val notificationGranted = AudioPermissionHelper.hasNotificationPermission(context)
            if (audioGranted) {
                permanentlyDeniedAudio = false
            }
            viewModel.onPermissionStateChanged(
                audioGranted = audioGranted,
                notificationGranted = notificationGranted
            )
        }
    }

    val multiPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        val audioGranted = AudioPermissionHelper.hasAudioPermission(context)
        val notificationGranted = AudioPermissionHelper.hasNotificationPermission(context)
        if (!audioGranted && activity != null) {
            permanentlyDeniedAudio = !ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                AudioPermissionHelper.audioPermission
            )
        } else if (audioGranted) {
            permanentlyDeniedAudio = false
        }
        viewModel.onPermissionStateChanged(
            audioGranted = audioGranted,
            notificationGranted = notificationGranted
        )
    }

    val requestAudioPermissions = {
        multiPermissionLauncher.launch(AudioPermissionHelper.requiredStartupPermissions())
    }

    val requestNotificationPermission = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            multiPermissionLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
        }
    }

    DisposableEffect(lifecycleOwner) {
        syncPermissions()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                syncPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        if (!AudioPermissionHelper.hasAudioPermission(context) && !hasPromptedPermissionOnce) {
            hasPromptedPermissionOnce = true
            requestAudioPermissions()
        }
    }

    LaunchedEffect(playbackState.playbackError) {
        val error = playbackState.playbackError
        if (error != null) {
            snackbarHostState.showSnackbar(error)
            viewModel.clearPlaybackError()
        }
    }

    LaunchedEffect(uiState.scanError) {
        val error = uiState.scanError
        if (error != null) {
            snackbarHostState.showSnackbar(error)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF101222),
                        ObsidianBackground
                    )
                )
            )
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                Column(modifier = Modifier.background(ObsidianSurface.copy(alpha = 0.96f))) {
                    AnimatedVisibility(visible = playbackState.currentSong != null) {
                        MiniPlayerBar(
                            playbackState = playbackState,
                            onOpenNowPlaying = { showNowPlaying = true },
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onSkipNext = viewModel::skipNext
                        )
                    }

                    NavigationBar(
                        containerColor = ObsidianSurface,
                        contentColor = TextPrimary
                    ) {
                        AdunDestination.entries.forEach { destination ->
                            val selected = currentRoute == destination.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (currentRoute != destination.route) {
                                        navController.navigate(destination.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = destination.icon,
                                        contentDescription = destination.label
                                    )
                                },
                                label = {
                                    Text(text = destination.label)
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = AquaCyan,
                                    selectedTextColor = AquaCyan,
                                    indicatorColor = ElectricViolet.copy(alpha = 0.24f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = AdunDestination.HOME.route,
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(innerPadding)
            ) {
                composable(AdunDestination.HOME.route) {
                    HomeScreen(
                        uiState = uiState,
                        playbackState = playbackState,
                        permanentlyDeniedAudio = permanentlyDeniedAudio,
                        onRequestAudioPermission = requestAudioPermissions,
                        onOpenSettings = { AudioPermissionHelper.openAppSettings(context) },
                        onRequestNotificationPermission = requestNotificationPermission,
                        onDismissNotificationBanner = viewModel::dismissNotificationBanner,
                        onRefreshLibrary = viewModel::refreshLibrary,
                        onSelectFormatFilter = viewModel::onHomeFormatSelected,
                        onPlaySong = viewModel::playSong,
                        onPlayAll = viewModel::playAll
                    )
                }

                composable(AdunDestination.SEARCH.route) {
                    val results = remember(
                        uiState.allSongs,
                        uiState.searchQuery,
                        uiState.searchFormatFilter
                    ) {
                        viewModel.filteredSearchSongs()
                    }
                    SearchScreen(
                        uiState = uiState,
                        results = results,
                        playbackState = playbackState,
                        permanentlyDeniedAudio = permanentlyDeniedAudio,
                        onRequestAudioPermission = requestAudioPermissions,
                        onOpenSettings = { AudioPermissionHelper.openAppSettings(context) },
                        onQueryChanged = viewModel::onSearchQueryChanged,
                        onSelectFormatFilter = viewModel::onSearchFormatSelected,
                        onPlaySong = viewModel::playSong
                    )
                }

                composable(AdunDestination.LIBRARY.route) {
                    LibraryScreen(
                        uiState = uiState,
                        playbackState = playbackState,
                        permanentlyDeniedAudio = permanentlyDeniedAudio,
                        onRequestAudioPermission = requestAudioPermissions,
                        onOpenSettings = { AudioPermissionHelper.openAppSettings(context) },
                        onSelectTab = viewModel::onLibraryTabSelected,
                        onSelectSort = viewModel::onLibrarySortSelected,
                        onOpenAlbum = viewModel::openAlbum,
                        onOpenArtist = viewModel::openArtist,
                        onPlaySong = viewModel::playSong,
                        onPlayAll = viewModel::playAll
                    )
                }

                composable(AdunDestination.DOWNLOADS.route) {
                    DownloadsScreen(
                        uiState = uiState,
                        playbackState = playbackState,
                        permanentlyDeniedAudio = permanentlyDeniedAudio,
                        onRequestAudioPermission = requestAudioPermissions,
                        onOpenSettings = { AudioPermissionHelper.openAppSettings(context) },
                        onRefreshLibrary = viewModel::refreshLibrary,
                        onPlaySong = viewModel::playSong,
                        onPlayAll = viewModel::playAll
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showNowPlaying && playbackState.currentSong != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            NowPlayingScreen(
                playbackState = playbackState,
                onCollapse = { showNowPlaying = false },
                onTogglePlayPause = viewModel::togglePlayPause,
                onSeekTo = viewModel::seekTo,
                onSkipNext = viewModel::skipNext,
                onSkipPrevious = viewModel::skipPrevious,
                onToggleShuffle = viewModel::toggleShuffle,
                onCycleRepeatMode = viewModel::cycleRepeatMode,
                onPlayQueueIndex = viewModel::playQueueIndex
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
