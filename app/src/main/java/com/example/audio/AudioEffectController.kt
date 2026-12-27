package com.example.audio

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import com.example.model.AudioSettingsState
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * Wraps Android AudioEffect DSP modules (Equalizer, BassBoost, Virtualizer, LoudnessEnhancer)
 * attached to ExoPlayer's active audioSessionId, mapping our 10-band curve onto hardware bands.
 */
class AudioEffectController {

    private var currentSessionId: Int = 0
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    private val bandCenterFreqsHz = floatArrayOf(
        31f, 62f, 125f, 250f, 500f, 1000f, 2000f, 4000f, 8000f, 16000f
    )

    fun attachToSession(audioSessionId: Int, settings: AudioSettingsState) {
        if (audioSessionId == 0 || audioSessionId == currentSessionId) {
            applySettings(settings)
            return
        }
        release()
        currentSessionId = audioSessionId

        runCatching {
            equalizer = Equalizer(0, audioSessionId)
        }
        runCatching {
            bassBoost = BassBoost(0, audioSessionId)
        }
        runCatching {
            virtualizer = Virtualizer(0, audioSessionId)
        }
        runCatching {
            loudnessEnhancer = LoudnessEnhancer(audioSessionId)
        }
        applySettings(settings)
    }

    fun applySettings(settings: AudioSettingsState) {
        equalizer?.let { eq ->
            runCatching {
                eq.enabled = settings.eqEnabled
                val numBands = eq.numberOfBands.toInt()
                val range = eq.bandLevelRange
                val minMb = range[0].toFloat()
                val maxMb = range[1].toFloat()

                for (b in 0 until numBands) {
                    val centerHz = (eq.getCenterFreq(b.toShort()) / 1000f).coerceAtLeast(20f)
                    val targetDb = interpolate10BandDb(centerHz, settings.eqBandsDb)
                    // Map -12..+12 dB onto device bandLevelRange (typically -1500..+1500 mB)
                    val normalized = (targetDb / 12f).coerceIn(-1f, 1f)
                    val targetMb = if (normalized >= 0f) {
                        normalized * maxMb
                    } else {
                        -normalized * minMb
                    }
                    eq.setBandLevel(b.toShort(), targetMb.roundToInt().toShort())
                }
            }
        }

        bassBoost?.let { bb ->
            runCatching {
                val strength = settings.bassBoostStrength.coerceIn(0, 1000)
                bb.enabled = strength > 0
                if (bb.strengthSupported) {
                    bb.setStrength(strength.toShort())
                }
            }
        }

        virtualizer?.let { virt ->
            runCatching {
                val enabled = settings.spatialAudioEnabled || settings.eightDEnabled
                virt.enabled = enabled
                if (virt.strengthSupported) {
                    val strength = when {
                        settings.spatialAudioEnabled && settings.eightDEnabled -> 850
                        settings.spatialAudioEnabled -> 750
                        settings.eightDEnabled -> 420
                        else -> 0
                    }
                    virt.setStrength(strength.toShort())
                }
            }
        }

        loudnessEnhancer?.let { le ->
            runCatching {
                le.enabled = settings.volumeNormalizationEnabled
                if (settings.volumeNormalizationEnabled) {
                    le.setTargetGain(250) // Gentle +2.5 dB loudness leveling
                }
            }
        }
    }

    private fun interpolate10BandDb(targetHz: Float, gainsDb: List<Float>): Float {
        if (gainsDb.size != 10) return 0f
        if (targetHz <= bandCenterFreqsHz.first()) return gainsDb.first()
        if (targetHz >= bandCenterFreqsHz.last()) return gainsDb.last()

        val logTarget = ln(targetHz)
        for (i in 0 until bandCenterFreqsHz.size - 1) {
            val f0 = bandCenterFreqsHz[i]
            val f1 = bandCenterFreqsHz[i + 1]
            if (targetHz in f0..f1) {
                val t = (logTarget - ln(f0)) / (ln(f1) - ln(f0))
                return gainsDb[i] + (gainsDb[i + 1] - gainsDb[i]) * t
            }
        }
        return 0f
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
        currentSessionId = 0
    }
}
