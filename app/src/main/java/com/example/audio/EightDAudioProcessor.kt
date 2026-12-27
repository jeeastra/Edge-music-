package com.example.audio

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Real-time PCM AudioProcessor for 8D Binaural Surround soundstage rotation.
 * Modulates stereo azimuth using an LFO with subtle binaural crossfeed and
 * front/rear presence warmth without altering playback speed or pitch.
 */
@OptIn(UnstableApi::class)
class EightDAudioProcessor : BaseAudioProcessor() {

    @Volatile
    var isEnabled: Boolean = false

    @Volatile
    var rotationPeriodSeconds: Float = 9.0f

    @Volatile
    var currentAngleRadians: Float = 0f
        private set

    @Volatile
    var currentAmplitude: Float = 0f
        private set

    private var phase: Double = 0.0

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.channelCount != 2 ||
            (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT &&
                inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT)
        ) {
            return AudioFormat.NOT_SET
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(8000)
        val encoding = inputAudioFormat.encoding
        val outBuffer = replaceOutputBuffer(remaining)

        if (!isEnabled) {
            // Still measure RMS energy lightly for the Live Lyrics waveform visualizer
            var sumSq = 0.0
            var count = 0
            val dup = inputBuffer.slice()
            if (encoding == C.ENCODING_PCM_16BIT) {
                while (dup.remaining() >= 4) {
                    val l = dup.short.toFloat() / 32768f
                    val r = dup.short.toFloat() / 32768f
                    sumSq += (l * l + r * r) * 0.5
                    count++
                }
            } else if (encoding == C.ENCODING_PCM_FLOAT) {
                while (dup.remaining() >= 8) {
                    val l = dup.float
                    val r = dup.float
                    sumSq += (l * l + r * r) * 0.5
                    count++
                }
            }
            if (count > 0) {
                currentAmplitude = sqrt(sumSq / count).toFloat().coerceIn(0f, 1f)
            }
            outBuffer.put(inputBuffer)
            outBuffer.flip()
            return
        }

        val periodSec = rotationPeriodSeconds.coerceIn(4f, 18f).toDouble()
        val phaseStep = (2.0 * PI) / (sampleRate.toDouble() * periodSec)
        var sumSq = 0.0
        var frames = 0

        if (encoding == C.ENCODING_PCM_16BIT) {
            while (inputBuffer.remaining() >= 4) {
                val leftIn = inputBuffer.short.toFloat() / 32768f
                val rightIn = inputBuffer.short.toFloat() / 32768f

                val pan = sin(phase).toFloat()
                val frontBack = cos(phase).toFloat()
                // Constant-power pan across [-0.42, +0.42] half-arc with binaural crossfeed
                val theta = (pan * 0.40f + 0.5f) * (PI.toFloat() * 0.5f)
                val depthAtten = 0.86f + 0.14f * frontBack

                val lGain = cos(theta) * depthAtten
                val rGain = sin(theta) * depthAtten
                val crossfeed = 0.18f

                val outL = ((leftIn * lGain) + (rightIn * crossfeed * (1f - lGain * 0.4f))).coerceIn(-1f, 1f)
                val outR = ((rightIn * rGain) + (leftIn * crossfeed * (1f - rGain * 0.4f))).coerceIn(-1f, 1f)

                outBuffer.putShort((outL * 32767f).toInt().coerceIn(-32768, 32767).toShort())
                outBuffer.putShort((outR * 32767f).toInt().coerceIn(-32768, 32767).toShort())

                sumSq += (abs(outL) + abs(outR)) * 0.5
                frames++
                phase += phaseStep
                if (phase >= 2.0 * PI) phase -= 2.0 * PI
            }
        } else if (encoding == C.ENCODING_PCM_FLOAT) {
            while (inputBuffer.remaining() >= 8) {
                val leftIn = inputBuffer.float
                val rightIn = inputBuffer.float

                val pan = sin(phase).toFloat()
                val frontBack = cos(phase).toFloat()
                val theta = (pan * 0.40f + 0.5f) * (PI.toFloat() * 0.5f)
                val depthAtten = 0.86f + 0.14f * frontBack

                val lGain = cos(theta) * depthAtten
                val rGain = sin(theta) * depthAtten
                val crossfeed = 0.18f

                val outL = ((leftIn * lGain) + (rightIn * crossfeed * (1f - lGain * 0.4f))).coerceIn(-1f, 1f)
                val outR = ((rightIn * rGain) + (leftIn * crossfeed * (1f - rGain * 0.4f))).coerceIn(-1f, 1f)

                outBuffer.putFloat(outL)
                outBuffer.putFloat(outR)

                sumSq += (abs(outL) + abs(outR)) * 0.5
                frames++
                phase += phaseStep
                if (phase >= 2.0 * PI) phase -= 2.0 * PI
            }
        }

        if (inputBuffer.hasRemaining()) {
            outBuffer.put(inputBuffer)
        }
        currentAngleRadians = phase.toFloat()
        if (frames > 0) {
            currentAmplitude = (sumSq / frames).toFloat().coerceIn(0f, 1f)
        }
        outBuffer.flip()
    }

    override fun onFlush() {
        // Preserve phase for smooth continuous rotation across seeks
    }

    override fun onReset() {
        phase = 0.0
        currentAngleRadians = 0f
        currentAmplitude = 0f
    }
}
