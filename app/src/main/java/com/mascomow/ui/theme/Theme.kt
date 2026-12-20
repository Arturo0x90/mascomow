package com.mascomow.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = GreenPrimary,
    onPrimary = GreenOnPrimary,
    primaryContainer = GreenPrimaryContainer,
    onPrimaryContainer = GreenOnPrimaryContainer,
    secondary = EarthSecondary,
    secondaryContainer = EarthSecondaryContainer,
    tertiary = SunTertiary,
    tertiaryContainer = SunTertiaryContainer,
    background = MeadowBackground,
    surface = MeadowBackground,
    error = ErrorRed,
)

private val DarkColors = darkColorScheme(
    primary = GreenPrimaryDark,
    primaryContainer = GreenPrimaryContainerDark,
    secondary = EarthSecondaryDark,
    secondaryContainer = EarthSecondaryContainerDark,
    tertiary = SunTertiaryDark,
    background = NightBackground,
    surface = NightBackground,
)

/**
 * Tema Material 3 de la app.
 * DECISIÓN: no usamos colores dinámicos (Android 12+) para que la marca verde MASCOMOW sea siempre la misma.
 */
@Composable
fun MascomowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
