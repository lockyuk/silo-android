package org.siloserver.silo.tv.ui.screens.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import kotlinx.coroutines.delay
import org.siloserver.silo.common.R as CommonR
import org.siloserver.silo.tv.ui.theme.SiloPeach
import java.util.Locale

internal val CinemaDockHeight = 48.dp
internal val CinemaDockRadius = 24.dp
internal val CinemaDockBg = Color(0xFF0E141D).copy(alpha = 0.96f)
internal val CinemaDockBorder = lerp(Color.White.copy(alpha = 0.14f), SiloPeach, 0.42f)

private val DockActiveTint = lerp(Color(0xFF0E141D), SiloPeach, 0.30f)
private val DockFocusWash = Color.White.copy(alpha = 0.14f)
private val DockActiveInk = Color(0xFF0A0E14)
private val DockMutedInk = Color(0xFF9AA6B8)
private val DockBackInk = Color(0xFFC9D3E3)
private val DockValueInk = Color(0xFF8291A8)

/**
 * One selectable or cycling option shown inside a drilled-in section of the
 * horizontal Cinema Dock Pill.
 */
data class TvCinemaDockOption(
    val id: String,
    val label: String,
    val value: String? = null,
    val isActive: Boolean = false,
    val isCycle: Boolean = false,
    /** When true, picking this option automatically returns to the main pause dock. */
    val returnToRootOnSelect: Boolean = !isCycle,
    val onClick: () -> Unit,
)

private enum class CinemaDockSection {
    Subtitles,
    Audio,
    Chapters,
    Options,
}

private enum class DockSlotCap { Start, Middle, End, Single }

private fun dockCapShape(cap: DockSlotCap): Shape = when (cap) {
    DockSlotCap.Start -> RoundedCornerShape(topStart = CinemaDockRadius, bottomStart = CinemaDockRadius)
    DockSlotCap.End -> RoundedCornerShape(topEnd = CinemaDockRadius, bottomEnd = CinemaDockRadius)
    DockSlotCap.Single -> RoundedCornerShape(CinemaDockRadius)
    DockSlotCap.Middle -> RectangleShape
}

/**
 * Horizontal Morphing Cinema Dock Pill — full-width pill sharing exact height,
 * radius, and horizontal edges with the glass scrubber pill directly below it:
 *
 * - **Root dock:** `[ ▶ Resume/Pause | Subtitles · EN | Audio · … | Chapters | Up Next | Options   …   ‹ Exit ]`
 *   with flush left and right rounded endcaps (zero horizontal shift!).
 * - **In-place morphing drill-in:** Selecting Subtitles, Audio, Chapters, or
 *   Options morphs this pill in place. Picking any track/chapter immediately
 *   applies it and returns smoothly to the main pause dock.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvPlayerTransportCluster(
    isPlaying: Boolean,
    onSkipBack: () -> Unit,
    onPlayPause: () -> Unit,
    onSkipForward: () -> Unit,
    onOpenQuickSubtitles: () -> Unit,
    onUpNext: (() -> Unit)? = null,
    onOpenHUD: () -> Unit,
    onClose: () -> Unit,
    playPauseFocus: FocusRequester,
    onMoveUpToScrubber: () -> Unit,
    modifier: Modifier = Modifier,
    onMoveDownToScrubber: (() -> Unit)? = null,
    skipBackSeconds: Int = 10,
    skipForwardSeconds: Int = 30,
    subtitlesValue: String? = null,
    audioValue: String? = null,
    optionsValue: String? = null,
    subtitleOptions: List<TvCinemaDockOption> = emptyList(),
    audioOptions: List<TvCinemaDockOption> = emptyList(),
    chapterOptions: List<TvCinemaDockOption> = emptyList(),
    quickOptions: List<TvCinemaDockOption> = emptyList(),
) {
    var drilledSection by remember { mutableStateOf<CinemaDockSection?>(null) }
    var pendingReturnSection by remember { mutableStateOf<CinemaDockSection?>(null) }

    val subsFocus = remember { FocusRequester() }
    val audioFocus = remember { FocusRequester() }
    val chaptersFocus = remember { FocusRequester() }
    val optionsFocus = remember { FocusRequester() }

    fun rootRequesterFor(section: CinemaDockSection): FocusRequester = when (section) {
        CinemaDockSection.Subtitles -> subsFocus
        CinemaDockSection.Audio -> audioFocus
        CinemaDockSection.Chapters -> chaptersFocus
        CinemaDockSection.Options -> optionsFocus
    }

    fun drillOutToRoot() {
        val current = drilledSection ?: return
        pendingReturnSection = current
        drilledSection = null
    }

    BackHandler(enabled = drilledSection != null) {
        drillOutToRoot()
    }

    // Restore focus to the originating root slot after drilling out.
    LaunchedEffect(drilledSection, pendingReturnSection) {
        val target = pendingReturnSection
        if (drilledSection == null && target != null) {
            val requester = rootRequesterFor(target)
            repeat(4) {
                withFrameNanos { }
                if (runCatching { requester.requestFocus() }.getOrDefault(false)) {
                    pendingReturnSection = null
                    return@LaunchedEffect
                }
            }
            pendingReturnSection = null
        }
    }

    val pillShape = RoundedCornerShape(CinemaDockRadius)
    val middleScroll = rememberScrollState()

    LaunchedEffect(drilledSection) {
        middleScroll.scrollTo(0)
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(CinemaDockHeight)
                .clip(pillShape)
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                )
                .horizontalScroll(middleScroll)
                .focusGroup()
                .onPreviewKeyEvent { event ->
                    when {
                        drilledSection != null && (event.key == Key.Back || event.key == Key.Escape) -> {
                            if (event.type == KeyEventType.KeyUp) drillOutToRoot()
                            true
                        }
                        event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown && onMoveDownToScrubber != null -> {
                            drilledSection = null
                            pendingReturnSection = null
                            onMoveDownToScrubber()
                            true
                        }
                        event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp && onMoveDownToScrubber == null -> {
                            drilledSection = null
                            pendingReturnSection = null
                            onMoveUpToScrubber()
                            true
                        }
                        else -> false
                    }
                },
            horizontalArrangement = Arrangement.spacedBy(1.5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val activeSection = drilledSection
            if (activeSection == null) {
                // ---- ROOT CINEMA DOCK PILL (hugs its items cleanly, no dead gap) ----
                CinemaDockRootSlot(
                    icon = Icons.Rounded.FastRewind,
                    label = "↺ ${skipBackSeconds}s",
                    value = null,
                    cap = DockSlotCap.Start,
                    onClick = onSkipBack,
                )

                CinemaDockRootSlot(
                    icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    label = stringResource(
                        if (isPlaying) CommonR.string.player_audio_pause else CommonR.string.player_audio_play,
                    ),
                    value = null,
                    cap = DockSlotCap.Middle,
                    isPrimary = true,
                    focusRequester = playPauseFocus,
                    onClick = onPlayPause,
                )

                CinemaDockRootSlot(
                    icon = Icons.Rounded.FastForward,
                    label = "${skipForwardSeconds}s ↻",
                    value = null,
                    cap = DockSlotCap.Middle,
                    onClick = onSkipForward,
                )

                CinemaDockRootSlot(
                    icon = Icons.Rounded.Subtitles,
                    label = stringResource(CommonR.string.player_hud_subtitles),
                    value = compactDockValue(subtitlesValue),
                    cap = DockSlotCap.Middle,
                    focusRequester = subsFocus,
                    onClick = {
                        if (subtitleOptions.isNotEmpty()) {
                            drilledSection = CinemaDockSection.Subtitles
                        } else {
                            onOpenQuickSubtitles()
                        }
                    },
                )

                if (audioOptions.isNotEmpty()) {
                    CinemaDockRootSlot(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        label = stringResource(CommonR.string.options_tabAudio),
                        value = compactDockValue(audioValue),
                        cap = DockSlotCap.Middle,
                        focusRequester = audioFocus,
                        onClick = { drilledSection = CinemaDockSection.Audio },
                    )
                }

                if (chapterOptions.isNotEmpty()) {
                    CinemaDockRootSlot(
                        icon = Icons.AutoMirrored.Rounded.List,
                        label = stringResource(CommonR.string.options_tabChapters),
                        value = null,
                        cap = DockSlotCap.Middle,
                        focusRequester = chaptersFocus,
                        onClick = { drilledSection = CinemaDockSection.Chapters },
                    )
                }

                onUpNext?.let { showUpNext ->
                    CinemaDockRootSlot(
                        icon = Icons.Rounded.SkipNext,
                        label = stringResource(CommonR.string.player_transport_upNext),
                        value = null,
                        cap = DockSlotCap.Middle,
                        onClick = showUpNext,
                    )
                }

                CinemaDockRootSlot(
                    icon = Icons.Rounded.Tune,
                    label = stringResource(CommonR.string.player_hud_options),
                    value = compactDockValue(optionsValue),
                    cap = DockSlotCap.Middle,
                    focusRequester = optionsFocus,
                    onClick = {
                        if (quickOptions.isNotEmpty()) {
                            drilledSection = CinemaDockSection.Options
                        } else {
                            onOpenHUD()
                        }
                    },
                )

                CinemaDockRootSlot(
                    icon = Icons.Rounded.ChevronLeft,
                    label = stringResource(CommonR.string.player_transport_close),
                    value = null,
                    cap = DockSlotCap.End,
                    isBackStyle = true,
                    onClick = onClose,
                )
            } else {
                // ---- DRILLED-IN HORIZONTAL MORPH ----
                val (sectionLabel, sectionIcon, options) = when (activeSection) {
                    CinemaDockSection.Subtitles -> Triple(
                        stringResource(CommonR.string.player_hud_subtitles),
                        Icons.Rounded.Subtitles,
                        subtitleOptions,
                    )
                    CinemaDockSection.Audio -> Triple(
                        stringResource(CommonR.string.options_tabAudio),
                        Icons.AutoMirrored.Rounded.VolumeUp,
                        audioOptions,
                    )
                    CinemaDockSection.Chapters -> Triple(
                        stringResource(CommonR.string.options_tabChapters),
                        Icons.AutoMirrored.Rounded.List,
                        chapterOptions,
                    )
                    CinemaDockSection.Options -> Triple(
                        stringResource(CommonR.string.player_hud_options),
                        Icons.Rounded.Tune,
                        quickOptions,
                    )
                }

                val optionRequesters = remember(activeSection, options.size) {
                    List(options.size) { FocusRequester() }
                }
                val backRequester = remember(activeSection) { FocusRequester() }

                LaunchedEffect(activeSection) {
                    val activeIdx = options.indexOfFirst { it.isActive }.takeIf { it >= 0 } ?: 0
                    val target = optionRequesters.getOrNull(activeIdx) ?: backRequester
                    repeat(4) {
                        withFrameNanos { }
                        if (runCatching { target.requestFocus() }.getOrDefault(false)) {
                            return@LaunchedEffect
                        }
                    }
                }

                CinemaDockHeaderCap(
                    icon = sectionIcon,
                    label = sectionLabel,
                )

                options.forEachIndexed { idx, opt ->
                    key("${activeSection}_${opt.id}") {
                        CinemaDockOptionSlot(
                            option = opt,
                            staggerIndex = idx,
                            focusRequester = optionRequesters[idx],
                            onSelect = {
                                opt.onClick()
                                if (opt.returnToRootOnSelect) {
                                    drillOutToRoot()
                                }
                            },
                        )
                    }
                }

                CinemaDockBackCap(
                    label = stringResource(CommonR.string.common_back),
                    staggerIndex = options.size,
                    focusRequester = backRequester,
                    onClick = { drillOutToRoot() },
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CinemaDockRootSlot(
    icon: ImageVector,
    label: String,
    value: String?,
    cap: DockSlotCap,
    isPrimary: Boolean = false,
    isBackStyle: Boolean = false,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = dockCapShape(cap)

    val bg by animateColorAsState(
        targetValue = when {
            isPrimary -> SiloPeach
            isFocused -> DockFocusWash
            else -> Color.Transparent
        },
        animationSpec = tween(130),
        label = "dockRootBg",
    )
    val fg by animateColorAsState(
        targetValue = when {
            isPrimary -> DockActiveInk
            isFocused -> Color.White
            isBackStyle -> DockBackInk
            else -> DockMutedInk
        },
        animationSpec = tween(130),
        label = "dockRootFg",
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = bg,
            contentColor = fg,
            focusedContainerColor = if (isPrimary) SiloPeach else DockFocusWash,
            focusedContentColor = if (isPrimary) DockActiveInk else Color.White,
            pressedContainerColor = SiloPeach,
            pressedContentColor = DockActiveInk,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(border = BorderStroke(0.dp, Color.Transparent), shape = shape),
            focusedBorder = Border(border = BorderStroke(2.dp, Color.White), shape = shape),
        ),
        modifier = Modifier
            .fillMaxHeight()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(
                    start = if (cap == DockSlotCap.Start) 20.dp else 15.dp,
                    end = if (cap == DockSlotCap.End) 20.dp else 15.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                fontSize = 13.5.sp,
                fontWeight = if (isPrimary || isFocused) FontWeight.Bold else FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!value.isNullOrBlank()) {
                Text(
                    text = value,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    color = if (isFocused) Color.White else DockValueInk,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun CinemaDockHeaderCap(
    icon: ImageVector,
    label: String,
) {
    val shape = dockCapShape(DockSlotCap.Start)
    Row(
        modifier = Modifier
            .fillMaxHeight()
            .clip(shape)
            .background(SiloPeach)
            .focusProperties { canFocus = false }
            .padding(start = 20.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = DockActiveInk,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            color = DockActiveInk,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CinemaDockOptionSlot(
    option: TvCinemaDockOption,
    staggerIndex: Int,
    focusRequester: FocusRequester,
    onSelect: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val enterProgress = remember(option.id) { Animatable(0f) }
    LaunchedEffect(option.id) {
        delay((staggerIndex * 18L).coerceAtMost(100L))
        enterProgress.animateTo(1f, animationSpec = tween(170))
    }

    val bg = when {
        option.isActive -> DockActiveTint
        isFocused -> DockFocusWash
        else -> Color.Transparent
    }
    val fg = when {
        option.isActive || isFocused -> Color.White
        else -> DockMutedInk
    }
    val drawBottomAccentBar = option.isActive && !isFocused

    Surface(
        onClick = onSelect,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(RectangleShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = bg,
            contentColor = fg,
            focusedContainerColor = if (option.isActive) DockActiveTint else DockFocusWash,
            focusedContentColor = Color.White,
            pressedContainerColor = SiloPeach,
            pressedContentColor = DockActiveInk,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(border = BorderStroke(0.dp, Color.Transparent), shape = RectangleShape),
            focusedBorder = Border(border = BorderStroke(2.dp, Color.White), shape = RectangleShape),
        ),
        modifier = Modifier
            .fillMaxHeight()
            .graphicsLayer {
                alpha = enterProgress.value
                translationX = (1f - enterProgress.value) * -10f
            }
            .drawWithContent {
                drawContent()
                if (drawBottomAccentBar) {
                    val barHeight = 2.5.dp.toPx()
                    drawRect(
                        color = SiloPeach,
                        topLeft = Offset(0f, size.height - barHeight),
                        size = Size(size.width, barHeight),
                    )
                }
            }
            .focusRequester(focusRequester),
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Text(
                text = option.label,
                fontSize = 13.sp,
                fontWeight = if (option.isActive || isFocused) FontWeight.SemiBold else FontWeight.Medium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!option.value.isNullOrBlank()) {
                Text(
                    text = option.value.uppercase(Locale.getDefault()),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = if (option.isCycle) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    color = if (option.isCycle) SiloPeach else if (isFocused) Color.White else DockValueInk,
                    maxLines = 1,
                )
            }
            if (option.isActive) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = SiloPeach,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CinemaDockBackCap(
    label: String,
    staggerIndex: Int,
    focusRequester: FocusRequester,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = dockCapShape(DockSlotCap.End)

    val enterProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay((staggerIndex * 18L).coerceAtMost(100L))
        enterProgress.animateTo(1f, animationSpec = tween(170))
    }

    val fg = if (isFocused) Color.White else DockBackInk

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (isFocused) DockFocusWash else Color.Transparent,
            contentColor = fg,
            focusedContainerColor = DockFocusWash,
            focusedContentColor = Color.White,
            pressedContainerColor = SiloPeach,
            pressedContentColor = DockActiveInk,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(border = BorderStroke(0.dp, Color.Transparent), shape = shape),
            focusedBorder = Border(border = BorderStroke(2.dp, Color.White), shape = shape),
        ),
        modifier = Modifier
            .fillMaxHeight()
            .graphicsLayer {
                alpha = enterProgress.value
                translationX = (1f - enterProgress.value) * -10f
            }
            .focusRequester(focusRequester),
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(start = 14.dp, end = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.ChevronLeft,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
            )
        }
    }
}

private fun compactDockValue(raw: String?): String? {
    val cleaned = raw?.trim()?.takeIf { it.isNotBlank() } ?: return null
    return cleaned.take(10).uppercase(Locale.getDefault())
}
