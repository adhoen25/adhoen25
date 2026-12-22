package com.adun.musicplayer.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.ui.graphics.vector.ImageVector

enum class AdunDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME(
        route = "home",
        label = "Home",
        icon = Icons.Rounded.Home
    ),
    SEARCH(
        route = "search",
        label = "Search",
        icon = Icons.Rounded.Search
    ),
    LIBRARY(
        route = "library",
        label = "Library",
        icon = Icons.Rounded.LibraryMusic
    ),
    DOWNLOADS(
        route = "downloads",
        label = "Downloads",
        icon = Icons.Rounded.Download
    )
}
