package org.siloserver.silo.tv.ui.screens.detail

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import org.siloserver.silo.common.ui.components.ThumbhashImage
import org.siloserver.silo.model.catalog.CastMember
import org.siloserver.silo.tv.ui.theme.DarkSurfaceElevated
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.TvRailScrollBehavior
import org.siloserver.silo.tv.ui.theme.tvRailPinOnFocus
import androidx.compose.ui.res.stringResource
import org.siloserver.silo.common.R as CommonR

internal fun restoredRailIndex(lastFocusedIndex: Int, itemCount: Int): Int? =
    if (itemCount <= 0) null else lastFocusedIndex.coerceIn(0, itemCount - 1)

/**
 * Horizontal rail of circular cast portraits, matching the tvOS
 * `TVDetailCastRail`. Cards lift on focus; the whole rail is a `focusGroup`
 * so seasons-rail / hero focus arithmetic stays clean. Cards lift on focus
 * and invoke [onCastMemberClick] when selected. The caller decides whether a
 * member has a routable `person_id`; members without one can still render as
 * display-only credits.
 */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalTvMaterial3Api::class)
@Composable
fun TvCastCrewSection(
    cast: List<CastMember>,
    modifier: Modifier = Modifier,
    /**
     * Safe-area inset applied INSIDE the rail (header padding + LazyRow
     * contentPadding) instead of on the section, so the leftmost card's focus
     * ring can render into the inset instead of being clipped by the rail's
     * viewport edge (QA 2026-07-08).
     */
    horizontalContentPadding: Dp = 0.dp,
    firstItemFocusRequester: FocusRequester? = null,
    firstItemCardModifier: Modifier = Modifier,
    onDirectionDown: (() -> Boolean)? = null,
    onDirectionUp: (() -> Boolean)? = null,
    /**
     * Attaches [restoreFocusRequester] to the card at this index so the caller
     * can put focus back on the cast member that pushed a person page.
     */
    restoreFocusIndex: Int = -1,
    restoreFocusRequester: FocusRequester? = null,
    /** Fires when the restore-target card actually gains focus, so callers
     *  can end their restore window immediately instead of holding it open
     *  (and re-requesting) for a fixed number of frames. */
    onRestoreCardFocused: (() -> Unit)? = null,
    onCastMemberClick: (index: Int, member: CastMember) -> Unit = { _, _ -> },
) {
    if (cast.isEmpty()) return
    val photoSize = 100.dp
    var lastFocusedIndex by rememberSaveable { mutableIntStateOf(-1) }
    val rememberedEntryRequester = remember { FocusRequester() }
    val castListState = rememberLazyListState()
    // One list per cast snapshot: a fresh take() per composition re-keys the
    // LazyRow interval on every focus move.
    val visibleCast = remember(cast) { cast.take(24) }
    val rememberedEntryIndex = restoredRailIndex(lastFocusedIndex, visibleCast.size)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TvDetailSectionHeader(
            title = stringResource(CommonR.string.detail_cast),
            modifier = Modifier.padding(horizontal = horizontalContentPadding),
        )

        TvRailScrollBehavior {
        LazyRow(
            state = castListState,
            modifier = Modifier
                .fillMaxWidth()
                .focusProperties {
                    // While a person-page return is pending, entry into the
                    // rail (default focus, D-pad, programmatic) must land on
                    // the launch card — the enter redirect otherwise sends
                    // every entry to card 0 and silently rolls back direct
                    // requests to other cards.
                    val enterTarget = restoreFocusRequester
                        ?: rememberedEntryRequester.takeIf { rememberedEntryIndex != null }
                        ?: firstItemFocusRequester
                    if (enterTarget != null) {
                        enter = { enterTarget }
                    }
                }
                .then(
                    if (onDirectionDown != null || onDirectionUp != null) {
                        Modifier.onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) {
                                false
                            } else {
                                when (event.key) {
                                    Key.DirectionDown -> onDirectionDown?.invoke() ?: false
                                    Key.DirectionUp -> onDirectionUp?.invoke() ?: false
                                    else -> false
                                }
                            }
                        }
                    } else {
                        Modifier
                    },
                )
                .focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(
                horizontal = horizontalContentPadding,
                vertical = 10.dp,
            ),
        ) {
            itemsIndexed(
                visibleCast,
                key = { idx, member -> "${member.personId ?: member.name}-${member.order}-$idx" },
                contentType = { _, _ -> "cast-member" },
            ) { index, member ->
                TvCastCard(
                    member = member,
                    photoSize = photoSize,
                    focusRequester = firstItemFocusRequester.takeIf { index == 0 },
                    cardModifier = (if (index == 0) firstItemCardModifier else Modifier)
                        .then(
                            if (index == rememberedEntryIndex) {
                                Modifier.focusRequester(rememberedEntryRequester)
                            } else {
                                Modifier
                            },
                        )
                        .then(
                            if (restoreFocusRequester != null && index == restoreFocusIndex) {
                                Modifier.focusRequester(restoreFocusRequester)
                            } else {
                                Modifier
                            },
                        )
                        .tvRailPinOnFocus(castListState, index, horizontalContentPadding)
                        .onFocusChanged { state ->
                            if (state.isFocused) {
                                lastFocusedIndex = index
                                if (restoreFocusRequester != null && index == restoreFocusIndex) {
                                    onRestoreCardFocused?.invoke()
                                }
                            }
                        },
                    onClick = { onCastMemberClick(index, member) },
                )
            }
        }
        }
    }
}

private val CastPillBg = Color(0xFF0E141D).copy(alpha = 0.90f)
private val CastPillBorderIdle = Color.White.copy(alpha = 0.14f)
private val CastPillActiveInk = Color(0xFF0A0E14)
private val CastPillMutedRole = Color(0xFF9AA7BB)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun TvCastCard(
    member: CastMember,
    photoSize: Dp,
    focusRequester: FocusRequester?,
    cardModifier: Modifier,
    onClick: () -> Unit = {},
) {
    val pillShape = RoundedCornerShape(percent = 50)
    val avatarSize = 58.dp
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val containerColor by animateColorAsState(
        targetValue = if (isFocused) SiloPeach else CastPillBg,
        animationSpec = tween(durationMillis = 140),
        label = "castPillBg",
    )
    val nameColor = if (isFocused) CastPillActiveInk else Color.White
    val roleColor = if (isFocused) CastPillActiveInk.copy(alpha = 0.72f) else CastPillMutedRole

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(shape = pillShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = containerColor,
            contentColor = nameColor,
            focusedContainerColor = SiloPeach,
            focusedContentColor = CastPillActiveInk,
            pressedContainerColor = SiloPeach,
            pressedContentColor = CastPillActiveInk,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f),
        border = ClickableSurfaceDefaults.border(
            border = Border(border = BorderStroke(1.dp, CastPillBorderIdle), shape = pillShape),
            focusedBorder = Border(border = BorderStroke(2.dp, Color.White), shape = pillShape),
        ),
        modifier = cardModifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .height(72.dp)
            .widthIn(min = 218.dp, max = 276.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 7.dp, end = 22.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(avatarSize)
                    .clip(CircleShape)
                    .background(DarkSurfaceElevated)
                    .border(
                        width = 1.dp,
                        color = if (isFocused) CastPillActiveInk.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.18f),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (!member.photoUrl.isNullOrBlank()) {
                    ThumbhashImage(
                        url = member.photoUrl,
                        thumbhash = member.photoThumbhash,
                        contentDescription = member.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    val initials = remember(member.name) {
                        member.name.trim().split(" ").filter { it.isNotEmpty() }.take(2)
                            .joinToString("") { it.first().uppercaseChar().toString() }
                            .ifEmpty { "?" }
                    }
                    Text(
                        text = initials,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isFocused) CastPillActiveInk else SiloPeach,
                        maxLines = 1,
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = member.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        lineHeight = 19.sp,
                    ),
                    color = nameColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!member.character.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = member.character!!,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.5.sp,
                            lineHeight = 16.sp,
                        ),
                        color = roleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
