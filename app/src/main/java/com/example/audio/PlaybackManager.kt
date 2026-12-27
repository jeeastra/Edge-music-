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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

data class PlaybackUiState(
    val currentSong: Song? = null,
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val sleepTimerRemainingMs: Long? = null,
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

    private var songLookup: Map<Long, Song> = emptyMap()
    private var tickerJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var crossfadeTriggeredForIndex: Int = -1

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
                    startTicker()
                }
            },
            MoreExecutors.directExecutor(),
        )
    }

    fun updateCatalogLookup(songs: List<Song>) {
        songLookup = songs.associateBy { it.id }
    }

    fun playSong(song: Song, queue: List<Song>) {
        val targetQueue = queue.ifEmpty { listOf(song) }
        val startIndex = targetQueue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        val mc = controller ?: run {
            connect()
            return
        }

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
                durationMs = targetQueue[startIndex].durationMs,
                positionMs = 0L,
            )
        }
        scope.launch { playlistRepository.recordPlayback(targetQueue[startIndex].id) }
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        if (mc.isPlaying) mc.pause() else mc.play()
    }

    fun seekTo(positionMs: Long) {
        val mc = controller ?: return
        val clamped = positionMs.coerceAtLeast(0L)
        mc.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped) }
    }

    fun next() {
        val mc = controller ?: return
        mc.volume = 1f
        if (mc.hasNextMediaItem()) {
            mc.seekToNextMediaItem()
        } else if (mc.mediaItemCount > 0) {
            mc.seekTo(0, 0L)
        }
        mc.play()
    }

    fun previous() {
        val mc = controller ?: return
        mc.volume = 1f
        if (mc.currentPosition > 3500L) {
            mc.seekTo(0L)
        } else if (mc.hasPreviousMediaItem()) {
            mc.seekToPreviousMediaItem()
        } else {
            mc.seekTo(0L)
        }
        mc.play()
    }

    fun toggleShuffle() {
        val mc = controller ?: return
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
            }
        }
    }

    private fun attachPlayerListeners(mc: MediaController) {
        mc.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying) }
                scope.launch { WidgetSnapshotUpdater.syncFromAppAndRefreshAll(context) }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                crossfadeTriggeredForIndex = -1
                mc.volume = 1f
                val songId = mediaItem?.mediaId?.toLongOrNull()
                val resolved = songId?.let { songLookup[it] }
                val idx = mc.currentMediaItemIndex
                _state.update { state ->
                    val fallback = state.queue.getOrNull(idx)
                    val activeSong = resolved ?: fallback
                    state.copy(
                        currentSong = activeSong,
                        currentIndex = idx,
                        durationMs = activeSong?.durationMs ?: mc.duration.coerceAtLeast(0L),
                        positionMs = 0L,
                    )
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
        _state.update {
            it.copy(
                currentSong = activeSong ?: it.currentSong,
                currentIndex = mc.currentMediaItemIndex,
                isPlaying = mc.isPlaying,
                positionMs = mc.currentPosition.coerceAtLeast(0L),
                durationMs = mc.duration.takeIf { d -> d > 0 } ?: activeSong?.durationMs ?: 0L,
                shuffleEnabled = mc.shuffleModeEnabled,
                repeatMode = mc.repeatMode,
            )
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            var tick = 0
            while (isActive) {
                val mc = controller
                if (mc != null) {
                    val pos = mc.currentPosition.coerceAtLeast(0L)
                    val dur = mc.duration.takeIf { d -> d > 0 } ?: _state.value.currentSong?.durationMs ?: 0L
                    val playing = mc.isPlaying

                    // Smooth crossfade volume ramp near track end when crossfade > 0
                    if (playing && dur > 12_000L && mc.hasNextMediaItem()) {
                        val crossfadeSec = audioSettingsStore.settingsFlow.first().crossfadeSeconds
                        if (crossfadeSec > 0) {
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
                    }

                    val amp = if (playing) eightDAudioProcessor.currentAmplitude else 0.05f
                    val angle = eightDAudioProcessor.currentAngleRadians
                    val bars = buildWaveformBars(amp, tick, playing)

                    _state.update {
                        it.copy(
                            isPlaying = playing,
                            positionMs = pos,
                            durationMs = dur,
                            eightDAngleRadians = angle,
                            waveformBars = bars,
                        )
                    }
                    if (playing && tick % 20 == 0) {
                        WidgetSnapshotUpdater.syncFromAppAndRefreshAll(context)
                    }
                }
                tick++
                delay(90L)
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
            val wave1 = sin((tick * 0.35 + idx * 0.55) % (2.0 * PI)).toFloat()
            val wave2 = sin((tick * 0.22 - idx * 0.85) % (2.0 * PI)).toFloat()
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
