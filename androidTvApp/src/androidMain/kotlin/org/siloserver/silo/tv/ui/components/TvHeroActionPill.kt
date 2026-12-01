package org.siloserver.silo.tv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import org.siloserver.silo.tv.data.preferences.TvAccentTheme
import org.siloserver.silo.tv.data.preferences.TvThemeState
import org.siloserver.silo.tv.ui.theme.DarkOnPrimary
import org.siloserver.silo.tv.ui.theme.FocusedContainer
import org.siloserver.silo.tv.ui.theme.FocusedContent
import org.siloserver.silo.tv.ui.theme.OpsBorderIdle
import org.siloserver.silo.tv.ui.theme.OpsSurfaceTranslucent
import org.siloserver.silo.tv.ui.theme.SelectedContainer
import org.siloserver.silo.tv.ui.theme.SiloOnSurface
import org.siloserver.silo.tv.ui.theme.SiloOpsAlignedPlatformStyle
import org.siloserver.silo.tv.ui.theme.SiloOpsButtonShape
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.SiloPeachBright
import org.siloserver.silo.tv.ui.theme.navRailLabel
import org.siloserver.silo.tv.ui.theme.siloOpsCornerNotch

/** Visual variant of a hero/action pill. */
enum class TvPillVariant {
    /** Filled white primary action (Play, Resume, Sign In). */
    Filled,

    /** Dark filled pill with a subtle border — secondary (More Info, Trailer). */
    Hollow,

    /** Quiet tertiary pill used for less dominant affordances. */
    Ghost,
}

/**
 * Signature action pill used on heroes, detail screens, auth screens, and
 * any primary/secondary CTA in the TV UI. Focused state always inverts to a
 * white tvOS-style capsule so navigation reads consistently across variants.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvHeroActionPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    variant: TvPillVariant = TvPillVariant.Filled,
    focusRequester: FocusRequester? = null,
    upFocusRequester: FocusRequester? = null,
    downFocusRequester: FocusRequester? = null,
    onDirectionDown: (() -> Boolean)? = null,
    heightOverride: androidx.compose.ui.unit.Dp? = null,
    horizontalPaddingOverride: androidx.compose.ui.unit.Dp? = null,
    iconSizeOverride: androidx.compose.ui.unit.Dp? = null,
    iconLabelSpacingOverride: androidx.compose.ui.unit.Dp? = null,
    restBorderWidthOverride: androidx.compose.ui.unit.Dp? = null,
    focusedBorderWidthOverride: androidx.compose.ui.unit.Dp? = null,
    focusedScaleOverride: Float? = null,
    focusedGlowElevationOverride: androidx.compose.ui.unit.Dp? = null,
    selected: Boolean = false,
    labelStyle: TextStyle = navRailLabel,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isObsidianSilk = TvThemeState.selectedTheme == TvAccentTheme.ObsidianSilk
    val (baseRestBg, restFg, baseRestBorder) = when (variant) {
        TvPillVariant.Filled -> if (isObsidianSilk) {
            Triple(
                Color(0xFFEBE4D8),
                Color(0xFF14110E),
                Color(0xFFF6F1E7).copy(alpha = 0.65f),
            )
        } else {
            Triple(
                Color.White.copy(alpha = 0.22f),
                Color.White,
                Color.White.copy(alpha = 0.42f),
            )
        }
        TvPillVariant.Hollow -> Triple(
            OpsSurfaceTranslucent,
            SiloOnSurface,
            OpsBorderIdle,
        )
        TvPillVariant.Ghost -> Triple(
            SelectedContainer,
            SiloOnSurface.copy(alpha = 0.88f),
            OpsBorderIdle.copy(alpha = 0.55f),
        )
    }
    val restBg = if (selected) SiloPeach.copy(alpha = 0.22f) else baseRestBg
    val restBorder = if (selected) SiloPeachBright.copy(alpha = 0.72f) else baseRestBorder
    val effectiveRestFg = if (selected && variant != TvPillVariant.Filled) SiloOnSurface else restFg

    val pillShape = SiloOpsButtonShape
    val controlHeight = heightOverride ?: when (variant) {
        TvPillVariant.Filled -> 42.dp
        TvPillVariant.Hollow -> 40.dp
        TvPillVariant.Ghost -> 36.dp
    }
    val horizontalPadding = horizontalPaddingOverride ?: when (variant) {
        TvPillVariant.Filled -> 20.dp
        TvPillVariant.Hollow -> 18.dp
        TvPillVariant.Ghost -> 14.dp
    }
    val focusedBg = FocusedContainer
    val focusedFg = FocusedContent
    val focusedBorderWidth = focusedBorderWidthOverride ?: 1.25.dp

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(shape = pillShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = restBg,
            contentColor = effectiveRestFg,
            focusedContainerColor = focusedBg,
            focusedContentColor = focusedFg,
            pressedContainerColor = focusedBg,
            pressedContentColor = focusedFg,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(
                    width = if (restBorder != Color.Transparent) {
                        restBorderWidthOverride ?: 1.dp
                    } else {
                        0.dp
                    },
                    color = restBorder,
                ),
                shape = pillShape,
            ),
            focusedBorder = Border(
                border = BorderStroke(focusedBorderWidth, SiloPeachBright),
                shape = pillShape,
            ),
        ),
        glow = ClickableSurfaceDefaults.glow(focusedGlow = Glow.None),
        modifier = modifier
            .siloOpsCornerNotch(
                visible = isFocused || variant == TvPillVariant.Filled,
                color = SiloPeach,
                notchSize = 7.dp,
            )
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .then(
                if (upFocusRequester != null || downFocusRequester != null) {
                    Modifier.focusProperties {
                        upFocusRequester?.let { up = it }
                        downFocusRequester?.let { down = it }
                    }
                } else {
                    Modifier
                },
            )
            .then(
                if (onDirectionDown != null) {
                    Modifier.onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                            onDirectionDown()
                        } else {
                            false
                        }
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        Row(
            modifier = Modifier
                .height(controlHeight)
                .padding(horizontal = horizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(
                        iconSizeOverride ?: if (variant == TvPillVariant.Filled) 18.dp else 16.dp,
                    ),
                )
                if (variant != TvPillVariant.Ghost || label.isNotBlank()) {
                    Spacer(modifier = Modifier.width(iconLabelSpacingOverride ?: 8.dp))
                }
            }
            if (label.isNotBlank()) {
                Text(
                    text = label,
                    style = labelStyle.copy(platformStyle = SiloOpsAlignedPlatformStyle),
                    color = (if (isFocused) focusedFg else effectiveRestFg).copy(alpha = if (enabled) 1f else 0.48f),
                    maxLines = 1,
                )
            }
            if (trailingIcon != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}
