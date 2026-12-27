package com.example.model

enum class EqPreset(val displayName: String, val gainsDb: List<Float>) {
    FLAT("Flat", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
    BASS_BOOST("Bass Boost", listOf(7.5f, 6.5f, 5.0f, 2.5f, 0.5f, 0f, 0.5f, 1.5f, 2.0f, 2.5f)),
    VOCAL("Vocal", listOf(-2.0f, -1.5f, 0f, 2.0f, 4.5f, 5.5f, 4.5f, 2.5f, 1.0f, 0f)),
    ACOUSTIC("Acoustic", listOf(3.0f, 2.5f, 1.5f, 1.0f, 2.0f, 2.5f, 3.5f, 4.0f, 3.0f, 2.0f)),
    ELECTRONIC("Electronic", listOf(5.5f, 4.5f, 2.0f, 0f, -1.5f, 0.5f, 2.5f, 4.0f, 5.0f, 5.5f)),
    CUSTOM("Custom", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
}

enum class AudioQualityMode(val label: String, val specLabel: String) {
    HIGH("High", "AAC / MP3 · 320 kbps"),
    LOSSLESS("Lossless", "16-bit / 44.1kHz"),
    HI_RES_LOSSLESS("Hi-Res Lossless", "24-bit / 192kHz"),
}

val EQ_BAND_LABELS = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")

data class AudioSettingsState(
    val smartMusicFilterEnabled: Boolean = true,
    val eqEnabled: Boolean = true,
    val eqPreset: EqPreset = EqPreset.BASS_BOOST,
    val eqBandsDb: List<Float> = EqPreset.BASS_BOOST.gainsDb,
    val bassBoostStrength: Int = 450, // 0..1000
    val eightDEnabled: Boolean = false,
    val eightDRotationSeconds: Float = 9.0f, // 4..18s full 360 orbit
    val spatialAudioEnabled: Boolean = false,
    val directDacOutputEnabled: Boolean = true,
    val volumeNormalizationEnabled: Boolean = true,
    val qualityMode: AudioQualityMode = AudioQualityMode.HI_RES_LOSSLESS,
    val crossfadeSeconds: Int = 3, // 0..10s
    val playbackSpeed: Float = 1.0f, // 0.5..2.0
)
