package org.siloserver.silo.android.ui.theme

import androidx.compose.ui.graphics.Color

// Warm Peach Silo Ops Portal palette for Android Mobile.
// Obsidian-midnight ground (#0A0C11), flat slate surfaces (#0E141D), reactive
// Warm Peach (#F3AF93) default accent with dark ink (#171210).

val SiloBackground = Color(0xFF080A0F)
val SiloPageBackground = Color(0xFF0A0C11)
val SiloSurface = Color(0xFF0E141D)
val SiloSurfaceVariant = Color(0xFF121924)
val SiloSurfaceElevated = Color(0xFF151C28)
val SiloPrimary: Color get() = MobileThemeState.accent
val SiloOnPrimary: Color get() = MobileThemeState.onAccent
val SiloOnSurface = Color(0xFFF5F7FB)
val SiloSecondaryText = Color(0xFF9AA6B8)
val SiloDisabled = Color(0xFF4B5563)

val SiloOutline = Color.White.copy(alpha = 0.14f)
val SiloDivider = Color.White.copy(alpha = 0.10f)
val SiloOverlay = Color.Black.copy(alpha = 0.65f)

// Restrained Android substitute for iOS Liquid Glass. These shared washes keep
// every migrated circle/capsule in one light material family without a live
// blur. They remain inexpensive on
// Android (no live backdrop blur), while allowing the title-derived surface
// underneath to tint them instead of reading as flat white plastic.
val SiloOpaqueControl = Color.White.copy(alpha = 0.58f)
val SiloOpaqueControlSelectionOverlay = Color.White.copy(alpha = 0.18f)
// PR #212 PhoneLabeledAction values. These read as the same adaptive material
// family as the Home tab bar over a dark detail surface without becoming the
// pale, nearly solid circles shown in the Android comparison screenshot.
val SiloDetailActionControl = Color.White.copy(alpha = 0.10f)
val SiloDetailActionControlActive = Color.White.copy(alpha = 0.30f)
val SiloOnOpaqueControl = Color(0xFF17171A)
val SiloOnOpaqueControlMuted = Color(0xFF4F4F55)
val SiloOpaqueControlBorder = Color.White.copy(alpha = 0.46f)

// --- Grouped-surface palette (Silo web client parity) ---
//
// The OLED values above are the app's chrome: pure black grounds with
// white-at-opacity on top. That reads well over artwork and badly over a long
// form, where a card has to separate from its page without a border and a
// hairline has to be visible without glowing. These are the web client's
// settings values, and they fill M3's `surfaceContainer*` ladder — which
// `darkColorScheme` otherwise leaves on its purple-tinted baseline.

/**
 * Settings page ground. Pure black, like the Apple apps' Settings backdrop
 * (`siloBackground`), so the grouped cells read as an inset list.
 */
val SiloSettingsBackground = Color(0xFF0A0C11)

/** Grouped row background — flat Silo Ops slate. */
val SiloGroupedCell = Color(0xFF0E141D)

/** Graphite tile behind an overview row's glyph. */
val SiloIconTile = Color(0xFF182231)

/** Switch track while on — follows active Silo Ops accent. */
val SiloSwitchOn: Color get() = MobileThemeState.accent

/** Switch track while off. */
val SiloSwitchOff = Color(0xFF232C3C)

/** Hairline between grouped rows. */
val SiloGroupedSeparator = Color.White.copy(alpha = 0.08f)

/** Grouped card surface. */
val SiloSurfaceContainer = Color(0xFF0E141D)

val SiloSurfaceContainerLowest = Color(0xFF080A0F)
val SiloSurfaceContainerLow = Color(0xFF0E141D)
val SiloSurfaceContainerHigh = Color(0xFF151C28)
val SiloSurfaceContainerHighest = Color(0xFF1D2636)
val SiloSurfaceDim = Color(0xFF080A0F)
val SiloSurfaceBright = Color(0xFF1D2636)

val SiloBorder = Color.White.copy(alpha = 0.12f)
val SiloMutedText = Color(0xFF9AA6B8)
val SiloForeground = Color(0xFFF5F7FB)

/**
 * The single destructive tint.
 *
 * Settings previously carried two: `colorScheme.error` (0xFFB00020, an M3
 * *light*-theme red that fails contrast on a dark card) for Sign Out and Reset
 * Playback Overrides, and an iOS system red (0xFFFF453A) for Remove All
 * Downloads. Web `--destructive`.
 */
val SiloDestructive = Color(0xFFEF4444)

val SiloError = Color(0xFFB00020)
val SiloOnError = Color(0xFFFFFFFF)
val SiloSuccess = Color(0xFF34C759) // SwiftUI .green on dark
val SiloWarning = Color(0xFFFFC107)

// Backwards-compatible aliases preserved so downstream code keeps compiling.
// They now resolve to the iOS Plezy values rather than the legacy cream palette.
val SiloWhite = SiloOnSurface
val SiloWhiteSoft = SiloOnSurface
val SiloWhiteMuted = SiloSecondaryText
val SiloBlack = SiloBackground

val DarkBackground = SiloPageBackground
val DarkSurface = SiloSurface
val DarkSurfaceVariant = SiloSurfaceVariant
val DarkSurfaceHigh = SiloSurfaceElevated

val DarkOnBackground = SiloOnSurface
val DarkOnSurface = SiloOnSurface
val DarkOnSurfaceVariant = SiloSecondaryText
val DarkOnPrimary = SiloBackground

val ErrorRed = SiloError
val ErrorRedDark = Color(0xFF93000A)
val ErrorRedContainer = Color(0xFF8C1D18)
val OnErrorContainer = Color(0xFFFFDAD6)
val SuccessGreen = SiloSuccess
val WarningAmber = SiloWarning

val DarkOutline = SiloOutline
val DarkOutlineVariant = SiloOutline

val DarkInverseSurface = SiloOnSurface
val DarkInverseOnSurface = SiloBackground
val DarkInversePrimary = SiloBackground

val Scrim = SiloOverlay

// Bottom navigation capsule. Deliberately opaque rather than a translucent
// wash: Compose has no live backdrop blur, so iOS's glass tab bar cannot be
// reproduced by tinting alone. The previous 30%-white fill just lightened
// whatever poster art scrolled underneath and swallowed the labels over bright
// covers. The selected tab inverts to a light chip instead of a brighter wash.
val SiloNavPillSurface = Color(0xFF0E141D)
val SiloNavPillBorder = Color.White.copy(alpha = 0.14f)
val SiloNavPillSelected: Color get() = MobileThemeState.accent
val SiloNavPillSelectedContent: Color get() = MobileThemeState.onAccent
val SiloNavPillContent = Color(0xFF9AA6B8)

/**
 * Detail-page overlay buttons (close, remote). The bottom-nav pill made
 * translucent: hero artwork still reads through, but a dark disc holds a white
 * glyph over a pale poster, which the old white-on-white wash did not.
 */
val SiloOverlayPillSurface = SiloNavPillSurface.copy(alpha = 0.62f)
