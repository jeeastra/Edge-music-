package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.audio.PlaybackProgressState
import com.example.audio.PlaybackUiState
import com.example.data.local.PlaylistTrackEntity
import com.example.model.AudioQualityMode
import com.example.model.AudioSettingsState
import com.example.model.DiscoveredFolder
import com.example.model.EqPreset
import com.example.model.FolderRuleMode
import com.example.model.HomeFilterChip
import com.example.model.LyricsSource
import com.example.model.PlaylistWithCount
import com.example.model.Song
import com.example.model.SortOption
import com.example.model.TrackLyrics
import com.example.widgets.WidgetIntentExtras
import com.example.widgets.WidgetSnapshotUpdater
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LibraryScanUiState(
    val hasPermission: Boolean = false,
    val isScanning: Boolean = false,
    val songs: List<Song> = emptyList(),
    val discoveredFolders: List<DiscoveredFolder> = emptyList(),
    val totalScannedCount: Int = 0,
    val filteredOutCount: Int = 0,
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val libraryRepo = container.musicLibraryRepository
    private val artworkRepo = container.artworkRepository
    private val playlistRepo = container.playlistRepository
    private val lyricsRepo = container.lyricsRepository
    private val settingsStore = container.audioSettingsStore
    private val playbackManager = container.playbackManager

    private val _rawLibraryState = MutableStateFlow(LibraryScanUiState())

    val libraryState: StateFlow<LibraryScanUiState> = combine(
        _rawLibraryState,
        artworkRepo.downloadedArtworkMap,
    ) { raw, artworkMap ->
        val enriched = if (artworkMap.isEmpty()) {
            raw.songs
        } else {
            raw.songs.map { song ->
                val downloadedUri = artworkMap[song.id]
                if (downloadedUri != null) song.copy(albumArtUri = downloadedUri) else song
            }
        }
        playbackManager.updateCatalogLookup(enriched)
        raw.copy(songs = enriched)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LibraryScanUiState(),
    )

    private val enrichedSongsFlow = libraryState.map { it.songs }

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.DATE_ADDED)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    private val _homeChip = MutableStateFlow(HomeFilterChip.ALL)
    val homeChip: StateFlow<HomeFilterChip> = _homeChip.asStateFlow()

    private val _isFetchingLyrics = MutableStateFlow(false)
    val isFetchingLyrics: StateFlow<Boolean> = _isFetchingLyrics.asStateFlow()

    private val _isFetchingArtwork = MutableStateFlow(false)
    val isFetchingArtwork: StateFlow<Boolean> = _isFetchingArtwork.asStateFlow()

    val playbackState: StateFlow<PlaybackUiState> = playbackManager.state
    val progressState: StateFlow<PlaybackProgressState> = playbackManager.progressState

    val audioSettings: StateFlow<AudioSettingsState> = settingsStore.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AudioSettingsState(),
    )

    val favoriteIds: StateFlow<Set<Long>> = playlistRepo.favoriteIds.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptySet(),
    )

    val recentSongs: StateFlow<List<Song>> = combine(
        enrichedSongsFlow,
        playlistRepo.recentHistoryIds,
    ) { songs, historyIds ->
        val map = songs.associateBy { it.id }
        historyIds.mapNotNull { map[it] }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val filteredHomeSongs: StateFlow<List<Song>> = combine(
        enrichedSongsFlow,
        recentSongs,
        _homeChip,
    ) { allSongs, recents, chip ->
        when (chip) {
            HomeFilterChip.ALL -> allSongs
            HomeFilterChip.RECENTLY_PLAYED -> recents.ifEmpty { allSongs }
            HomeFilterChip.HIGH_RES_FLAC -> allSongs.filter { it.isLosslessFormat }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val searchResults: StateFlow<List<Song>> = combine(
        enrichedSongsFlow,
        _searchQuery,
        _sortOption,
    ) { songs, query, sort ->
        val q = query.trim().lowercase()
        val matched = if (q.isEmpty()) {
            songs
        } else {
            songs.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q)
            }
        }
        when (sort) {
            SortOption.TITLE -> matched.sortedBy { it.title.lowercase() }
            SortOption.ARTIST -> matched.sortedBy { it.artist.lowercase() }
            SortOption.DATE_ADDED -> matched.sortedByDescending { it.dateAddedSec }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val playlists: StateFlow<List<PlaylistWithCount>> = combine(
        playlistRepo.playlists,
        playlistRepo.allPlaylistTracks,
        enrichedSongsFlow,
    ) { list, entries, songs ->
        val songMap = songs.associateBy { it.id }
        val grouped = entries.groupBy { it.playlistId }
        list.map { pl ->
            val plTracks = grouped[pl.id].orEmpty()
            val firstArt = plTracks.firstOrNull()?.let { songMap[it.songId]?.albumArtUri }
            PlaylistWithCount(
                id = pl.id,
                name = pl.name,
                createdAt = pl.createdAt,
                trackCount = plTracks.size,
                coverArtUri = firstArt,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val activeLyrics: StateFlow<TrackLyrics> = playbackState
        .distinctUntilChangedBy { it.currentSong?.id }
        .flatMapLatest { state ->
            val song = state.currentSong
            if (song == null) {
                flowOf(TrackLyrics("", emptyList(), null, LyricsSource.NONE))
            } else {
                viewModelScope.launch {
                    _isFetchingLyrics.value = true
                    lyricsRepo.resolveAndCacheLyrics(song, forceRemoteRefresh = false)
                    _isFetchingLyrics.value = false
                }
                lyricsRepo.observeLyricsForSong(song)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = TrackLyrics("", emptyList(), null, LyricsSource.NONE),
        )

    val syncedLyricsCount: StateFlow<Int> = lyricsRepo.syncedLyricsCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0,
    )

    val totalCachedLyricsCount: StateFlow<Int> = lyricsRepo.totalCachedCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0,
    )

    private var scanJob: Job? = null
    private var artworkJob: Job? = null

    init {
        playbackManager.connect()
        viewModelScope.launch {
            settingsStore.settingsFlow
                .distinctUntilChangedBy { it.smartMusicFilterEnabled }
                .collect {
                    if (_rawLibraryState.value.hasPermission) {
                        scanLibrary()
                    }
                }
        }
        viewModelScope.launch {
            combine(settingsStore.settingsFlow, favoriteIds) { _, _ -> Unit }
                .collect {
                    WidgetSnapshotUpdater.syncFromAppAndRefreshAll(container.appContext)
                }
        }
    }

    fun onPermissionResult(granted: Boolean) {
        _rawLibraryState.update { it.copy(hasPermission = granted) }
        if (granted) {
            scanLibrary()
        }
    }

    fun scanLibrary() {
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            _rawLibraryState.update { it.copy(isScanning = true) }
            val smartFilter = audioSettings.value.smartMusicFilterEnabled
            val result = libraryRepo.scanDeviceLibrary(smartFilter)
            _rawLibraryState.update {
                it.copy(
                    isScanning = false,
                    songs = result.songs,
                    discoveredFolders = result.discoveredFolders,
                    totalScannedCount = result.totalScannedCount,
                    filteredOutCount = result.filteredOutCount,
                )
            }
            WidgetSnapshotUpdater.updateLibraryCountsAndRefresh(
                context = container.appContext,
                totalSongs = result.songs.size,
                losslessSongs = result.songs.count { it.isLosslessFormat },
                filteredOutCount = result.filteredOutCount,
            )
            lyricsRepo.enqueueBackgroundSyncForLibrary(result.songs)
            startBackgroundArtworkDownload(result.songs, forceRefresh = false)
        }
    }

    private fun startBackgroundArtworkDownload(songs: List<Song>, forceRefresh: Boolean) {
        if (songs.isEmpty()) return
        artworkJob?.cancel()
        artworkJob = viewModelScope.launch {
            _isFetchingArtwork.value = true
            runCatching {
                if (forceRefresh) {
                    artworkRepo.forceRefreshMissingArtwork(songs)
                } else {
                    artworkRepo.resolveMissingArtworkBatch(songs)
                }
            }
            _isFetchingArtwork.value = false
            WidgetSnapshotUpdater.syncFromAppAndRefreshAll(container.appContext)
        }
    }

    fun refreshMissingArtwork() {
        startBackgroundArtworkDownload(libraryState.value.songs, forceRefresh = true)
    }

    fun hideTrack(song: Song) {
        viewModelScope.launch {
            libraryRepo.hideTrack(song)
            scanLibrary()
        }
    }

    fun restoreHiddenTracks() {
        viewModelScope.launch {
            libraryRepo.restoreAllHiddenTracks()
            scanLibrary()
        }
    }

    fun launchWidgetMix(filter: String) {
        val songs = libraryState.value.songs
        if (songs.isEmpty()) return
        val targetQueue = when (filter) {
            WidgetIntentExtras.FILTER_RECENT -> recentSongs.value.ifEmpty { songs }
            WidgetIntentExtras.FILTER_LOSSLESS -> songs.filter { it.isLosslessFormat }.ifEmpty { songs }
            WidgetIntentExtras.FILTER_FAVORITES -> songs.filter { it.id in favoriteIds.value }.ifEmpty { songs }
            else -> songs
        }
        targetQueue.firstOrNull()?.let { playSong(it, targetQueue) }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSortOption(option: SortOption) {
        _sortOption.value = option
    }

    fun selectHomeChip(chip: HomeFilterChip) {
        _homeChip.value = chip
    }

    fun playSong(song: Song, queue: List<Song>) {
        playbackManager.playSong(song, queue)
    }

    fun togglePlayPause() = playbackManager.togglePlayPause()
    fun seekTo(positionMs: Long) = playbackManager.seekTo(positionMs)
    fun nextTrack() = playbackManager.next()
    fun previousTrack() = playbackManager.previous()
    fun toggleShuffle() = playbackManager.toggleShuffle()
    fun cycleRepeatMode() = playbackManager.cycleRepeatMode()
    fun startSleepTimer(minutes: Int) = playbackManager.startSleepTimer(minutes)

    fun refreshActiveLyrics() {
        val song = playbackState.value.currentSong ?: return
        viewModelScope.launch {
            _isFetchingLyrics.value = true
            lyricsRepo.resolveAndCacheLyrics(song, forceRemoteRefresh = true)
            _isFetchingLyrics.value = false
        }
    }

    fun syncAllLyricsNow() {
        lyricsRepo.enqueueBackgroundSyncForLibrary(libraryState.value.songs)
    }

    fun toggleFavorite(songId: Long) {
        viewModelScope.launch {
            val isFav = songId in favoriteIds.value
            playlistRepo.toggleFavorite(songId, isFav)
        }
    }

    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            playlistRepo.createPlaylist(name)
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            playlistRepo.renamePlaylist(playlistId, newName)
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            playlistRepo.deletePlaylist(playlistId)
        }
    }

    fun addTrackToPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch {
            val currentCount = playlists.value.firstOrNull { it.id == playlistId }?.trackCount ?: 0
            playlistRepo.addTrackToPlaylist(playlistId, songId, currentCount)
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch {
            playlistRepo.removeTrackFromPlaylist(playlistId, songId)
        }
    }

    fun observePlaylistSongs(playlistId: Long) = combine(
        playlistRepo.observeTracksForPlaylist(playlistId),
        enrichedSongsFlow,
    ) { entries: List<PlaylistTrackEntity>, songs: List<Song> ->
        val map = songs.associateBy { it.id }
        entries.mapNotNull { map[it.songId] }
    }

    fun observePlaylistEntity(playlistId: Long) = playlists.map { list ->
        list.firstOrNull { it.id == playlistId }
    }

    fun setSmartFilterEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setSmartFilterEnabled(enabled)
        }
    }

    fun setFolderRule(folder: DiscoveredFolder, mode: FolderRuleMode?) {
        viewModelScope.launch {
            libraryRepo.setFolderRule(folder.folderPath, folder.folderName, mode)
            scanLibrary()
        }
    }

    fun setEqEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setEqEnabled(enabled) }
    }

    fun applyEqPreset(preset: EqPreset) {
        viewModelScope.launch { settingsStore.applyEqPreset(preset) }
    }

    fun updateEqBand(index: Int, gainDb: Float) {
        viewModelScope.launch { settingsStore.updateEqBand(index, gainDb) }
    }

    fun setEqMacroGains(bassDb: Float, midDb: Float, highDb: Float) {
        viewModelScope.launch { settingsStore.setEqMacroGains(bassDb, midDb, highDb) }
    }

    fun setBassBoostStrength(strength: Int) {
        viewModelScope.launch { settingsStore.setBassBoostStrength(strength) }
    }

    fun setEightDEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setEightDEnabled(enabled) }
    }

    fun setEightDRotationSeconds(seconds: Float) {
        viewModelScope.launch { settingsStore.setEightDRotationSeconds(seconds) }
    }

    fun setSpatialAudioEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setSpatialAudioEnabled(enabled) }
    }

    fun setDirectDacEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setDirectDacEnabled(enabled) }
    }

    fun setVolumeNormalizationEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setVolumeNormalizationEnabled(enabled) }
    }

    fun setQualityMode(mode: AudioQualityMode) {
        viewModelScope.launch { settingsStore.setQualityMode(mode) }
    }

    fun setCrossfadeSeconds(seconds: Int) {
        viewModelScope.launch { settingsStore.setCrossfadeSeconds(seconds) }
    }

    fun setPlaybackSpeed(speed: Float) {
        viewModelScope.launch { settingsStore.setPlaybackSpeed(speed) }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(container) as T
        }
    }
}
