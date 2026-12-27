package com.example.widgets

import android.content.Context
import android.content.Intent
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import com.example.EdgeMusicApp
import com.example.MainActivity
import com.example.model.EqPreset
import com.example.model.LrcParser
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

object WidgetIntentExtras {
    const val EXTRA_DESTINATION = "edge_widget_destination"
    const val EXTRA_AUTO_PLAY_FILTER = "edge_widget_autoplay_filter"

    const val DEST_HOME = "home"
    const val DEST_NOW_PLAYING = "now_playing"
    const val DEST_LIVE_LYRICS = "live_lyrics"
    const val DEST_SOUND_SETTINGS = "sound_settings"
    const val DEST_LIBRARY = "library"
    const val DEST_SETTINGS = "settings"

    const val FILTER_ALL = "all"
    const val FILTER_RECENT = "recent"
    const val FILTER_LOSSLESS = "lossless"
    const val FILTER_FAVORITES = "favorites"

    fun buildOpenScreenIntent(
        context: Context,
        destination: String,
        autoPlayFilter: String? = null,
    ): Intent {
        return Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_DESTINATION, destination)
            if (autoPlayFilter != null) {
                putExtra(EXTRA_AUTO_PLAY_FILTER, autoPlayFilter)
            }
        }
    }
}

object WidgetSnapshotUpdater {

    suspend fun syncFromAppAndRefreshAll(context: Context) {
        val app = context.applicationContext as? EdgeMusicApp ?: return
        val container = app.container
        val playback = container.playbackManager.state.value
        val settings = container.audioSettingsStore.settingsFlow.first()
        val favIds = container.playlistRepository.favoriteIds.first()

        val song = playback.currentSong
        val existing = WidgetStateStore.readSnapshot(context)

        var prevLine = ""
        var activeLine = existing.activeLyric
        var nextLine = ""
        var lyricsBadge = existing.lyricsSourceBadge

        if (song != null) {
            val cached = container.database.lyricsDao().getLyrics(song.normalizedLyricsKey)
            val parsed = LrcParser.parse(cached?.syncedLyrics)
            if (parsed.isNotEmpty()) {
                val activeIdx = LrcParser.activeLineIndex(parsed, playback.positionMs)
                prevLine = if (activeIdx > 0) parsed[activeIdx - 1].text else ""
                activeLine = parsed.getOrNull(activeIdx.coerceAtLeast(0))?.text ?: "Instrumental..."
                nextLine = parsed.getOrNull(activeIdx + 1)?.text ?: ""
                lyricsBadge = cached?.source ?: "LRCLIB"
            } else if (!cached?.plainLyrics.isNullOrBlank()) {
                val firstLines = cached!!.plainLyrics!!.lines().filter { it.isNotBlank() }
                prevLine = ""
                activeLine = firstLines.firstOrNull() ?: "Plain lyrics available"
                nextLine = firstLines.getOrNull(1) ?: ""
                lyricsBadge = "PLAIN LYRICS"
            } else {
                prevLine = ""
                activeLine = "Tap to sync live lyrics from LRCLIB"
                nextLine = ""
                lyricsBadge = "TIME-SYNCED · LRCLIB"
            }
        }

        val sleepMin = playback.sleepTimerRemainingMs
            ?.let { ((it + 59_999L) / 60_000L).toInt().coerceAtLeast(1) } ?: 0

        val updated = existing.copy(
            songId = song?.id ?: existing.songId,
            title = song?.title ?: existing.title,
            artist = song?.artist ?: existing.artist,
            albumArtUri = song?.albumArtUri?.toString() ?: existing.albumArtUri,
            qualityBadge = song?.qualityBadge?.label ?: settings.qualityMode.label,
            isPlaying = playback.isPlaying,
            shuffleEnabled = playback.shuffleEnabled,
            isFavorite = song != null && song.id in favIds,
            prevLyric = prevLine,
            activeLyric = activeLine,
            nextLyric = nextLine,
            lyricsSourceBadge = lyricsBadge,
            eightDEnabled = settings.eightDEnabled,
            spatialEnabled = settings.spatialAudioEnabled,
            eqEnabled = settings.eqEnabled,
            eqPresetName = settings.eqPreset.displayName,
            bassBoostPercent = (settings.bassBoostStrength / 10f).roundToInt(),
            smartFilterEnabled = settings.smartMusicFilterEnabled,
            favoritesCount = favIds.size,
            sleepTimerMinutesLeft = sleepMin,
            playbackSpeed = settings.playbackSpeed,
        )

        WidgetStateStore.writeSnapshot(context, updated)
        updateAllSixWidgets(context)
    }

    suspend fun updateLibraryCountsAndRefresh(
        context: Context,
        totalSongs: Int,
        losslessSongs: Int,
        filteredOutCount: Int,
    ) {
        val current = WidgetStateStore.readSnapshot(context)
        WidgetStateStore.writeSnapshot(
            context,
            current.copy(
                totalSongsCount = totalSongs,
                losslessSongsCount = losslessSongs,
                filteredOutCount = filteredOutCount,
            )
        )
        updateAllSixWidgets(context)
    }

    suspend fun updateAllSixWidgets(context: Context) {
        val manager = GlanceAppWidgetManager(context)
        val widgets = listOf(
            NowPlayingPillWidget(),
            VinylHeroPlayerWidget(),
            LiveLyricsWidget(),
            EightDAudioDspWidget(),
            QuickMixesWidget(),
            SmartFilterSleepWidget(),
        )
        widgets.forEach { widget ->
            runCatching {
                val ids = manager.getGlanceIds(widget::class.java)
                ids.forEach { id ->
                    updateAppWidgetState(context, id) { prefs ->
                        prefs[androidx.datastore.preferences.core.longPreferencesKey("rev")] =
                            System.currentTimeMillis()
                    }
                }
                widget.updateAll(context)
            }
        }
    }
}

class TogglePlayPauseAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as? EdgeMusicApp ?: return
        app.container.playbackManager.connect()
        val pm = app.container.playbackManager
        if (pm.state.value.currentSong != null) {
            pm.togglePlayPause()
        } else {
            val scan = app.container.musicLibraryRepository.scanDeviceLibrary(
                app.container.audioSettingsStore.settingsFlow.first().smartMusicFilterEnabled
            )
            scan.songs.firstOrNull()?.let { firstSong ->
                pm.updateCatalogLookup(scan.songs)
                pm.playSong(firstSong, scan.songs)
            }
        }
        WidgetSnapshotUpdater.syncFromAppAndRefreshAll(context)
    }
}

class NextTrackAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as? EdgeMusicApp ?: return
        app.container.playbackManager.connect()
        app.container.playbackManager.next()
        WidgetSnapshotUpdater.syncFromAppAndRefreshAll(context)
    }
}

class PreviousTrackAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as? EdgeMusicApp ?: return
        app.container.playbackManager.connect()
        app.container.playbackManager.previous()
        WidgetSnapshotUpdater.syncFromAppAndRefreshAll(context)
    }
}

class ToggleShuffleAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as? EdgeMusicApp ?: return
        app.container.playbackManager.connect()
        app.container.playbackManager.toggleShuffle()
        WidgetSnapshotUpdater.syncFromAppAndRefreshAll(context)
    }
}

class ToggleFavoriteWidgetAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as? EdgeMusicApp ?: return
        val songId = app.container.playbackManager.state.value.currentSong?.id
            ?: WidgetStateStore.readSnapshot(context).songId
        if (songId > 0L) {
            val favs = app.container.playlistRepository.favoriteIds.first()
            app.container.playlistRepository.toggleFavorite(songId, songId in favs)
        }
        WidgetSnapshotUpdater.syncFromAppAndRefreshAll(context)
    }
}

class ToggleEightDWidgetAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as? EdgeMusicApp ?: return
        val store = app.container.audioSettingsStore
        val current = store.settingsFlow.first()
        store.setEightDEnabled(!current.eightDEnabled)
        WidgetSnapshotUpdater.syncFromAppAndRefreshAll(context)
    }
}

class ToggleSpatialWidgetAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as? EdgeMusicApp ?: return
        val store = app.container.audioSettingsStore
        val current = store.settingsFlow.first()
        store.setSpatialAudioEnabled(!current.spatialAudioEnabled)
        WidgetSnapshotUpdater.syncFromAppAndRefreshAll(context)
    }
}

class CycleEqPresetWidgetAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as? EdgeMusicApp ?: return
        val store = app.container.audioSettingsStore
        val current = store.settingsFlow.first()
        val presets = listOf(EqPreset.FLAT, EqPreset.BASS_BOOST, EqPreset.VOCAL, EqPreset.ACOUSTIC, EqPreset.ELECTRONIC)
        val nextIdx = (presets.indexOf(current.eqPreset) + 1) % presets.size
        store.setEqEnabled(true)
        store.applyEqPreset(presets[nextIdx])
        WidgetSnapshotUpdater.syncFromAppAndRefreshAll(context)
    }
}

class ToggleSmartFilterWidgetAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as? EdgeMusicApp ?: return
        val store = app.container.audioSettingsStore
        val current = store.settingsFlow.first()
        store.setSmartFilterEnabled(!current.smartMusicFilterEnabled)
        WidgetSnapshotUpdater.syncFromAppAndRefreshAll(context)
    }
}

class SetSleepTimerWidgetAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as? EdgeMusicApp ?: return
        val mins = parameters[PARAM_MINUTES] ?: 0
        app.container.playbackManager.startSleepTimer(mins)
        WidgetSnapshotUpdater.syncFromAppAndRefreshAll(context)
    }

    companion object {
        val PARAM_MINUTES = ActionParameters.Key<Int>("sleep_minutes")
    }
}
