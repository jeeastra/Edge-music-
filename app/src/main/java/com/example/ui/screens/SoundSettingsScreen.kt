package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.audio.PlaybackProgressState
import com.example.audio.PlaybackUiState
import com.example.model.AudioQualityMode
import com.example.model.AudioSettingsState
import com.example.model.EQ_BAND_LABELS
import com.example.model.EqPreset
import com.example.ui.theme.AmberCopper
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.MatteBackground
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun SoundSettingsScreen(
    audioSettings: AudioSettingsState,
    playbackState: PlaybackUiState,
    playbackProgress: PlaybackProgressState,
    onBack: () -> Unit,
    onSetEightDEnabled: (Boolean) -> Unit,
    onSetEightDRotationSeconds: (Float) -> Unit,
    onSetSpatialAudioEnabled: (Boolean) -> Unit,
    onSetQualityMode: (AudioQualityMode) -> Unit,
    onSetEqEnabled: (Boolean) -> Unit,
    onApplyEqPreset: (EqPreset) -> Unit,
    onUpdateEqBand: (Int, Float) -> Unit,
    onSetEqMacroGains: (Float, Float, Float) -> Unit,
    onSetBassBoostStrength: (Int) -> Unit,
    onSetDirectDacEnabled: (Boolean) -> Unit,
    onSetVolumeNormalizationEnabled: (Boolean) -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "8d_orbit")
    val previewAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = (audioSettings.eightDRotationSeconds * 1000).toInt().coerceAtLeast(3000), easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orbit_angle",
    )

    val displayedOrbitAngle = if (playbackState.isPlaying && audioSettings.eightDEnabled) {
        playbackProgress.eightDAngleRadians
    } else {
        previewAngle
    }

    val bassMacro = (audioSettings.eqBandsDb.take(3).average()).toFloat()
    val midMacro = (audioSettings.eqBandsDb.subList(3, 7).average()).toFloat()
    val highMacro = (audioSettings.eqBandsDb.subList(7, 10).average()).toFloat()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBackground),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("sound_settings_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Sound Quality & 8D Audio",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
            }
        }

        // 8D Binaural Surround Hero Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SurfaceCard,
                shape = RoundedCornerShape(20.dp),
            ) {
                Column(
                    modifier = Modifier
                        .border(
                            1.dp,
                            if (audioSettings.eightDEnabled) AmberPrimary.copy(alpha = 0.55f) else BorderSubtle,
                            RoundedCornerShape(20.dp),
                        )
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Headphones,
                            contentDescription = null,
                            tint = AmberPrimary,
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("8D Binaural Surround", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                text = if (audioSettings.eightDEnabled) "360° LFO soundstage active" else "Tap to enable rotating headphone soundstage",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Switch(
                            checked = audioSettings.eightDEnabled,
                            onCheckedChange = onSetEightDEnabled,
                            modifier = Modifier.testTag("eight_d_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MatteBackground,
                                checkedTrackColor = AmberPrimary,
                            ),
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Box(
                        modifier = Modifier.size(164.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        EightDSoundstageRadar(
                            enabled = audioSettings.eightDEnabled,
                            angleRadians = displayedOrbitAngle,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Icon(
                            imageVector = Icons.Filled.Headphones,
                            contentDescription = null,
                            tint = if (audioSettings.eightDEnabled) AmberPrimary else TextSecondary,
                            modifier = Modifier.size(40.dp),
                        )
                    }

                    if (audioSettings.eightDEnabled) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Orbit Speed: ${audioSettings.eightDRotationSeconds.roundToInt()}s per revolution",
                            style = MaterialTheme.typography.labelMedium,
                            color = AmberPrimary,
                        )
                        Slider(
                            value = audioSettings.eightDRotationSeconds,
                            onValueChange = { onSetEightDRotationSeconds(it.roundToInt().toFloat()) },
                            valueRange = 4f..18f,
                            colors = SliderDefaults.colors(
                                thumbColor = AmberPrimary,
                                activeTrackColor = AmberPrimary,
                                inactiveTrackColor = BorderSubtle,
                            ),
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    // Spatial Audio toggle row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.SurroundSound, contentDescription = null, tint = AmberPrimary)
                        Spacer(Modifier.width(10.dp))
                        Text("Spatial Audio (Virtualizer)", style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.weight(1f))
                        Switch(
                            checked = audioSettings.spatialAudioEnabled,
                            onCheckedChange = onSetSpatialAudioEnabled,
                            modifier = Modifier.testTag("spatial_audio_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MatteBackground,
                                checkedTrackColor = AmberPrimary,
                            ),
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Quality Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.HighQuality, contentDescription = null, tint = AmberPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${audioSettings.qualityMode.label} (${audioSettings.qualityMode.specLabel})",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(AudioQualityMode.entries) { mode ->
                            val selected = mode == audioSettings.qualityMode
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onSetQualityMode(mode) }
                                    .testTag("quality_mode_${mode.name}"),
                                color = if (selected) AmberPrimary else SurfaceElevated,
                                shape = RoundedCornerShape(50),
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.White else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 10-Band Equalizer Graph Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SurfaceCard,
                shape = RoundedCornerShape(20.dp),
            ) {
                Column(
                    modifier = Modifier
                        .border(1.dp, BorderSubtle, RoundedCornerShape(20.dp))
                        .padding(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Equalizer, contentDescription = null, tint = AmberPrimary)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("10-Band Equalizer", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                text = "Preset: ${audioSettings.eqPreset.displayName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Switch(
                            checked = audioSettings.eqEnabled,
                            onCheckedChange = onSetEqEnabled,
                            modifier = Modifier.testTag("eq_enabled_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MatteBackground,
                                checkedTrackColor = AmberPrimary,
                            ),
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(EqPreset.entries) { preset ->
                            val selected = preset == audioSettings.eqPreset
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onApplyEqPreset(preset) }
                                    .testTag("eq_preset_${preset.name}"),
                                color = if (selected) AmberPrimary else SurfaceElevated,
                                shape = RoundedCornerShape(50),
                            ) {
                                Text(
                                    text = preset.displayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.White else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Smooth Spline 10-Band EQ Graph
                    TenBandEqCurveGraph(
                        gainsDb = audioSettings.eqBandsDb,
                        enabled = audioSettings.eqEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp),
                    )

                    Spacer(Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        EQ_BAND_LABELS.forEach { freq ->
                            Text(
                                text = freq,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextTertiary,
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Bass / Mid / High Macro Curve Controls
                    EqMacroSlider("Bass (31–125Hz)", bassMacro) { newBass ->
                        onSetEqMacroGains(newBass, midMacro, highMacro)
                    }
                    EqMacroSlider("Mid (250–2kHz)", midMacro) { newMid ->
                        onSetEqMacroGains(bassMacro, newMid, highMacro)
                    }
                    EqMacroSlider("High (4k–16kHz)", highMacro) { newHigh ->
                        onSetEqMacroGains(bassMacro, midMacro, newHigh)
                    }

                    Spacer(Modifier.height(8.dp))
                    Text("Fine-Tune 10 Bands (±12 dB)", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(10) { idx ->
                            Surface(
                                color = SurfaceElevated,
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .width(74.dp)
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = "${EQ_BAND_LABELS[idx]}Hz",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberPrimary,
                                    )
                                    val gain = audioSettings.eqBandsDb.getOrElse(idx) { 0f }
                                    Text(
                                        text = String.format("%+.0fdB", gain),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                    )
                                    Slider(
                                        value = gain,
                                        onValueChange = { onUpdateEqBand(idx, it.roundToInt().toFloat()) },
                                        valueRange = -12f..12f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = AmberPrimary,
                                            activeTrackColor = AmberPrimary,
                                            inactiveTrackColor = BorderSubtle,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bass Boost Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SurfaceCard,
                shape = RoundedCornerShape(18.dp),
            ) {
                Column(
                    modifier = Modifier
                        .border(1.dp, BorderSubtle, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Speaker, contentDescription = null, tint = AmberPrimary)
                        Spacer(Modifier.width(10.dp))
                        Text("Bass Boost", style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                        Text("${(audioSettings.bassBoostStrength / 10)}%", style = MaterialTheme.typography.labelMedium, color = AmberPrimary)
                    }
                    Slider(
                        value = audioSettings.bassBoostStrength.toFloat(),
                        onValueChange = { onSetBassBoostStrength(it.roundToInt()) },
                        valueRange = 0f..1000f,
                        colors = SliderDefaults.colors(
                            thumbColor = TextPrimary,
                            activeTrackColor = AmberPrimary,
                            inactiveTrackColor = BorderSubtle,
                        ),
                    )
                }
            }
        }

        // Direct DAC Output & Volume Normalization Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SurfaceCard,
                shape = RoundedCornerShape(18.dp),
            ) {
                Column(
                    modifier = Modifier
                        .border(1.dp, BorderSubtle, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.HighQuality, contentDescription = null, tint = AmberPrimary)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (audioSettings.directDacOutputEnabled) "Direct DAC Output: Active" else "Direct DAC Output",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    textDecoration = if (audioSettings.directDacOutputEnabled) TextDecoration.Underline else TextDecoration.None,
                                ),
                                color = if (audioSettings.directDacOutputEnabled) TextPrimary else TextSecondary,
                            )
                            Text("Prioritize native float / lossless PCM audio path", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = audioSettings.directDacOutputEnabled,
                            onCheckedChange = onSetDirectDacEnabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MatteBackground,
                                checkedTrackColor = AmberPrimary,
                            ),
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = AmberPrimary)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Volume Normalization", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("Consistent loudness across tracks", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = audioSettings.volumeNormalizationEnabled,
                            onCheckedChange = onSetVolumeNormalizationEnabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MatteBackground,
                                checkedTrackColor = AmberPrimary,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EqMacroSlider(
    label: String,
    valueDb: Float,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Text(String.format("%+.1f dB", valueDb), style = MaterialTheme.typography.labelMedium, color = AmberPrimary)
        }
        Slider(
            value = valueDb.coerceIn(-12f, 12f),
            onValueChange = onValueChange,
            valueRange = -12f..12f,
            colors = SliderDefaults.colors(
                thumbColor = AmberPrimary,
                activeTrackColor = AmberPrimary,
                inactiveTrackColor = BorderSubtle,
            ),
        )
    }
}

@Composable
private fun EightDSoundstageRadar(
    enabled: Boolean,
    angleRadians: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val outerR = size.minDimension * 0.45f
        val midR = outerR * 0.68f
        val innerR = outerR * 0.4f

        val ringColor = if (enabled) AmberGlow else TextTertiary
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    if (enabled) AmberPrimary.copy(alpha = 0.22f) else Color.Transparent,
                    if (enabled) AmberCopper.copy(alpha = 0.12f) else Color.Transparent,
                    Color.Transparent,
                ),
                center = center,
                radius = outerR * 1.1f,
            ),
            radius = outerR * 1.1f,
            center = center,
        )

        drawCircle(color = ringColor.copy(alpha = 0.35f), radius = outerR, center = center, style = Stroke(width = 2.dp.toPx()))
        drawCircle(color = ringColor.copy(alpha = 0.24f), radius = midR, center = center, style = Stroke(width = 1.5.dp.toPx()))
        drawCircle(color = ringColor.copy(alpha = 0.18f), radius = innerR, center = center, style = Stroke(width = 1.dp.toPx()))

        // Crosshair axes
        drawLine(ringColor.copy(alpha = 0.15f), Offset(center.x - outerR, center.y), Offset(center.x + outerR, center.y), strokeWidth = 1.dp.toPx())
        drawLine(ringColor.copy(alpha = 0.15f), Offset(center.x, center.y - outerR), Offset(center.x, center.y + outerR), strokeWidth = 1.dp.toPx())

        // 4 cardinal speaker nodes
        val nodeAngles = listOf(0f, (PI / 2).toFloat(), PI.toFloat(), (3 * PI / 2).toFloat())
        nodeAngles.forEach { a ->
            val p = Offset(center.x + cos(a) * outerR, center.y + sin(a) * outerR)
            drawCircle(color = AmberCopper.copy(alpha = 0.7f), radius = 3.5.dp.toPx(), center = p)
        }

        // Orbiting 8D source marker
        if (enabled) {
            val orbPos = Offset(
                x = center.x + cos(angleRadians) * outerR,
                y = center.y + sin(angleRadians) * outerR,
            )
            drawCircle(color = AmberGlow.copy(alpha = 0.35f), radius = 14.dp.toPx(), center = orbPos)
            drawCircle(color = AmberPrimary, radius = 6.dp.toPx(), center = orbPos)
        }
    }
}

@Composable
private fun TenBandEqCurveGraph(
    gainsDb: List<Float>,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val bands = if (gainsDb.size == 10) gainsDb else List(10) { 0f }
        val w = size.width
        val h = size.height
        val padY = 14.dp.toPx()
        val usableH = (h - padY * 2f).coerceAtLeast(10f)
        val midY = h / 2f

        // Grid lines (+6dB, 0dB, -6dB)
        listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
            val y = padY + usableH * frac
            drawLine(
                color = BorderSubtle.copy(alpha = if (frac == 0.5f) 0.9f else 0.45f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.dp.toPx(),
            )
        }

        val points = bands.mapIndexed { idx, db ->
            val x = (idx.toFloat() / 9f) * w
            val norm = ((-db.coerceIn(-12f, 12f)) + 12f) / 24f
            val y = padY + norm * usableH
            Offset(x, y)
        }

        val splinePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.size - 1) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val cx = (p0.x + p1.x) / 2f
                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
        }

        val fillPath = Path().apply {
            addPath(splinePath)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }

        val strokeBrush = if (enabled) {
            Brush.horizontalGradient(listOf(AmberPrimary, AmberGlow, AmberCopper))
        } else {
            Brush.horizontalGradient(listOf(TextTertiary, TextTertiary))
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    if (enabled) AmberGlow.copy(alpha = 0.28f) else TextTertiary.copy(alpha = 0.1f),
                    Color.Transparent,
                ),
            ),
        )

        if (enabled) {
            drawPath(
                path = splinePath,
                color = AmberGlow.copy(alpha = 0.30f),
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        drawPath(
            path = splinePath,
            brush = strokeBrush,
            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round),
        )

        // Subtle node dots
        points.forEachIndexed { idx, p ->
            drawCircle(
                color = when {
                    !enabled -> TextTertiary
                    idx % 2 == 0 -> AmberPrimary
                    else -> AmberCopper
                },
                radius = 3.dp.toPx(),
                center = p,
            )
        }
        // Center indicator
        drawLine(
            color = BorderSubtle.copy(alpha = 0.2f),
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 0.5.dp.toPx(),
        )
    }
}
