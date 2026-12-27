package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.preferences.AudioSettingsStore
import com.example.data.repository.PlaylistRepository
import com.example.model.Song
import com.example.widgets.WidgetSnapshotUpdater
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

data class PlaybackUiState(
    val currentSong: Song? = null,
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val sleepTimerRemainingMs: Long? = null,
)

data class PlaybackProgressState(
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val eightDAngleRadians: Float = 0f,
    val waveformBars: List<Float> = List(28) { 0.18f },
)

class PlaybackManager(
    private val context: Context,
    private val playlistRepository: PlaylistRepository,
    private val audioSettingsStore: AudioSettingsStore,
    private val eightDAudioProcessor: EightDAudioProcessor,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val _progressState = MutableStateFlow(PlaybackProgressState())
    val progressState: StateFlow<PlaybackProgressState> = _progressState.asStateFlow()

    private var songLookup: Map<Long, Song> = emptyMap()
    private var tickerJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var crossfadeTriggeredForIndex: Int = -1
    @Volatile
    private var cachedCrossfadeSeconds: Int = 0

    init {
        scope.launch {
            audioSettingsStore.settingsFlow
                .map { it.crossfadeSeconds }
                .distinctUntilChanged()
                .collect { cachedCrossfadeSeconds = it }
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(context, ComponentName(context, EdgePlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching {
                    val mediaController = future.get()
                    controller = mediaController
                    attachPlayerListeners(mediaController)
                    syncFromPlayer(mediaController)
                    if (mediaController.isPlaying) {
                        startTicker()
                    }
                }.onFailure {
                    controllerFuture = null
                }
            },
            MoreExecutors.directExecutor(),
        )
    }

    suspend fun awaitController(): MediaController? {
        controller?.let { if (it.isConnected) return it }
        connect()
        val future = controllerFuture ?: return null
        return withTimeoutOrNull(5000L) {
            suspendCancellableCoroutine { cont ->
                if (future.isDone) {
                    val mc = runCatching { future.get() }.getOrNull()
                    controller = mc
                    cont.resume(mc)
                } else {
                    future.addListener(
                        {
                            val mc = runCatching { future.get() }.getOrNull()
                            if (mc != null && controller == null) {
                                controller = mc
                                attachPlayerListeners(mc)
                                syncFromPlayer(mc)
                            }
                            if (cont.isActive) cont.resume(mc)
                        },
                        MoreExecutors.directExecutor(),
                    )
                }
            }
        }
    }

    fun updateCatalogLookup(songs: List<Song>) {
        songLookup = songs.associateBy { it.id }
        val activeId = _state.value.currentSong?.id ?: return
        val enriched = songLookup[activeId] ?: return
        if (enriched != _state.value.currentSong) {
            _state.update { state ->
                state.copy(
                    currentSong = enriched,
                    queue = state.queue.map { songLookup[it.id] ?: it },
                )
            }
        }
    }

    fun playSong(song: Song, queue: List<Song>) {
        scope.launch { playSongAsync(song, queue) }
    }

    suspend fun playSongAsync(song: Song, queue: List<Song>) {
        val targetQueue = queue.ifEmpty { listOf(song) }
        val startIndex = targetQueue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        val mc = awaitController() ?: return

        val mediaItems = targetQueue.map { it.toMediaItem() }
        crossfadeTriggeredForIndex = -1
        mc.volume = 1f
        mc.setMediaItems(mediaItems, startIndex, 0L)
        mc.prepare()
        mc.play()

        _state.update {
            it.copy(
                currentSong = targetQueue[startIndex],
                queue = targetQueue,
                currentIndex = startIndex,
                isPlaying = true,
            )
        }
        _progressState.update {
            it.copy(
                positionMs = 0L,
                durationMs = targetQueue[startIndex].durationMs,
            )
        }
        startTicker()
        playlistRepository.recordPlayback(targetQueue[startIndex].id)
        WidgetSnapshotUpdater.syncFromAppAndRefreshAll(context)
    }

    fun togglePlayPause() {
        scope.launch { togglePlayPauseAsync() }
    }

    suspend fun togglePlayPauseAsync(): Boolean {
        val mc = awaitController() ?: return false
        if (mc.mediaItemCount == 0) return false
        if (mc.isPlaying) {
            mc.pause()
        } else {
            mc.play()
        }
        return true
    }

    fun seekTo(positionMs: Long) {
        val mc = controller ?: return
        val clamped = positionMs.coerceAtLeast(0L)
        mc.seekTo(clamped)
        _progressState.update { it.copy(positionMs = clamped) }
    }

    fun next() {
        scope.launch { nextAsync() }
    }

    suspend fun nextAsync(): Boolean {
        val mc = awaitController() ?: return false
        if (mc.mediaItemCount == 0) return false
        mc.volume = 1f
        if (mc.hasNextMediaItem()) {
            mc.seekToNextMediaItem()
        } else {
            mc.seekTo(0, 0L)
        }
        mc.play()
        return true
    }

    fun previous() {
        scope.launch { previousAsync() }
    }

    suspend fun previousAsync(): Boolean {
        val mc = awaitController() ?: return false
        if (mc.mediaItemCount == 0) return false
        mc.volume = 1f
        if (mc.currentPosition > 3500L) {
            mc.seekTo(0L)
        } else if (mc.hasPreviousMediaItem()) {
            mc.seekToPreviousMediaItem()
        } else {
            mc.seekTo(0L)
        }
        mc.play()
        return true
    }

    fun toggleShuffle() {
        scope.launch { toggleShuffleAsync() }
    }

    suspend fun toggleShuffleAsync() {
        val mc = awaitController() ?: return
        val next = !mc.shuffleModeEnabled
        mc.shuffleModeEnabled = next
        _state.update { it.copy(shuffleEnabled = next) }
    }

    fun cycleRepeatMode() {
        val mc = controller ?: return
        val nextMode = when (mc.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        mc.repeatMode = nextMode
        _state.update { it.copy(repeatMode = nextMode) }
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _state.update { it.copy(sleepTimerRemainingMs = null) }
            controller?.volume = 1f
            return
        }
        val totalMs = minutes * 60_000L
        _state.update { it.copy(sleepTimerRemainingMs = totalMs) }
        sleepTimerJob = scope.launch {
            var remaining = totalMs
            val fadeWindowMs = 5_000L
            while (remaining > 0L && isActive) {
                delay(1000L)
                remaining = (remaining - 1000L).coerceAtLeast(0L)
                _state.update { it.copy(sleepTimerRemainingMs = remaining) }
                if (remaining in 1..fadeWindowMs) {
                    val fraction = remaining.toFloat() / fadeWindowMs.toFloat()
                    controller?.volume = fraction.coerceIn(0.05f, 1f)
                }
            }
            if (isActive) {
                controller?.pause()
                controller?.volume = 1f
                _state.update { it.copy(sleepTimerRemainingMs = null) }
                WidgetSnapshotUpdater.syncFromAppAndRefreshAll(context)
            }
        }
    }

    private fun attachPlayerListeners(mc: MediaController) {
        mc.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) {
                    startTicker()
                } else {
                    tickerJob?.cancel()
                    _progressState.update {
                        it.copy(waveformBars = buildWaveformBars(0.05f, 0, isPlaying = false))
                    }
                }
                scope.launch { WidgetSnapshotUpdater.syncFromAppAndRefreshAll(context) }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                crossfadeTriggeredForIndex = -1
                mc.volume = 1f
                val songId = mediaItem?.mediaId?.toLongOrNull()
                val resolved = songId?.let { songLookup[it] }
                val idx = mc.currentMediaItemIndex
                val activeSong = resolved ?: _state.value.queue.getOrNull(idx)
                val dur = activeSong?.durationMs ?: mc.duration.coerceAtLeast(0L)
                _state.update { state ->
                    state.copy(
                        currentSong = activeSong,
                        currentIndex = idx,
                    )
                }
                _progressState.update {
                    it.copy(positionMs = 0L, durationMs = dur)
                }
                if (songId != null) {
                    scope.launch { playlistRepository.recordPlayback(songId) }
                }
                scope.launch { WidgetSnapshotUpdater.syncFromAppAndRefreshAll(context) }
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                _state.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
                scope.launch { WidgetSnapshotUpdater.syncFromAppAndRefreshAll(context) }
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                _state.update { it.copy(repeatMode = repeatMode) }
            }
        })
    }

    private fun syncFromPlayer(mc: MediaController) {
        val songId = mc.currentMediaItem?.mediaId?.toLongOrNull()
        val activeSong = songId?.let { songLookup[it] }
        val dur = mc.duration.takeIf { d -> d > 0 } ?: activeSong?.durationMs ?: 0L
        _state.update {
            it.copy(
                currentSong = activeSong ?: it.currentSong,
                currentIndex = mc.currentMediaItemIndex,
                isPlaying = mc.isPlaying,
                shuffleEnabled = mc.shuffleModeEnabled,
                repeatMode = mc.repeatMode,
            )
        }
        _progressState.update {
            it.copy(
                positionMs = mc.currentPosition.coerceAtLeast(0L),
                durationMs = dur,
            )
        }
    }

    private fun startTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            var tick = 0
            while (isActive) {
                val mc = controller
                if (mc != null && mc.isPlaying) {
                    val pos = mc.currentPosition.coerceAtLeast(0L)
                    val dur = mc.duration.takeIf { d -> d > 0 } ?: _state.value.currentSong?.durationMs ?: 0L

                    // Smooth crossfade volume ramp near track end using cached setting (zero DataStore I/O)
                    val crossfadeSec = cachedCrossfadeSeconds
                    if (crossfadeSec > 0 && dur > 12_000L && mc.hasNextMediaItem()) {
                        val fadeMs = crossfadeSec * 1000L
                        val remaining = dur - pos
                        if (remaining in 150L..fadeMs) {
                            mc.volume = (remaining.toFloat() / fadeMs.toFloat()).coerceIn(0.12f, 1f)
                            crossfadeTriggeredForIndex = mc.currentMediaItemIndex
                        } else if (crossfadeTriggeredForIndex != mc.currentMediaItemIndex &&
                            _state.value.sleepTimerRemainingMs == null
                        ) {
                            mc.volume = 1f
                        }
                    }

                    val amp = eightDAudioProcessor.currentAmplitude
                    val angle = eightDAudioProcessor.currentAngleRadians
                    val bars = buildWaveformBars(amp, tick, isPlaying = true)

                    _progressState.value = PlaybackProgressState(
                        positionMs = pos,
                        durationMs = dur,
                        eightDAngleRadians = angle,
                        waveformBars = bars,
                    )

                    // Only refresh LiveLyricsWidget if user actually placed it AND lyric line changed (~1.3s check)
                    if (tick % 6 == 0) {
                        WidgetSnapshotUpdater.refreshLiveLyricsIfChanged(context, _state.value.currentSong, pos)
                    }
                } else {
                    break
                }
                tick++
                delay(220L)
            }
        }
    }

    private fun buildWaveformBars(amplitude: Float, tick: Int, isPlaying: Boolean): List<Float> {
        val count = 28
        if (!isPlaying) {
            return List(count) { idx ->
                val centerDist = abs(idx - (count - 1) / 2f) / (count / 2f)
                (0.14f + (1f - centerDist) * 0.16f).coerceIn(0.1f, 0.9f)
            }
        }
        val baseAmp = (amplitude * 2.2f).coerceIn(0.28f, 1f)
        return List(count) { idx ->
            val centerEnv = 1f - (abs(idx - (count - 1) / 2f) / (count * 0.56f)) * 0.65f
            val wave1 = sin((tick * 0.45 + idx * 0.55) % (2.0 * PI)).toFloat()
            val wave2 = sin((tick * 0.28 - idx * 0.85) % (2.0 * PI)).toFloat()
            val shaped = 0.22f + baseAmp * centerEnv * (0.48f + 0.32f * abs(wave1) + 0.20f * abs(wave2))
            shaped.coerceIn(0.12f, 1f)
        }
    }

    private fun Song.toMediaItem(): MediaItem {
        val extras = Bundle().apply {
            putString("quality_badge", qualityBadge.label)
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(albumArtUri)
            .setExtras(extras)
            .build()
        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(contentUri)
            .setMediaMetadata(metadata)
            .build()
    }

    fun release() {
        tickerJob?.cancel()
        sleepTimerJob?.cancel()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
    }
}
