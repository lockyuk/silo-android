package org.siloserver.silo.tv.ui.components.marquee

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.CircularProgressIndicator
import org.siloserver.silo.common.R as CommonR
import org.siloserver.silo.common.i18n.stringResourceWithNames
import org.siloserver.silo.common.ui.marquee.MarqueeColors
import org.siloserver.silo.common.ui.marquee.MarqueeServerMark
import org.siloserver.silo.common.ui.marquee.rememberReduceMotion
import org.siloserver.silo.tv.R
import org.siloserver.silo.tv.ui.components.TvPageBreadcrumb
import org.siloserver.silo.tv.ui.theme.SiloOpsButtonShape
import org.siloserver.silo.tv.ui.theme.SiloOpsCompactButtonShape
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.siloOpsCornerNotch

/**
 * First-run sizes on Android TV: the Apple TV values at half scale, since
 * the TV surface is about 960×540dp against Apple TV's 1920×1080 points.
 */
object TvMarqueeMetrics {
    val ButtonHeight = 38.dp
    val ButtonFont = 13.5.sp
    val ButtonPadding = 18.dp
    val FieldHeight = 44.dp
    val FieldFont = 14.sp
    val FieldCorner = 14.dp
    val HeroFont = 34.sp
    val LeadFont = 14.sp
    val CopyWidth = 450.dp
    val CardWidth = 340.dp
}

/**
 * Every TV first-run button follows Ops Monitor styling: Primary rests in warm SiloPeach,
 * Glass rests in smoked obsidian glass, and focus highlights with crisp white rim.
 */
enum class TvMarqueeButtonKind { Primary, Glass, Plain }

@Composable
internal fun TvOpsLiveStatusPill(
    text: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(SiloOpsCompactButtonShape)
            .background(org.siloserver.silo.tv.ui.theme.DarkSurface.copy(alpha = 0.88f))
            .border(1.dp, org.siloserver.silo.tv.ui.theme.SuccessGreen.copy(alpha = 0.42f), SiloOpsCompactButtonShape)
            .padding(horizontal = 11.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            fontFamily = FontFamily.Monospace,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.9.sp,
            color = org.siloserver.silo.tv.ui.theme.SuccessGreen,
            maxLines = 1,
            style = androidx.compose.ui.text.TextStyle(platformStyle = org.siloserver.silo.tv.ui.theme.SiloOpsAlignedPlatformStyle),
        )
    }
}

@Composable
fun TvMarqueeButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: TvMarqueeButtonKind = TvMarqueeButtonKind.Primary,
    isLoading: Boolean = false,
    enabled: Boolean = true,
    compact: Boolean = false,
    focusRequester: FocusRequester? = null,
    label: @Composable RowScope.(ink: Color) -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = SiloOpsButtonShape
    val ink = when {
        focused -> org.siloserver.silo.tv.ui.theme.SiloOnPeach
        kind == TvMarqueeButtonKind.Primary -> org.siloserver.silo.tv.ui.theme.SiloOnPeach
        kind == TvMarqueeButtonKind.Plain -> org.siloserver.silo.tv.ui.theme.OpsMuted
        else -> Color.White
    }
    val height = if (compact) TvMarqueeMetrics.ButtonHeight * 0.82f else TvMarqueeMetrics.ButtonHeight
    val showNotch = !focused && kind == TvMarqueeButtonKind.Glass
    Row(
        modifier = modifier
            .height(height)
            .clip(shape)
            .then(
                when {
                    focused -> Modifier
                        .background(SiloPeach, shape)
                        .border(1.dp, org.siloserver.silo.tv.ui.theme.SiloPeachBright, shape)
                    kind == TvMarqueeButtonKind.Primary -> Modifier
                        .background(SiloPeach, shape)
                        .border(1.dp, org.siloserver.silo.tv.ui.theme.SiloPeachBright.copy(alpha = 0.65f), shape)
                    kind == TvMarqueeButtonKind.Plain -> Modifier
                    else -> Modifier
                        .background(org.siloserver.silo.tv.ui.theme.OpsSurfaceTranslucent, shape)
                        .border(1.dp, org.siloserver.silo.tv.ui.theme.OpsBorderIdle, shape)
                },
            )
            .siloOpsCornerNotch(visible = showNotch, color = SiloPeach, notchSize = 7.dp)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { focused = it.isFocused }
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .alpha(if (enabled) 1f else 0.45f)
            .padding(horizontal = if (compact) TvMarqueeMetrics.ButtonPadding * 0.7f else TvMarqueeMetrics.ButtonPadding),
        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isLoading) CircularProgressIndicator(color = ink, strokeWidth = 1.5.dp, modifier = Modifier.size(14.dp))
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.tv.material3.LocalTextStyle provides androidx.compose.ui.text.TextStyle(
                fontSize = if (compact) TvMarqueeMetrics.ButtonFont * 0.85f else TvMarqueeMetrics.ButtonFont,
                fontWeight = if (kind == TvMarqueeButtonKind.Plain && !focused) FontWeight.Medium else FontWeight.SemiBold,
                platformStyle = org.siloserver.silo.tv.ui.theme.SiloOpsAlignedPlatformStyle,
            ),
        ) {
            label(ink)
        }
    }
}

@Composable
fun TvMarqueeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: TvMarqueeButtonKind = TvMarqueeButtonKind.Primary,
    isLoading: Boolean = false,
    enabled: Boolean = true,
    compact: Boolean = false,
    icon: ImageVector? = null,
    focusRequester: FocusRequester? = null,
) {
    TvMarqueeButton(onClick, modifier, kind, isLoading, enabled, compact, focusRequester) { ink ->
        if (icon != null) Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(if (compact) 14.dp else 16.dp))
        Text(text, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Apple TV-style first-run screen: the backdrop full-bleed under a leading
 * scrim, copy on the left, the action card on the right. Each side is its
 * own focus group.
 */
@Composable
fun TvMarqueeScreen(
    modifier: Modifier = Modifier,
    /** The copy column scrolls only when it can't fit (large text, the keyboard up). */
    copyScroll: ScrollState = rememberScrollState(),
    breadcrumb: String? = null,
    accessory: @Composable RowScope.() -> Unit = {},
    copy: @Composable ColumnScope.() -> Unit,
    card: @Composable () -> Unit,
) {
    Box(
        modifier
            .fillMaxSize()
            .background(org.siloserver.silo.tv.ui.theme.DarkBackground)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            SiloPeach.copy(alpha = 0.14f),
                            org.siloserver.silo.tv.ui.theme.DarkBackground,
                        ),
                        center = Offset(size.width * 0.22f, size.height * 0.24f),
                        radius = size.maxDimension * 0.68f,
                    ),
                )
            },
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 29.dp, vertical = 26.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (breadcrumb != null) {
                    TvPageBreadcrumb(text = breadcrumb)
                } else {
                    Image(
                        painter = painterResource(R.drawable.silo_wordmark),
                        contentDescription = stringResource(CommonR.string.app_name),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.width(75.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                accessory()
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(
                    Modifier
                        .weight(1.24f)
                        .fillMaxHeight()
                        .clipToBounds()
                        .verticalScroll(copyScroll)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .focusGroup(),
                    verticalArrangement = Arrangement.Center,
                    content = copy,
                )
                Box(
                    Modifier
                        .weight(0.92f)
                        .padding(end = 16.dp)
                        .focusGroup(),
                    contentAlignment = Alignment.Center,
                ) { card() }
            }
        }
    }
}

/** The right-hand smoked glass card on TV first-run screens. */
@Composable
fun TvMarqueeCard(
    modifier: Modifier = Modifier,
    width: Dp = TvMarqueeMetrics.CardWidth,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = org.siloserver.silo.tv.ui.theme.SiloOpsPanelShape
    Column(
        modifier
            .width(width)
            .clip(shape)
            .background(org.siloserver.silo.tv.ui.theme.DarkSurface.copy(alpha = 0.94f))
            .border(1.dp, org.siloserver.silo.tv.ui.theme.OpsBorderIdle, shape)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

/** Big TV title. */
@Composable
fun TvMarqueeHeadline(text: String, modifier: Modifier = Modifier, maxLines: Int = 3) {
    Text(
        text,
        modifier = modifier.semantics { heading() },
        color = Color.White,
        fontSize = TvMarqueeMetrics.HeroFont,
        fontWeight = FontWeight.Black,
        letterSpacing = (-0.8).sp,
        lineHeight = 38.sp,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Body copy at TV size, secondary ink. */
@Composable
fun TvMarqueeBody(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = TvMarqueeMetrics.LeadFont,
    color: Color = MarqueeColors.InkSecondary,
    textAlign: TextAlign? = null,
) {
    Text(text, modifier = modifier, color = color, fontSize = size, lineHeight = size * 1.35f, textAlign = textAlign)
}

/** Inline error under a control. */
@Composable
fun TvMarqueeErrorText(text: String, modifier: Modifier = Modifier) {
    val spoken = stringResource(CommonR.string.shell_marquee_errorSpoken, text)
    Text(
        text,
        modifier = modifier.clearAndSetSemantics { contentDescription = spoken },
        color = MarqueeColors.Error,
        fontSize = 14.sp,
        lineHeight = 16.sp,
    )
}

/** Small status capsule ("Looking for a phone or tablet…"). */
@Composable
fun TvMarqueeStatusChip(text: String, modifier: Modifier = Modifier, showsSpinner: Boolean = false, icon: ImageVector? = null) {
    Row(
        modifier
            .height(30.dp)
            .clip(CircleShape)
            .background(MarqueeColors.GlassFill)
            .border(1.dp, MarqueeColors.Hairline, CircleShape)
            .padding(horizontal = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showsSpinner) {
            CircularProgressIndicator(color = MarqueeColors.InkSecondary, strokeWidth = 2.dp, modifier = Modifier.size(13.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, tint = MarqueeColors.InkSecondary, modifier = Modifier.size(12.dp))
        }
        Text(text, color = MarqueeColors.InkSecondary, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

/** A large symbol in a glass circle, for card states without a QR code or code. */
@Composable
fun TvMarqueeCardSymbol(icon: ImageVector, tint: Color = MarqueeColors.Ink, size: Dp = 56.dp) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(MarqueeColors.GlassFill)
            .border(1.dp, MarqueeColors.Hairline, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.46f))
    }
}

/**
 * The card beside TV text entry: a nearby phone can still finish setup, so
 * nothing has to be typed with the remote.
 */
@Composable
fun TvUsePhoneCard(text: String) {
    TvMarqueeCard {
        TvMarqueeCardSymbol(androidx.compose.material.icons.Icons.Outlined.PhoneAndroid)
        Text(
            stringResource(CommonR.string.shell_marquee_usePhoneTitle),
            color = MarqueeColors.Ink,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 17.dp),
        )
        TvMarqueeBody(text, size = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 7.dp))
    }
}

/**
 * "Now showing" card: which server this TV is signing in to, with its mark,
 * address, and whether the connection is encrypted.
 */
@Composable
fun TvMarqueeServerCard(name: String, address: String, markUrl: String?, secure: Boolean, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(15.dp)
    val spoken = stringResourceWithNames(
        CommonR.string.shell_marquee_serverSpoken,
        name,
        address,
        stringResource(if (secure) CommonR.string.firstRun_badge_secure else CommonR.string.firstRun_badge_http),
    )
    Row(
        modifier
            .clip(shape)
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, MarqueeColors.Hairline, shape)
            .padding(12.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = spoken
            },
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MarqueeServerMark(name = name, imageUrl = markUrl, size = 40.dp)
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(name, color = MarqueeColors.Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(address, color = MarqueeColors.InkTertiary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        val warning = !secure
        Row(
            Modifier
                .height(19.dp)
                .clip(CircleShape)
                .background(if (warning) MarqueeColors.Warning.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.45f))
                .border(1.dp, if (warning) MarqueeColors.Warning.copy(alpha = 0.35f) else MarqueeColors.Hairline, CircleShape)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(if (secure) CommonR.string.shell_marquee_secureBadge else CommonR.string.firstRun_badge_http),
                color = if (warning) MarqueeColors.Warning else MarqueeColors.Ink,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
            )
        }
    }
}

/**
 * The code a person compares between the TV and their phone, large enough to
 * read from the couch. Plain text, no boxes: the space in `4821 7730` widens
 * to an en space to keep the groups apart. Inter's tabular, slashed-zero
 * digits keep the columns even and a 0 from passing for an O in older
 * servers' letter codes; the system monospace font has no slashed zero. Codes
 * are server-generated and may be longer or wider, so the text shrinks to keep
 * the row inside the card. Matches Apple TV's `MarqueeCodeTiles` in rendered
 * size (72pt there).
 */
@Composable
fun TvMarqueeCodeTiles(code: String, modifier: Modifier = Modifier, maxWidth: Dp = 320.dp) {
    val text = code.uppercase().trim()
    val nonSpaceCount = text.count { !it.isWhitespace() }.coerceAtLeast(1)
    val tileW = when {
        nonSpaceCount >= 8 -> 26.dp
        nonSpaceCount >= 6 -> 32.dp
        else -> 36.dp
    }
    val tileShape = RoundedCornerShape(10.dp)
    val spoken = stringResource(CommonR.string.shell_marquee_codeSpoken, text.toList().joinToString(", "))
    // A code reads left to right in every locale.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier.clearAndSetSemantics { contentDescription = spoken },
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            text.forEach { ch ->
                if (ch.isWhitespace()) {
                    Spacer(Modifier.width(4.dp))
                } else {
                    Box(
                        modifier = Modifier
                            .size(width = tileW, height = 40.dp)
                            .clip(tileShape)
                            .background(org.siloserver.silo.tv.ui.theme.DarkSurface.copy(alpha = 0.94f))
                            .border(1.5.dp, SiloPeach, tileShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = ch.toString(),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (nonSpaceCount >= 8) 16.sp else 19.sp,
                            color = SiloPeach,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
