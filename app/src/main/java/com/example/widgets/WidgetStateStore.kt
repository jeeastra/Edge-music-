package com.example.widgets

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.widgetSnapshotStore: DataStore<Preferences> by preferencesDataStore(name = "edge_widget_snapshot")

data class EdgeWidgetSnapshot(
    val songId: Long = -1L,
    val title: String = "Midnight Echoes",
    val artist: String = "Tap to select a track",
    val albumArtUri: String? = null,
    val qualityBadge: String = "Hi-Res Lossless",
    val isPlaying: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val isFavorite: Boolean = false,
    val prevLyric: String = "",
    val activeLyric: String = "Play a song to stream live synced lyrics",
    val nextLyric: String = "",
    val lyricsSourceBadge: String = "TIME-SYNCED · LRCLIB",
    val eightDEnabled: Boolean = false,
    val spatialEnabled: Boolean = false,
    val eqEnabled: Boolean = true,
    val eqPresetName: String = "Bass Boost",
    val bassBoostPercent: Int = 45,
    val smartFilterEnabled: Boolean = true,
    val totalSongsCount: Int = 0,
    val losslessSongsCount: Int = 0,
    val favoritesCount: Int = 0,
    val filteredOutCount: Int = 0,
    val sleepTimerMinutesLeft: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val revision: Long = 0L,
)

object WidgetStateStore {
    private object Keys {
        val SONG_ID = longPreferencesKey("w_song_id")
        val TITLE = stringPreferencesKey("w_title")
        val ARTIST = stringPreferencesKey("w_artist")
        val ALBUM_ART_URI = stringPreferencesKey("w_album_art_uri")
        val QUALITY_BADGE = stringPreferencesKey("w_quality_badge")
        val IS_PLAYING = booleanPreferencesKey("w_is_playing")
        val SHUFFLE = booleanPreferencesKey("w_shuffle")
        val IS_FAVORITE = booleanPreferencesKey("w_is_favorite")
        val PREV_LYRIC = stringPreferencesKey("w_prev_lyric")
        val ACTIVE_LYRIC = stringPreferencesKey("w_active_lyric")
        val NEXT_LYRIC = stringPreferencesKey("w_next_lyric")
        val LYRICS_BADGE = stringPreferencesKey("w_lyrics_badge")
        val EIGHT_D = booleanPreferencesKey("w_eight_d")
        val SPATIAL = booleanPreferencesKey("w_spatial")
        val EQ_ENABLED = booleanPreferencesKey("w_eq_enabled")
        val EQ_PRESET = stringPreferencesKey("w_eq_preset")
        val BASS_BOOST = intPreferencesKey("w_bass_boost")
        val SMART_FILTER = booleanPreferencesKey("w_smart_filter")
        val TOTAL_SONGS = intPreferencesKey("w_total_songs")
        val LOSSLESS_SONGS = intPreferencesKey("w_lossless_songs")
        val FAVORITES_COUNT = intPreferencesKey("w_favorites_count")
        val FILTERED_OUT = intPreferencesKey("w_filtered_out")
        val SLEEP_TIMER_MIN = intPreferencesKey("w_sleep_timer_min")
        val PLAYBACK_SPEED = floatPreferencesKey("w_playback_speed")
        val REVISION = longPreferencesKey("w_revision")
    }

    suspend fun readSnapshot(context: Context): EdgeWidgetSnapshot {
        return context.widgetSnapshotStore.data.map { prefs ->
            EdgeWidgetSnapshot(
                songId = prefs[Keys.SONG_ID] ?: -1L,
                title = prefs[Keys.TITLE] ?: "No Track Playing",
                artist = prefs[Keys.ARTIST] ?: "Edge music · Tap to play",
                albumArtUri = prefs[Keys.ALBUM_ART_URI]?.takeIf { it.isNotBlank() },
                qualityBadge = prefs[Keys.QUALITY_BADGE] ?: "Hi-Res Lossless",
                isPlaying = prefs[Keys.IS_PLAYING] ?: false,
                shuffleEnabled = prefs[Keys.SHUFFLE] ?: false,
                isFavorite = prefs[Keys.IS_FAVORITE] ?: false,
                prevLyric = prefs[Keys.PREV_LYRIC] ?: "",
                activeLyric = prefs[Keys.ACTIVE_LYRIC] ?: "Play a track to see time-synced lyrics",
                nextLyric = prefs[Keys.NEXT_LYRIC] ?: "",
                lyricsSourceBadge = prefs[Keys.LYRICS_BADGE] ?: "TIME-SYNCED · LRCLIB",
                eightDEnabled = prefs[Keys.EIGHT_D] ?: false,
                spatialEnabled = prefs[Keys.SPATIAL] ?: false,
                eqEnabled = prefs[Keys.EQ_ENABLED] ?: true,
                eqPresetName = prefs[Keys.EQ_PRESET] ?: "Bass Boost",
                bassBoostPercent = prefs[Keys.BASS_BOOST] ?: 45,
                smartFilterEnabled = prefs[Keys.SMART_FILTER] ?: true,
                totalSongsCount = prefs[Keys.TOTAL_SONGS] ?: 0,
                losslessSongsCount = prefs[Keys.LOSSLESS_SONGS] ?: 0,
                favoritesCount = prefs[Keys.FAVORITES_COUNT] ?: 0,
                filteredOutCount = prefs[Keys.FILTERED_OUT] ?: 0,
                sleepTimerMinutesLeft = prefs[Keys.SLEEP_TIMER_MIN] ?: 0,
                playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
                revision = prefs[Keys.REVISION] ?: 0L,
            )
        }.first()
    }

    suspend fun writeSnapshot(context: Context, snapshot: EdgeWidgetSnapshot) {
        context.widgetSnapshotStore.edit { prefs ->
            prefs[Keys.SONG_ID] = snapshot.songId
            prefs[Keys.TITLE] = snapshot.title
            prefs[Keys.ARTIST] = snapshot.artist
            prefs[Keys.ALBUM_ART_URI] = snapshot.albumArtUri ?: ""
            prefs[Keys.QUALITY_BADGE] = snapshot.qualityBadge
            prefs[Keys.IS_PLAYING] = snapshot.isPlaying
            prefs[Keys.SHUFFLE] = snapshot.shuffleEnabled
            prefs[Keys.IS_FAVORITE] = snapshot.isFavorite
            prefs[Keys.PREV_LYRIC] = snapshot.prevLyric
            prefs[Keys.ACTIVE_LYRIC] = snapshot.activeLyric
            prefs[Keys.NEXT_LYRIC] = snapshot.nextLyric
            prefs[Keys.LYRICS_BADGE] = snapshot.lyricsSourceBadge
            prefs[Keys.EIGHT_D] = snapshot.eightDEnabled
            prefs[Keys.SPATIAL] = snapshot.spatialEnabled
            prefs[Keys.EQ_ENABLED] = snapshot.eqEnabled
            prefs[Keys.EQ_PRESET] = snapshot.eqPresetName
            prefs[Keys.BASS_BOOST] = snapshot.bassBoostPercent
            prefs[Keys.SMART_FILTER] = snapshot.smartFilterEnabled
            prefs[Keys.TOTAL_SONGS] = snapshot.totalSongsCount
            prefs[Keys.LOSSLESS_SONGS] = snapshot.losslessSongsCount
            prefs[Keys.FAVORITES_COUNT] = snapshot.favoritesCount
            prefs[Keys.FILTERED_OUT] = snapshot.filteredOutCount
            prefs[Keys.SLEEP_TIMER_MIN] = snapshot.sleepTimerMinutesLeft
            prefs[Keys.PLAYBACK_SPEED] = snapshot.playbackSpeed
            prefs[Keys.REVISION] = System.currentTimeMillis()
        }
    }
}
