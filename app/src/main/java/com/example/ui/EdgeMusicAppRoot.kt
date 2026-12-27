package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.WidgetLaunchRequest
import com.example.model.Song
import com.example.ui.components.MiniPlayerBar
import com.example.ui.navigation.AppRoute
import com.example.ui.screens.CreatePlaylistDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.LiveLyricsScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SoundSettingsScreen
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.MatteBackground
import com.example.ui.theme.StatusError
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.widgets.WidgetIntentExtras

private data class BottomNavTab(
    val route: AppRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EdgeMusicAppRoot(
    viewModel: MainViewModel,
    widgetLaunchRequest: WidgetLaunchRequest? = null,
    onConsumeWidgetLaunch: () -> Unit = {},
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()
    val filteredHomeSongs by viewModel.filteredHomeSongs.collectAsStateWithLifecycle()
    val recentSongs by viewModel.recentSongs.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val homeChip by viewModel.homeChip.collectAsStateWithLifecycle()
    val audioSettings by viewModel.audioSettings.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val activeLyrics by viewModel.activeLyrics.collectAsStateWithLifecycle()
    val isFetchingLyrics by viewModel.isFetchingLyrics.collectAsStateWithLifecycle()
    val isFetchingArtwork by viewModel.isFetchingArtwork.collectAsStateWithLifecycle()
    val syncedLyricsCount by viewModel.syncedLyricsCount.collectAsStateWithLifecycle()
    val totalCachedLyricsCount by viewModel.totalCachedLyricsCount.collectAsStateWithLifecycle()

    var songForPlaylistSheet by remember { mutableStateOf<Song?>(null) }
    var showCreatePlaylistForSong by remember { mutableStateOf(false) }

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val permissionsToRequest = remember {
        buildList {
            add(audioPermission)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        val granted = results[audioPermission] == true ||
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        viewModel.onPermissionResult(granted)
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, audioPermission) ==
            PackageManager.PERMISSION_GRANTED
        viewModel.onPermissionResult(granted)
    }

    LaunchedEffect(widgetLaunchRequest?.eventId, libraryState.songs.isNotEmpty()) {
        val req = widgetLaunchRequest ?: return@LaunchedEffect
        req.autoPlayFilter?.let { filter ->
            if (libraryState.songs.isNotEmpty()) {
                viewModel.launchWidgetMix(filter)
            }
        }
        when (req.destination) {
            WidgetIntentExtras.DEST_NOW_PLAYING -> navController.navigate(AppRoute.NowPlaying)
            WidgetIntentExtras.DEST_LIVE_LYRICS -> navController.navigate(AppRoute.LiveLyrics)
            WidgetIntentExtras.DEST_SOUND_SETTINGS -> navController.navigate(AppRoute.SoundSettings)
            WidgetIntentExtras.DEST_LIBRARY -> navController.navigate(AppRoute.Library)
            WidgetIntentExtras.DEST_SETTINGS -> navController.navigate(AppRoute.Settings)
            WidgetIntentExtras.DEST_HOME -> navController.navigate(AppRoute.Home)
        }
        if (req.autoPlayFilter == null || libraryState.songs.isNotEmpty()) {
            onConsumeWidgetLaunch()
        }
    }

    val showBottomChrome = currentDest?.let { dest ->
        !dest.hasRoute<AppRoute.NowPlaying>() &&
            !dest.hasRoute<AppRoute.LiveLyrics>() &&
            !dest.hasRoute<AppRoute.SoundSettings>()
    } ?: true

    val navTabs = remember {
        listOf(
            BottomNavTab(AppRoute.Home, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
            BottomNavTab(AppRoute.Search, "Search", Icons.Filled.Search, Icons.Outlined.Search, "nav_search"),
            BottomNavTab(AppRoute.Library, "Library", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_library"),
            BottomNavTab(AppRoute.Settings, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings"),
        )
    }

    fun navigateTopLevel(route: AppRoute) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MatteBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (showBottomChrome) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    playbackState.currentSong?.let { currentSong ->
                        val progress by viewModel.progressState.collectAsStateWithLifecycle()
                        MiniPlayerBar(
                            song = currentSong,
                            isPlaying = playbackState.isPlaying,
                            positionMs = progress.positionMs,
                            durationMs = progress.durationMs,
                            onOpenNowPlaying = { navController.navigate(AppRoute.NowPlaying) },
                            onTogglePlayPause = { viewModel.togglePlayPause() },
                            onNext = { viewModel.nextTrack() },
                        )
                    }
                    NavigationBar(
                        containerColor = SurfaceCard,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        navTabs.forEach { tab ->
                            val selected = currentDest?.hasRoute(tab.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = AmberPrimary,
                                    selectedTextColor = AmberPrimary,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary,
                                    indicatorColor = AmberPrimary.copy(alpha = 0.14f),
                                ),
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            NavHost(
                navController = navController,
                startDestination = AppRoute.Home,
            ) {
                composable<AppRoute.Home> {
                    HomeScreen(
                        libraryState = libraryState,
                        filteredSongs = filteredHomeSongs,
                        recentSongs = recentSongs,
                        favoriteIds = favoriteIds,
                        selectedChip = homeChip,
                        audioSettings = audioSettings,
                        playbackState = playbackState,
                        syncedLyricsCount = syncedLyricsCount,
                        onRequestPermission = { permissionLauncher.launch(permissionsToRequest) },
                        onRescan = { viewModel.scanLibrary() },
                        onSelectChip = { viewModel.selectHomeChip(it) },
                        onOpenSearch = { navigateTopLevel(AppRoute.Search) },
                        onOpenSettings = { navigateTopLevel(AppRoute.Settings) },
                        onOpenSoundSettings = { navController.navigate(AppRoute.SoundSettings) },
                        onOpenLibrary = { navigateTopLevel(AppRoute.Library) },
                        onPlaySong = { song, queue -> viewModel.playSong(song, queue) },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onAddToPlaylistRequest = { songForPlaylistSheet = it },
                    )
                }

                composable<AppRoute.Search> {
                    SearchScreen(
                        query = searchQuery,
                        sortOption = sortOption,
                        results = searchResults,
                        favoriteIds = favoriteIds,
                        playbackState = playbackState,
                        onQueryChange = { viewModel.updateSearchQuery(it) },
                        onSortChange = { viewModel.updateSortOption(it) },
                        onPlaySong = { song, queue -> viewModel.playSong(song, queue) },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onAddToPlaylistRequest = { songForPlaylistSheet = it },
                    )
                }

                composable<AppRoute.Library> {
                    LibraryScreen(
                        songs = libraryState.songs,
                        favoriteIds = favoriteIds,
                        playlists = playlists,
                        playbackState = playbackState,
                        onPlaySong = { song, queue -> viewModel.playSong(song, queue) },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onCreatePlaylist = { viewModel.createPlaylist(it) },
                        onDeletePlaylist = { viewModel.deletePlaylist(it) },
                        onOpenPlaylist = { playlistId ->
                            navController.navigate(AppRoute.PlaylistDetail(playlistId))
                        },
                        onAddToPlaylistRequest = { songForPlaylistSheet = it },
                    )
                }

                composable<AppRoute.PlaylistDetail> { entry ->
                    val route = entry.toRoute<AppRoute.PlaylistDetail>()
                    val playlist by viewModel.observePlaylistEntity(route.playlistId)
                        .collectAsStateWithLifecycle(initialValue = null)
                    val playlistSongs by viewModel.observePlaylistSongs(route.playlistId)
                        .collectAsStateWithLifecycle(initialValue = emptyList())

                    PlaylistDetailScreen(
                        playlist = playlist,
                        songs = playlistSongs,
                        favoriteIds = favoriteIds,
                        playbackState = playbackState,
                        onBack = { navController.popBackStack() },
                        onPlaySong = { song, queue -> viewModel.playSong(song, queue) },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onRemoveFromPlaylist = { songId ->
                            viewModel.removeTrackFromPlaylist(route.playlistId, songId)
                        },
                    )
                }

                composable<AppRoute.Settings> {
                    SettingsScreen(
                        audioSettings = audioSettings,
                        libraryState = libraryState,
                        sleepTimerRemainingMs = playbackState.sleepTimerRemainingMs,
                        syncedLyricsCount = syncedLyricsCount,
                        totalCachedLyricsCount = totalCachedLyricsCount,
                        isFetchingArtwork = isFetchingArtwork,
                        onToggleSmartFilter = { viewModel.setSmartFilterEnabled(it) },
                        onSetFolderRule = { folder, mode -> viewModel.setFolderRule(folder, mode) },
                        onSyncLyricsNow = { viewModel.syncAllLyricsNow() },
                        onRefreshArtwork = { viewModel.refreshMissingArtwork() },
                        onRestoreHiddenTracks = { viewModel.restoreHiddenTracks() },
                        onOpenSoundSettings = { navController.navigate(AppRoute.SoundSettings) },
                        onStartSleepTimer = { viewModel.startSleepTimer(it) },
                        onSetPlaybackSpeed = { viewModel.setPlaybackSpeed(it) },
                        onSetCrossfadeSeconds = { viewModel.setCrossfadeSeconds(it) },
                    )
                }

                composable<AppRoute.NowPlaying> {
                    val playbackProgress by viewModel.progressState.collectAsStateWithLifecycle()
                    val currentId = playbackState.currentSong?.id
                    NowPlayingScreen(
                        playbackState = playbackState,
                        playbackProgress = playbackProgress,
                        audioSettings = audioSettings,
                        isFavorite = currentId != null && currentId in favoriteIds,
                        onBack = { navController.popBackStack() },
                        onTogglePlayPause = { viewModel.togglePlayPause() },
                        onSeekTo = { viewModel.seekTo(it) },
                        onNext = { viewModel.nextTrack() },
                        onPrevious = { viewModel.previousTrack() },
                        onToggleShuffle = { viewModel.toggleShuffle() },
                        onCycleRepeat = { viewModel.cycleRepeatMode() },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onOpenLyrics = { navController.navigate(AppRoute.LiveLyrics) },
                        onOpenSoundSettings = { navController.navigate(AppRoute.SoundSettings) },
                        onStartSleepTimer = { viewModel.startSleepTimer(it) },
                        onSetPlaybackSpeed = { viewModel.setPlaybackSpeed(it) },
                        onAddToPlaylistRequest = { songForPlaylistSheet = it },
                    )
                }

                composable<AppRoute.LiveLyrics> {
                    val playbackProgress by viewModel.progressState.collectAsStateWithLifecycle()
                    LiveLyricsScreen(
                        playbackState = playbackState,
                        playbackProgress = playbackProgress,
                        lyrics = activeLyrics,
                        isFetching = isFetchingLyrics,
                        onBack = { navController.popBackStack() },
                        onSeekTo = { viewModel.seekTo(it) },
                        onTogglePlayPause = { viewModel.togglePlayPause() },
                        onRefreshLyrics = { viewModel.refreshActiveLyrics() },
                    )
                }

                composable<AppRoute.SoundSettings> {
                    val playbackProgress by viewModel.progressState.collectAsStateWithLifecycle()
                    SoundSettingsScreen(
                        audioSettings = audioSettings,
                        playbackState = playbackState,
                        playbackProgress = playbackProgress,
                        onBack = { navController.popBackStack() },
                        onSetEightDEnabled = { viewModel.setEightDEnabled(it) },
                        onSetEightDRotationSeconds = { viewModel.setEightDRotationSeconds(it) },
                        onSetSpatialAudioEnabled = { viewModel.setSpatialAudioEnabled(it) },
                        onSetQualityMode = { viewModel.setQualityMode(it) },
                        onSetEqEnabled = { viewModel.setEqEnabled(it) },
                        onApplyEqPreset = { viewModel.applyEqPreset(it) },
                        onUpdateEqBand = { idx, db -> viewModel.updateEqBand(idx, db) },
                        onSetEqMacroGains = { b, m, h -> viewModel.setEqMacroGains(b, m, h) },
                        onSetBassBoostStrength = { viewModel.setBassBoostStrength(it) },
                        onSetDirectDacEnabled = { viewModel.setDirectDacEnabled(it) },
                        onSetVolumeNormalizationEnabled = { viewModel.setVolumeNormalizationEnabled(it) },
                    )
                }
            }
        }
    }

    // Track options bottom sheet: Add to Playlist or Hide non-song
    songForPlaylistSheet?.let { targetSong ->
        ModalBottomSheet(
            onDismissRequest = { songForPlaylistSheet = null },
            containerColor = SurfaceCard,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Track Options · \"${targetSong.title}\"",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showCreatePlaylistForSong = true },
                    color = AmberPrimary.copy(alpha = 0.12f),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = AmberPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("Create New Playlist", style = MaterialTheme.typography.titleSmall, color = AmberPrimary)
                    }
                }

                playlists.forEach { pl ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                viewModel.addTrackToPlaylist(pl.id, targetSong.id)
                                songForPlaylistSheet = null
                            },
                        color = SurfaceElevated,
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(pl.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("${pl.trackCount} tracks", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            viewModel.hideTrack(targetSong)
                            songForPlaylistSheet = null
                        },
                    color = StatusError.copy(alpha = 0.10f),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.VisibilityOff, contentDescription = null, tint = StatusError)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Not a Song · Hide Track", style = MaterialTheme.typography.titleSmall, color = StatusError)
                            Text(
                                text = "Remove voice clips, TTS, or YouTube audio from library",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showCreatePlaylistForSong) {
        CreatePlaylistDialog(
            onDismiss = { showCreatePlaylistForSong = false },
            onConfirm = { name ->
                viewModel.createPlaylist(name)
                showCreatePlaylistForSong = false
            },
        )
    }
}
