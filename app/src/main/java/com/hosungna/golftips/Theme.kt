package com.hosungna.golftips

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * ShotRead "Masters Emerald & Cream" palette with a high-contrast Sunlight mode.
 * Mirrors Palette in GolfTips/Theme.swift.
 */
data class Palette(
    val bg: Color,
    val card: Color,
    val cardDeep: Color,
    val primary: Color,
    val primaryDeep: Color,
    val primarySoft: Color,
    val onPrimary: Color,
    val gold: Color,
    val onGold: Color,
    val ink: Color,
    val muted: Color,
    val border: Color,
    val danger: Color,
    val skyTop: Color,
    val skyBottom: Color,
    val fair: Color,
    val fairDark: Color,
    val green: Color,
    val greenDark: Color,
    val sunlight: Boolean
)

val CreamPalette = Palette(
    bg = Color(0xFFF8F4E9),
    card = Color(0xFFFFFDF6),
    cardDeep = Color(0xFFF0EAD8),
    primary = Color(0xFF1E5B41),
    primaryDeep = Color(0xFF14432F),
    primarySoft = Color(0xFFE3EFE6),
    onPrimary = Color(0xFFFFFFFF),
    gold = Color(0xFFC29B45),
    onGold = Color(0xFFFFFFFF),
    ink = Color(0xFF1E2A23),
    muted = Color(0xFF6C7A70),
    border = Color(0xFFE1D9C4),
    danger = Color(0xFFB3402F),
    skyTop = Color(0xFFCFE6EE),
    skyBottom = Color(0xFFEAF4F0),
    fair = Color(0xFF7DBB74),
    fairDark = Color(0xFF5E9F5B),
    green = Color(0xFF9CCF7C),
    greenDark = Color(0xFF6FAE5E),
    sunlight = false
)

val SunlightPalette = Palette(
    bg = Color(0xFFFFFFFF),
    card = Color(0xFFFFFFFF),
    cardDeep = Color(0xFFEDEDED),
    primary = Color(0xFF0A3D2A),
    primaryDeep = Color(0xFF05261A),
    primarySoft = Color(0xFFDDF0E5),
    onPrimary = Color(0xFFFFFFFF),
    gold = Color(0xFF7A5A0A),
    onGold = Color(0xFFFFFFFF),
    ink = Color(0xFF000000),
    muted = Color(0xFF2B2B2B),
    border = Color(0xFF1C1C1C),
    danger = Color(0xFFA30000),
    skyTop = Color(0xFFD6ECF5),
    skyBottom = Color(0xFFFFFFFF),
    fair = Color(0xFF4E9B4A),
    fairDark = Color(0xFF2F7A31),
    green = Color(0xFF7BC267),
    greenDark = Color(0xFF3F8F44),
    sunlight = true
)

fun paletteFor(sunlight: Boolean): Palette = if (sunlight) SunlightPalette else CreamPalette

val LocalPalette = staticCompositionLocalOf { CreamPalette }

@Composable
fun ShotReadTheme(sunlight: Boolean, content: @Composable () -> Unit) {
    val p = paletteFor(sunlight)
    val scheme = lightColorScheme(
        primary = p.primary, onPrimary = p.onPrimary, secondary = p.gold, onSecondary = p.onGold,
        background = p.bg, onBackground = p.ink, surface = p.card, onSurface = p.ink,
        surfaceVariant = p.cardDeep, onSurfaceVariant = p.muted, outline = p.border, error = p.danger
    )
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
