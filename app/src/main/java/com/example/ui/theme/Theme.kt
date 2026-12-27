package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val EdgeDarkColorScheme = darkColorScheme(
    primary = AmberPrimary,
    onPrimary = MatteBackground,
    primaryContainer = AmberMuted,
    onPrimaryContainer = TextPrimary,
    secondary = AmberCopper,
    onSecondary = MatteBackground,
    secondaryContainer = SurfaceElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = AmberGlow,
    onTertiary = MatteBackground,
    background = MatteBackground,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = MatteBackground,
    surfaceContainerLow = SurfaceCard,
    surfaceContainer = SurfaceElevated,
    surfaceContainerHigh = SurfaceHighlight,
    outline = BorderSubtle,
    outlineVariant = BorderSubtle,
    error = StatusError,
    onError = TextPrimary,
)

private val EdgeShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun EdgeMusicTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = EdgeDarkColorScheme,
        typography = EdgeTypography,
        shapes = EdgeShapes,
        content = content,
    )
}
