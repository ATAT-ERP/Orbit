package com.example.orbit.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Tema claro fijo: no usa el modo oscuro ni los colores del fondo de pantalla del celular
private val LightColorScheme = lightColorScheme(
    primary = PrimaryRed,
    onPrimary = Color.White,
    primaryContainer = AccentBackground,
    onPrimaryContainer = TextPrimary,
    secondary = TextSecondary,
    onSecondary = Color.White,
    secondaryContainer = Border,
    onSecondaryContainer = TextPrimary,
    tertiary = Accent,
    onTertiary = Color.White,
    tertiaryContainer = AccentBackground,
    onTertiaryContainer = TextPrimary,
    background = Background,
    onBackground = TextPrimary,
    surface = Surface,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceDisabled,
    onSurfaceVariant = TextSecondary,
    surfaceTint = Surface,
    error = Accent,
    onError = Color.White,
    errorContainer = DangerBackground,
    onErrorContainer = TextPrimary,
    outline = Border,
    outlineVariant = Border,
    surfaceBright = Surface,
    surfaceDim = SurfaceDisabled,
    surfaceContainerLowest = Surface,
    surfaceContainerLow = Surface,
    surfaceContainer = Surface,
    surfaceContainerHigh = Surface,
    surfaceContainerHighest = Surface
)

@Composable
fun OrbitTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}