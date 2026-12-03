package com.skypass.skytrack.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * SkyTrack colour tokens, named as in the Figma design ("SkyTrack Employee App — Mobile").
 * Screens read them through [SkyTheme.colors] so light and dark follow the phone's setting.
 */
@Immutable
data class SkyColors(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val border: Color,
    val text: Color,
    val text2: Color,
    val text3: Color,
    val ink: Color,
    val onInk: Color,
    val red: Color,
    val onRed: Color,
    val redSoft: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val isDark: Boolean
)

val LightSkyColors = SkyColors(
    bg = Color(0xFFF5F5F5),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFF5F5F5),
    border = Color(0xFFE8E8E8),
    text = Color(0xFF151515),
    text2 = Color(0xFF777777),
    text3 = Color(0xFFB5B5B5),
    ink = Color(0xFF151515),
    onInk = Color(0xFFFFFFFF),
    red = Color(0xFFD92332),
    onRed = Color(0xFFFFFFFF),
    redSoft = Color(0xFFFCE9EB),
    success = Color(0xFF16865A),
    successSoft = Color(0xFFE5F4EE),
    warning = Color(0xFFD68A18),
    warningSoft = Color(0xFFFBF1DF),
    isDark = false
)

val DarkSkyColors = SkyColors(
    bg = Color(0xFF0D0D0D),
    surface = Color(0xFF1A1A1A),
    surface2 = Color(0xFF262626),
    border = Color(0xFF2E2E2E),
    text = Color(0xFFF5F5F5),
    text2 = Color(0xFFA3A3A3),
    text3 = Color(0xFF5C5C5C),
    ink = Color(0xFFF5F5F5),
    onInk = Color(0xFF151515),
    red = Color(0xFFE5404D),
    onRed = Color(0xFFFFFFFF),
    redSoft = Color(0xFF3A1519),
    success = Color(0xFF3DBE8B),
    successSoft = Color(0xFF12301F),
    warning = Color(0xFFEBA83E),
    warningSoft = Color(0xFF3A2A0E),
    isDark = true
)

/** The punch clock card on Home is dark in both themes */
val HeroColors = DarkSkyColors

/** Glass fill and edge used on the dark punch clock (badge, break button) */
val HeroGlass = Color(0x14FFFFFF)
val HeroGlassBorder = Color(0x29FFFFFF)

val LocalSkyColors = staticCompositionLocalOf { LightSkyColors }
