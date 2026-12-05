package com.aureiq.vemotrix.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val VemotrixDarkColors = darkColorScheme(
    primary = PrimaryElectricViolet,
    secondary = AccentNeonMagenta,
    tertiary = GlowHighlight,
    background = BackgroundPitch,
    surface = SurfaceDark,
    surfaceVariant = ElevatedCard,
    outline = SubtleBorder,
    onPrimary = PrimaryText,
    onSecondary = PrimaryText,
    onBackground = PrimaryText,
    onSurface = PrimaryText,
    onSurfaceVariant = MutedText
)

@Composable
fun VemotrixTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VemotrixDarkColors,
        content = content
    )
}
