package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute {
    @Serializable data object Home : AppRoute
    @Serializable data object Search : AppRoute
    @Serializable data object Library : AppRoute
    @Serializable data object Settings : AppRoute
    @Serializable data object NowPlaying : AppRoute
    @Serializable data object LiveLyrics : AppRoute
    @Serializable data object SoundSettings : AppRoute
    @Serializable data class PlaylistDetail(val playlistId: Long) : AppRoute
}
