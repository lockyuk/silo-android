package org.siloserver.silo.tv.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import org.siloserver.silo.tv.ui.theme.OpsBorderIdle
import org.siloserver.silo.tv.ui.theme.OpsSurfaceTranslucent
import org.siloserver.silo.tv.ui.theme.SiloOnPeach
import org.siloserver.silo.tv.ui.theme.SiloOnSurface
import org.siloserver.silo.tv.ui.theme.SiloOpsAlignedPlatformStyle
import org.siloserver.silo.tv.ui.theme.SiloOpsButtonShape
import org.siloserver.silo.tv.ui.theme.SiloOpsCompactButtonShape
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.SiloPeachBright
import org.siloserver.silo.tv.ui.theme.siloOpsCornerNotch

// ---------------------------------------------------------------------------
// Squared control kit — Compose-for-TV port of the silo-apple tvOS
// `TVPillButtonStyle` / `TVCircleButtonStyle` (TVDetailActions.swift).
//
// These controls FULLY OWN their focus appearance. We do NOT use a TV Material3
// `Surface` (which paints its own focus halo/scale) — instead the visuals are
// driven from an `onFocusChanged` flag + an `interactionSource` press flag,
// mirroring how the Apple custom `ButtonStyle` reads `@Environment(\.isFocused)`
// and disables the system focus effect via `.focusEffectDisabled()`.
//
// Apple values port as follows (see design spec §2): unitless scales/opacities
// 1:1; radii at face value (8pt → 8.dp = TvControlCorner). Fonts translate to
// the existing TV token scale.
// ---------------------------------------------------------------------------

/** Shared spring for focus transitions — matches the project's focus grammar. */
private fun <T> focusSpring() = spring<T>(dampingRatio = 0.72f, stiffness = 380f)

/** Fast easeOut for the press transition (Apple `fastDuration`). */
private fun <T> pressTween() = tween<T>(durationMillis = 120)

/**
 * Draws an OUTWARD focus ring [inset] dp beyond the control's bounds, stroked
 * on top of the content. Replaces the (illegal) negative-padding approach —
 * Compose `padding` must be non-negative, and a negative value crashes at
 * focus time. The ring is drawn via [drawWithContent] so it extends past the
 * node's bounds (the Box is unclipped), mirroring Apple's `.padding(-inset)`
 * outline.
 */
private fun Modifier.focusRing(
    visible: Boolean,
    color: Color,
    width: Dp,
    inset: Dp,
    corner: Dp,
): Modifier = drawWithContent {
    drawContent()
    if (!visible) return@drawWithContent
    val insetPx = inset.toPx()
    val strokePx = width.toPx()
    val cornerPx = corner.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(-insetPx, -insetPx),
        size = Size(size.width + insetPx * 2f, size.height + insetPx * 2f),
        cornerRadius = CornerRadius(cornerPx, cornerPx),
        style = Stroke(width = strokePx),
    )
}

internal enum class PillKind { Primary, Secondary }

/**
 * Solid white primary play button — the dominant control in the hero action row.
 * Mirrors `TVPrimaryPillButton` + `TVPillButtonStyle(kind: .primary,
 * focusTreatment: .compact)`.
 *
 * Padding 54h/26v, radius [TvControlCorner], black foreground, fill white@0.76 →
 * focus white, inner border white@0.12/0.8dp → black@0.18/1.8dp.
 */
@Composable
fun TvPrimaryPillButton(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    stableHero: Boolean = false,
) {
    SquaredPill(
        kind = PillKind.Primary,
        icon = icon,
        title = title,
        onClick = onClick,
        modifier = modifier,
        focusRequester = focusRequester,
        stableHero = stableHero,
    )
}

/**
 * Dark secondary pill that sits next to the primary (e.g. "Start Over").
 * Mirrors `TVSecondaryPillButton` + `TVPillButtonStyle(kind: .secondary,
 * focusTreatment: .compact)`.
 *
 * Padding 40h/22v, foreground white → focus black, fill black@0.52 → focus white,
 * inner border white@0.24/1.2dp → black@0.12/1.5dp.
 */
@Composable
fun TvSecondaryPillButton(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
) {
    SquaredPill(
        kind = PillKind.Secondary,
        icon = icon,
        title = title,
        onClick = onClick,
        modifier = modifier,
        focusRequester = focusRequester,
    )
}

@Composable
private fun SquaredPill(
    kind: PillKind,
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier,
    focusRequester: FocusRequester?,
    stableHero: Boolean = false,
) {
    val primary = kind == PillKind.Primary
    SquaredPillSurface(
        kind = kind,
        onClick = onClick,
        modifier = modifier.height(34.dp),
        focusRequester = focusRequester,
        capsule = true,
        stableHero = stableHero,
        contentPadding = PaddingValues(
            horizontal = if (primary) 16.dp else 15.dp,
            vertical = 0.dp,
        ),
    ) { foreground ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = if (primary) 13.5.sp else 13.sp,
                    fontWeight = if (primary) FontWeight.Bold else FontWeight.SemiBold,
                    platformStyle = SiloOpsAlignedPlatformStyle,
                ),
                color = foreground,
                maxLines = 1,
            )
        }
    }
}

/**
 * Shared squared-pill surface: paints the §2 fills / inner border / compact focus
 * treatment (ring + glow + lift shadow + focus/press scale) for [kind], and hands
 * the animated [foreground] colour to its [content] slot. Reused by
 * [TvPrimaryPillButton] / [TvSecondaryPillButton] and by `TvAnchoredSelectorMenu`'s
 * trigger so the selector pill matches the secondary `.compact` look exactly.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun SquaredPillSurface(
    kind: PillKind,
    onClick: () -> Unit,
    modifier: Modifier,
    focusRequester: FocusRequester?,
    enabled: Boolean = true,
    /** Hero Play/Start Over use tvOS Capsule; selector triggers keep their approved squared shape. */
    capsule: Boolean = false,
    stableHero: Boolean = false,
    contentPadding: PaddingValues,
    content: @Composable (foreground: Color) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    var isFocused by remember { mutableStateOf(false) }

    val shape = SiloOpsButtonShape
    val primary = kind == PillKind.Primary

    // Zero-animation instant Silo Ops focus swap (no shadow maps, no bounce springs).
    val foreground = if (stableHero) {
        if (isFocused) SiloOnPeach else SiloOnSurface
    } else when (kind) {
        PillKind.Primary -> SiloOnPeach
        PillKind.Secondary -> if (isFocused) SiloOnPeach else SiloOnSurface
    }
    val fill = if (stableHero) {
        if (isFocused) SiloPeach else OpsSurfaceTranslucent
    } else when (kind) {
        PillKind.Primary -> if (isFocused) SiloPeachBright else SiloPeach
        PillKind.Secondary -> if (isFocused) SiloPeach else OpsSurfaceTranslucent
    }
    val borderColor = when {
        isFocused -> SiloPeachBright
        primary && !stableHero -> SiloPeachBright.copy(alpha = 0.65f)
        else -> OpsBorderIdle
    }
    val showDogEarNotch = !isFocused && (stableHero || !primary)

    Box(
        modifier = modifier
            .clip(shape)
            .background(fill, shape)
            .border(1.dp, borderColor, shape)
            .siloOpsCornerNotch(visible = showDogEarNotch, color = SiloPeach, notchSize = 7.dp)
            .then(focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        content(foreground)
    }
}

/**
 * Circular action with optional tvOS-style label expansion on focus.
 * [titleOnFocus] uses a fixed-height capsule without a focus ring or scale;
 * icon-only callers retain their existing toggle treatment.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvSquareToggleButton(
    icon: ImageVector,
    iconActive: ImageVector,
    isActive: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    titleOnFocus: String? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    var isFocused by remember { mutableStateOf(false) }

    val titleStyle = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        platformStyle = SiloOpsAlignedPlatformStyle,
    )
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val expandedWidth = remember(titleOnFocus, textMeasurer, density) {
        val textWidth = textMeasurer.measure(titleOnFocus.orEmpty(), titleStyle).size.width
        with(density) { textWidth.toDp() } + 48.dp
    }
    // Only horizontal slide-open expansion animates when titleOnFocus is supplied.
    val showTitle = isFocused && titleOnFocus != null
    val buttonWidth by animateDpAsState(
        targetValue = if (showTitle) expandedWidth else 34.dp,
        animationSpec = tween(durationMillis = 160),
        label = "toggleSlideWidth",
    )

    val shape = SiloOpsCompactButtonShape
    val fill = when {
        isFocused -> SiloPeach
        isActive -> SiloPeach.copy(alpha = 0.22f)
        else -> OpsSurfaceTranslucent
    }
    val foreground = when {
        isFocused -> SiloOnPeach
        isActive -> SiloPeach
        else -> SiloOnSurface
    }
    val borderColor = when {
        isFocused -> SiloPeachBright
        isActive -> SiloPeach.copy(alpha = 0.65f)
        else -> OpsBorderIdle
    }

    Box(
        modifier = modifier
            .then(
                if (titleOnFocus != null) {
                    Modifier.width(buttonWidth).height(34.dp)
                } else {
                    Modifier.size(34.dp)
                },
            )
            .clip(shape)
            .background(fill, shape)
            .border(1.dp, borderColor, shape)
            .siloOpsCornerNotch(visible = !isFocused, color = SiloPeach, notchSize = 5.dp)
            .then(focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier)
            .onFocusChanged { isFocused = it.isFocused }
            .semantics { this.contentDescription = contentDescription }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .then(if (titleOnFocus != null) Modifier.requiredWidth(if (showTitle) expandedWidth else 34.dp) else Modifier)
                .padding(horizontal = if (showTitle) 12.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        ) {
            Icon(
                imageVector = if (isActive) iconActive else icon,
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(16.dp),
            )
            if (showTitle && titleOnFocus != null) {
                Text(
                    text = titleOnFocus,
                    color = foreground,
                    style = titleStyle,
                    maxLines = 1,
                )
            }
        }
    }
}
