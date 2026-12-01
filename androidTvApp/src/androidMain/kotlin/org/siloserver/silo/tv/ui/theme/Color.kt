package org.siloserver.silo.tv.ui.theme

import androidx.compose.ui.graphics.Color
import org.siloserver.silo.tv.data.preferences.TvAccentTheme
import org.siloserver.silo.tv.data.preferences.TvThemeState

// Obsidian Silk warm cinema canvas + reactive accent palette for Android TV.
// Deep warm obsidian surfaces (#0B0A09 / #141210) let full-bleed cinema artwork
// breathe while brushed champagne (#E5D1B0) marks progress bars, kickers, and
// active state, and luminous warm ivory (#F6F1E7) illuminates focused controls.
// Delegating to [TvThemeState] ensures theme changes recompose cleanly in real time.

val SiloPeach: Color get() = TvThemeState.accent
val SiloPeachBright: Color get() = TvThemeState.bright
val SiloPeachSoft: Color get() = TvThemeState.soft
val SiloPeachMuted: Color get() = TvThemeState.muted
val SiloPeachGlow: Color get() = TvThemeState.glow
val SiloOnPeach: Color get() = TvThemeState.onAccent

val SiloPrimary: Color get() = SiloPeach
val SiloOnSurface = Color(0xFFF6F1E7)
// 0.80: 10-ft legibility floor for supporting copy on warm obsidian backdrops.
val SiloSecondaryText = Color(0xFFD6CFC4).copy(alpha = 0.82f)

val DarkBackground = Color(0xFF0B0A09)
val DarkSurface = Color(0xFF141210)
val DarkSurfaceVariant = Color(0xFF1A1815)
val DarkSurfaceElevated = Color(0xFF221F1B)

val GlassSurface = Color(0xFF171513).copy(alpha = 0.86f)
val GlassSurfaceLight = Color(0xFF211E1A).copy(alpha = 0.90f)
val GlassBorderTop = Color(0xFFFFF5E6).copy(alpha = 0.20f)
val GlassBorderBottom = Color(0xFFFFF5E6).copy(alpha = 0.06f)

val DarkOnBackground = SiloOnSurface
val DarkOnSurface = SiloOnSurface
val DarkOnSurfaceVariant = SiloSecondaryText
val DarkOnPrimary: Color get() = SiloOnPeach

val ErrorRed = Color(0xFFE5484D)
val SuccessGreen = Color(0xFF4ADE80)

val DarkOutline = Color(0xFFFFF5E6).copy(alpha = 0.14f)
val DarkOutlineVariant = Color(0xFFFFF5E6).copy(alpha = 0.08f)
val Scrim = Color(0xFF070605)

// Focus signature — warm ivory capsule in Obsidian Silk, accent capsule otherwise.
val FocusedContainer: Color
    get() = if (TvThemeState.selectedTheme == TvAccentTheme.ObsidianSilk) SiloPeachBright else SiloPeach
val FocusedContent: Color get() = SiloOnPeach
val SelectedContainer: Color get() = SiloPeach.copy(alpha = 0.14f)
val SubtleSurface = Color(0xFFFFF5E6).copy(alpha = 0.07f)
val ElevatedSurface = DarkSurfaceElevated.copy(alpha = 0.92f)

val HeroIndicatorInactive = Color(0xFFFFF5E6).copy(alpha = 0.26f)

// Floating rail & chrome selected state.
val ChromeSelectedFill: Color get() = SiloPeach.copy(alpha = 0.18f)
val ChromeSelectedBorder: Color get() = SiloPeach.copy(alpha = 0.36f)

// Legacy lavender accent aliases mapped to the active cinema accent.
val AccentLavender: Color get() = SiloPeach
val AccentLavenderSoft: Color get() = SiloPeach.copy(alpha = 0.42f)
val AccentLavenderMuted: Color get() = SiloPeach.copy(alpha = 0.16f)

// Focus glow reads cleanly against warm obsidian backdrops at 10 ft.
val SiloBlueGlow: Color get() = SiloPeachGlow
val SiloBlueBorderIdle = Color(0xFFFFF5E6).copy(alpha = 0.16f)

// Hero scrim — deep obsidian vignette fading cleanly into cinema art.
val HeroScrimTop = Color(0x00000000)
val HeroScrimMid = DarkBackground.copy(alpha = 0.48f)
val HeroScrimLower = DarkBackground.copy(alpha = 0.84f)
val HeroScrimBottom = DarkBackground.copy(alpha = 0.98f)

val RailGradientStart = DarkBackground.copy(alpha = 0.94f)
val RailGradientEnd = Color(0x00000000)

val CardShadowColor = Color.Black.copy(alpha = 0.65f)

val StageLightStrong: Color get() = SiloPeach.copy(alpha = 0.16f)
val StageLightSoft: Color get() = SiloPeach.copy(alpha = 0.08f)

// Backwards-compatible aliases mapped to the active accent tones.
val SiloBlue: Color get() = SiloPeach
val SiloBlueLight: Color get() = SiloPeachBright
val SiloBlueDark = SiloSecondaryText

/**
 * A box set card's sleeves tuned to the warm obsidian surface family.
 */
val BoxSetSleeves = org.siloserver.silo.common.ui.components.BoxSetSleeveColors(
    back = Color(0xFF24201C),
    front = Color(0xFF1C1916),
    border = Color(0xFF332E28),
)
