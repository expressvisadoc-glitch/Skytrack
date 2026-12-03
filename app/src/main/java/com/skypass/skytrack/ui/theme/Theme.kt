package com.skypass.skytrack.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/**
 * SkyTrack theme from the Figma design: light or dark follows the phone. Material components get a colour scheme
 * built from the same tokens, so dialogs, text fields and menus match the custom components.
 */
@Composable
fun SkyTrackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val sky = if (darkTheme) DarkSkyColors else LightSkyColors
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = sky.red, onPrimary = sky.onRed, primaryContainer = sky.redSoft, onPrimaryContainer = sky.text,
            secondary = sky.ink, onSecondary = sky.onInk,
            background = sky.bg, onBackground = sky.text,
            surface = sky.surface, onSurface = sky.text, surfaceVariant = sky.surface2, onSurfaceVariant = sky.text2,
            surfaceContainer = sky.surface, surfaceContainerHigh = sky.surface, surfaceContainerHighest = sky.surface2,
            outline = sky.border, outlineVariant = sky.border, error = sky.red, onError = sky.onRed
        )
    } else {
        lightColorScheme(
            primary = sky.red, onPrimary = sky.onRed, primaryContainer = sky.redSoft, onPrimaryContainer = sky.text,
            secondary = sky.ink, onSecondary = sky.onInk,
            background = sky.bg, onBackground = sky.text,
            surface = sky.surface, onSurface = sky.text, surfaceVariant = sky.surface2, onSurfaceVariant = sky.text2,
            surfaceContainer = sky.surface, surfaceContainerHigh = sky.surface, surfaceContainerHighest = sky.surface2,
            outline = sky.border, outlineVariant = sky.border, error = sky.red, onError = sky.onRed
        )
    }
    CompositionLocalProvider(LocalSkyColors provides sky) {
        MaterialTheme(colorScheme = scheme, typography = Typography, content = content)
    }
}

object SkyTheme {
    val colors: SkyColors
        @Composable @ReadOnlyComposable get() = LocalSkyColors.current
}
