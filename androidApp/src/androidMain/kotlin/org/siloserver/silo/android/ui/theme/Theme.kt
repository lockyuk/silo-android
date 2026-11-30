package org.siloserver.silo.android.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
fun SiloTheme(
    content: @Composable () -> Unit,
) {
    val activeAccent = MobileThemeState.accent
    val activeOnAccent = MobileThemeState.onAccent
    val colorScheme = darkColorScheme(
        primary = activeAccent,
        onPrimary = activeOnAccent,
        primaryContainer = SiloSurfaceElevated,
        onPrimaryContainer = SiloOnSurface,
        secondary = activeAccent,
        onSecondary = activeOnAccent,
        secondaryContainer = SiloSurfaceVariant,
        onSecondaryContainer = SiloOnSurface,
        tertiary = SiloSecondaryText,
        onTertiary = SiloBackground,
        tertiaryContainer = SiloSurfaceVariant,
        onTertiaryContainer = SiloSecondaryText,
        error = SiloError,
        onError = SiloOnError,
        errorContainer = ErrorRedContainer,
        onErrorContainer = OnErrorContainer,
        background = SiloPageBackground,
        onBackground = SiloOnSurface,
        surface = SiloSurface,
        onSurface = SiloOnSurface,
        surfaceVariant = SiloSurfaceVariant,
        onSurfaceVariant = SiloSecondaryText,
        surfaceContainerLowest = SiloSurfaceContainerLowest,
        surfaceContainerLow = SiloSurfaceContainerLow,
        surfaceContainer = SiloSurfaceContainer,
        surfaceContainerHigh = SiloSurfaceContainerHigh,
        surfaceContainerHighest = SiloSurfaceContainerHighest,
        surfaceDim = SiloSurfaceDim,
        surfaceBright = SiloSurfaceBright,
        outline = SiloOutline,
        outlineVariant = SiloOutline,
        inverseSurface = SiloOnSurface,
        inverseOnSurface = SiloBackground,
        inversePrimary = SiloBackground,
        scrim = SiloOverlay,
        surfaceTint = Color.Transparent,
    )
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SiloTypography,
        shapes = SiloShapes,
        content = content,
    )
}
