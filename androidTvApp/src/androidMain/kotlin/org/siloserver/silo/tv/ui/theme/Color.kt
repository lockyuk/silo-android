package org.siloserver.silo.tv.ui.theme

import androidx.compose.ui.graphics.Color

// Obsidian-midnight + warm peach cinema palette for Android TV.
// Deep obsidian ink surfaces let full-bleed cinema artwork breathe while a warm
// apricot-peach accent marks active navigation, primary actions, progress bars,
// and focused card frames. Token names from the legacy palette are preserved so
// all existing consumers compile cleanly and adopt the refreshed look.

val SiloPeach = Color(0xFFF3AF93)
val SiloPeachBright = Color(0xFFF9C5AF)
val SiloPeachSoft = Color(0xFFF3AF93).copy(alpha = 0.22f)
val SiloPeachMuted = Color(0xFFF3AF93).copy(alpha = 0.14f)
val SiloPeachGlow = Color(0xFFF3AF93).copy(alpha = 0.36f)
val SiloOnPeach = Color(0xFF171210)

val SiloPrimary = SiloPeach
val SiloOnSurface = Color(0xFFF5F3F0)
// 0.78: 10-ft legibility floor for supporting copy on obsidian backdrops.
val SiloSecondaryText = Color(0xFFEAE5DF).copy(alpha = 0.78f)

val DarkBackground = Color(0xFF0A0C11)
val DarkSurface = Color(0xFF10131B)
val DarkSurfaceVariant = Color(0xFF161B25)
val DarkSurfaceElevated = Color(0xFF1C222F)

val GlassSurface = Color(0xFF121621).copy(alpha = 0.86f)
val GlassSurfaceLight = Color(0xFF1B2130).copy(alpha = 0.84f)
val GlassBorderTop = Color.White.copy(alpha = 0.22f)
val GlassBorderBottom = Color.White.copy(alpha = 0.06f)

val DarkOnBackground = SiloOnSurface
val DarkOnSurface = SiloOnSurface
val DarkOnSurfaceVariant = SiloSecondaryText
val DarkOnPrimary = SiloOnPeach

val ErrorRed = Color(0xFFE5484D)
val SuccessGreen = Color(0xFF34C759)

val DarkOutline = Color.White.copy(alpha = 0.14f)
val DarkOutlineVariant = Color.White.copy(alpha = 0.08f)
val Scrim = Color(0xFF07090D)

// Focus signature — warm peach accent capsule with deep espresso ink foreground.
val FocusedContainer = SiloPeach
val FocusedContent = SiloOnPeach
val SelectedContainer = SiloPeach.copy(alpha = 0.16f)
val SubtleSurface = Color.White.copy(alpha = 0.08f)
val ElevatedSurface = DarkSurfaceElevated.copy(alpha = 0.88f)

val HeroIndicatorInactive = Color.White.copy(alpha = 0.28f)

// Floating rail & chrome selected state.
val ChromeSelectedFill = SiloPeach.copy(alpha = 0.20f)
val ChromeSelectedBorder = SiloPeach.copy(alpha = 0.36f)

// Legacy lavender accent aliases mapped to the warm peach cinema accent.
val AccentLavender = SiloPeach
val AccentLavenderSoft = SiloPeach.copy(alpha = 0.42f)
val AccentLavenderMuted = SiloPeach.copy(alpha = 0.16f)

// Focus glow reads warmly against obsidian backdrops at 10 ft.
val SiloBlueGlow = SiloPeachGlow
val SiloBlueBorderIdle = Color.White.copy(alpha = 0.18f)

// Hero scrim — deep obsidian vignette fading cleanly into cinema art.
val HeroScrimTop = Color(0x00000000)
val HeroScrimMid = DarkBackground.copy(alpha = 0.48f)
val HeroScrimLower = DarkBackground.copy(alpha = 0.82f)
val HeroScrimBottom = DarkBackground.copy(alpha = 0.98f)

val RailGradientStart = DarkBackground.copy(alpha = 0.94f)
val RailGradientEnd = Color(0x00000000)

val CardShadowColor = Color.Black.copy(alpha = 0.65f)

val StageLightStrong = SiloPeach.copy(alpha = 0.16f)
val StageLightSoft = SiloPeach.copy(alpha = 0.08f)

// Backwards-compatible aliases mapped to warm peach accent tones.
val SiloBlue = SiloPeach
val SiloBlueLight = SiloPeachBright
val SiloBlueDark = SiloSecondaryText

/**
 * A box set card's sleeves tuned to the obsidian slate surface family.
 */
val BoxSetSleeves = org.siloserver.silo.common.ui.components.BoxSetSleeveColors(
    back = Color(0xFF262B38),
    front = Color(0xFF1F2430),
    border = Color(0xFF32394A),
)
