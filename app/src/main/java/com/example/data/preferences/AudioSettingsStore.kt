package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AudioQualityMode
import com.example.model.AudioSettingsState
import com.example.model.EqPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.audioDataStore: DataStore<Preferences> by preferencesDataStore(name = "edge_audio_settings")

class AudioSettingsStore(private val context: Context) {

    private object Keys {
        val SMART_FILTER = booleanPreferencesKey("smart_music_filter")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS = stringPreferencesKey("eq_bands_csv")
        val BASS_BOOST = intPreferencesKey("bass_boost_strength")
        val EIGHT_D_ENABLED = booleanPreferencesKey("eight_d_enabled")
        val EIGHT_D_SPEED = floatPreferencesKey("eight_d_rotation_sec")
        val SPATIAL_ENABLED = booleanPreferencesKey("spatial_audio_enabled")
        val DIRECT_DAC = booleanPreferencesKey("direct_dac_enabled")
        val VOLUME_NORM = booleanPreferencesKey("volume_normalization_enabled")
        val QUALITY_MODE = stringPreferencesKey("quality_mode")
        val CROSSFADE_SEC = intPreferencesKey("crossfade_seconds")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
    }

    val settingsFlow: Flow<AudioSettingsState> = context.audioDataStore.data.map { prefs ->
        val presetName = prefs[Keys.EQ_PRESET] ?: EqPreset.BASS_BOOST.name
        val preset = runCatching { EqPreset.valueOf(presetName) }.getOrDefault(EqPreset.BASS_BOOST)
        val rawBands = prefs[Keys.EQ_BANDS]
        val parsedBands = rawBands
            ?.split(",")
            ?.mapNotNull { it.toFloatOrNull() }
            ?.takeIf { it.size == 10 }
            ?: preset.gainsDb

        val qualityName = prefs[Keys.QUALITY_MODE] ?: AudioQualityMode.HI_RES_LOSSLESS.name
        val quality = runCatching { AudioQualityMode.valueOf(qualityName) }
            .getOrDefault(AudioQualityMode.HI_RES_LOSSLESS)

        AudioSettingsState(
            smartMusicFilterEnabled = prefs[Keys.SMART_FILTER] ?: true,
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: true,
            eqPreset = preset,
            eqBandsDb = parsedBands,
            bassBoostStrength = prefs[Keys.BASS_BOOST] ?: 450,
            eightDEnabled = prefs[Keys.EIGHT_D_ENABLED] ?: false,
            eightDRotationSeconds = prefs[Keys.EIGHT_D_SPEED] ?: 9.0f,
            spatialAudioEnabled = prefs[Keys.SPATIAL_ENABLED] ?: false,
            directDacOutputEnabled = prefs[Keys.DIRECT_DAC] ?: true,
            volumeNormalizationEnabled = prefs[Keys.VOLUME_NORM] ?: true,
            qualityMode = quality,
            crossfadeSeconds = prefs[Keys.CROSSFADE_SEC] ?: 3,
            playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
        )
    }

    suspend fun setSmartFilterEnabled(enabled: Boolean) {
        context.audioDataStore.edit { it[Keys.SMART_FILTER] = enabled }
    }

    suspend fun setEqEnabled(enabled: Boolean) {
        context.audioDataStore.edit { it[Keys.EQ_ENABLED] = enabled }
    }

    suspend fun applyEqPreset(preset: EqPreset) {
        context.audioDataStore.edit { prefs ->
            prefs[Keys.EQ_PRESET] = preset.name
            if (preset != EqPreset.CUSTOM) {
                prefs[Keys.EQ_BANDS] = preset.gainsDb.joinToString(",")
            }
        }
    }

    suspend fun updateEqBand(index: Int, gainDb: Float) {
        context.audioDataStore.edit { prefs ->
            val current = prefs[Keys.EQ_BANDS]
                ?.split(",")
                ?.mapNotNull { it.toFloatOrNull() }
                ?.takeIf { it.size == 10 }
                ?.toMutableList()
                ?: EqPreset.BASS_BOOST.gainsDb.toMutableList()
            if (index in 0..9) {
                current[index] = gainDb.coerceIn(-12f, 12f)
            }
            prefs[Keys.EQ_PRESET] = EqPreset.CUSTOM.name
            prefs[Keys.EQ_BANDS] = current.joinToString(",")
        }
    }

    suspend fun setEqMacroGains(bassDb: Float, midDb: Float, highDb: Float) {
        val bands = listOf(
            bassDb,
            bassDb * 0.9f,
            bassDb * 0.65f,
            (bassDb * 0.3f + midDb * 0.7f),
            midDb,
            midDb,
            (midDb * 0.6f + highDb * 0.4f),
            highDb * 0.75f,
            highDb * 0.95f,
            highDb,
        ).map { it.coerceIn(-12f, 12f) }
        context.audioDataStore.edit { prefs ->
            prefs[Keys.EQ_PRESET] = EqPreset.CUSTOM.name
            prefs[Keys.EQ_BANDS] = bands.joinToString(",")
        }
    }

    suspend fun setBassBoostStrength(strength: Int) {
        context.audioDataStore.edit { it[Keys.BASS_BOOST] = strength.coerceIn(0, 1000) }
    }

    suspend fun setEightDEnabled(enabled: Boolean) {
        context.audioDataStore.edit { it[Keys.EIGHT_D_ENABLED] = enabled }
    }

    suspend fun setEightDRotationSeconds(seconds: Float) {
        context.audioDataStore.edit { it[Keys.EIGHT_D_SPEED] = seconds.coerceIn(4f, 18f) }
    }

    suspend fun setSpatialAudioEnabled(enabled: Boolean) {
        context.audioDataStore.edit { it[Keys.SPATIAL_ENABLED] = enabled }
    }

    suspend fun setDirectDacEnabled(enabled: Boolean) {
        context.audioDataStore.edit { it[Keys.DIRECT_DAC] = enabled }
    }

    suspend fun setVolumeNormalizationEnabled(enabled: Boolean) {
        context.audioDataStore.edit { it[Keys.VOLUME_NORM] = enabled }
    }

    suspend fun setQualityMode(mode: AudioQualityMode) {
        context.audioDataStore.edit { it[Keys.QUALITY_MODE] = mode.name }
    }

    suspend fun setCrossfadeSeconds(seconds: Int) {
        context.audioDataStore.edit { it[Keys.CROSSFADE_SEC] = seconds.coerceIn(0, 10) }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.audioDataStore.edit { it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }
}
