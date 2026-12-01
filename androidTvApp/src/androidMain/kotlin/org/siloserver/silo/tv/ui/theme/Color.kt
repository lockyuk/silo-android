package org.siloserver.silo.tv.ui.theme

import androidx.compose.ui.graphics.Color
import org.siloserver.silo.tv.data.preferences.TvThemeState

// Obsidian-midnight + reactive cinema accent palette for Android TV.
// Deep obsidian ink surfaces let full-bleed cinema artwork breathe while the
// user-selected (or dynamic artwork) accent marks active navigation, primary
// actions, progress bars, and focused card frames. Delegating to [TvThemeState]
// ensures theme changes recompose cleanly across every screen in real time.

val SiloPeach: Color get() = TvThemeState.accent
val SiloPeachBright: Color get() = TvThemeState.bright
val SiloPeachSoft: Color get() = TvThemeState.soft
val SiloPeachMuted: Color get() = TvThemeState.muted
val SiloPeachGlow: Color get() = TvThemeState.glow
val SiloOnPeach: Color get() = TvThemeState.onAccent

val SiloPrimary: Color get() = SiloPeach
val SiloOnSurface = Color(0xFFF5F3F0)
// 0.78: 10-ft legibility floor for supporting copy on obsidian backdrops.
val SiloSecondaryText = Color(0xFFEAE5DF).copy(alpha = 0.78f)

val DarkBackground = Color(0xFF0B0D12)
val DarkSurface = Color(0xFF10131A)
val DarkSurfaceVariant = Color(0xFF141820)
val DarkSurfaceElevated = Color(0xFF191E29)

val GlassSurface = Color(0xFF11141B).copy(alpha = 0.92f)
val GlassSurfaceLight = Color(0xFF181D27).copy(alpha = 0.92f)
val GlassBorderTop = Color.White.copy(alpha = 0.22f)
val GlassBorderBottom = Color.White.copy(alpha = 0.06f)

val DarkOnBackground = SiloOnSurface
val DarkOnSurface = SiloOnSurface
val DarkOnSurfaceVariant = SiloSecondaryText
val DarkOnPrimary: Color get() = SiloOnPeach

val ErrorRed = Color(0xFFE5484D)
val SuccessGreen = Color(0xFF34C759)

val DarkOutline = Color.White.copy(alpha = 0.14f)
val DarkOutlineVariant = Color.White.copy(alpha = 0.08f)
val Scrim = Color(0xFF07090D)

// Focus signature — accent capsule with high-contrast dark ink foreground.
val FocusedContainer: Color get() = SiloPeach
val FocusedContent: Color get() = SiloOnPeach
val SelectedContainer: Color get() = SiloPeach.copy(alpha = 0.16f)
val SubtleSurface = Color.White.copy(alpha = 0.08f)
val ElevatedSurface = DarkSurfaceElevated.copy(alpha = 0.88f)

val HeroIndicatorInactive = Color.White.copy(alpha = 0.28f)

// Floating rail & chrome selected state.
val ChromeSelectedFill: Color get() = SiloPeach.copy(alpha = 0.20f)
val ChromeSelectedBorder: Color get() = SiloPeach.copy(alpha = 0.36f)

// Legacy lavender accent aliases mapped to the active cinema accent.
val AccentLavender: Color get() = SiloPeach
val AccentLavenderSoft: Color get() = SiloPeach.copy(alpha = 0.42f)
val AccentLavenderMuted: Color get() = SiloPeach.copy(alpha = 0.16f)

// Focus glow reads cleanly against obsidian backdrops at 10 ft.
val SiloBlueGlow: Color get() = SiloPeachGlow
val SiloBlueBorderIdle = Color.White.copy(alpha = 0.18f)

// Hero scrim — deep obsidian vignette fading cleanly into cinema art.
val HeroScrimTop = Color(0x00000000)
val HeroScrimMid = DarkBackground.copy(alpha = 0.48f)
val HeroScrimLower = DarkBackground.copy(alpha = 0.82f)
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
 * A box set card's sleeves tuned to the obsidian slate surface family.
 */
val BoxSetSleeves = org.siloserver.silo.common.ui.components.BoxSetSleeveColors(
    back = Color(0xFF262B38),
    front = Color(0xFF1F2430),
    border = Color(0xFF32394A),
)
