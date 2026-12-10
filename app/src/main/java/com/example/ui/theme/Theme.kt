package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val SiriDarkColorScheme = darkColorScheme(
    primary = SiriSystemBlue,
    onPrimary = SiriTextPrimary,
    secondary = SiriOrbCyan,
    onSecondary = SiriBackdropDeep,
    tertiary = SiriOrbMagenta,
    onTertiary = SiriTextPrimary,
    background = SiriBackdropDeep,
    onBackground = SiriTextPrimary,
    surface = SiriGlassCard,
    onSurface = SiriTextPrimary,
    surfaceVariant = SiriGlassCardElevated,
    onSurfaceVariant = SiriTextSecondary,
    outline = SiriGlassBorder,
    error = SiriSystemRed,
    onError = SiriTextPrimary
)

val SiriShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SiriTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SiriDarkColorScheme,
        typography = Typography,
        shapes = SiriShapes,
        content = content
    )
}
