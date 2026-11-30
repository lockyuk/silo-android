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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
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
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import kotlinx.coroutines.delay
import org.siloserver.silo.common.R as CommonR
import org.siloserver.silo.tv.ui.theme.OpsBorderIdle
import org.siloserver.silo.tv.ui.theme.OpsMuted
import org.siloserver.silo.tv.ui.theme.OpsSurface
import org.siloserver.silo.tv.ui.theme.OpsSurfaceTranslucent
import org.siloserver.silo.tv.ui.theme.SiloOnPeach
import org.siloserver.silo.tv.ui.theme.SiloOpsAlignedPlatformStyle
import org.siloserver.silo.tv.ui.theme.SiloOpsPanelShape
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.siloOpsCornerNotch
import java.util.Locale

internal val CinemaDockHeight = 50.dp
internal val CinemaDockBg = Color(0xDC0B1018)
internal val CinemaDockBorder: Color get() = lerp(OpsBorderIdle, SiloPeach, 0.34f)

private val DockHairline = Color.White.copy(alpha = 0.09f)
private val DockBarEndCapShape = RoundedCornerShape(10.dp)
private val DockInnerSlotShape = RoundedCornerShape(10.dp)
private val DockActiveTint: Color get() = lerp(OpsSurface, SiloPeach, 0.18f)
private val DockPrimaryIdleBg: Color get() = lerp(OpsSurface, SiloPeach, 0.14f)
private val DockActiveInk: Color get() = SiloOnPeach
private val DockMutedInk = OpsMuted
private val DockBackInk = Color(0xFFC9D3E3)
private val DockValueInk = Color(0xFF8291A8)

@Composable
private fun CinemaDockDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .fillMaxHeight()
            .background(DockHairline),
    )
}

/**
 * One selectable or cycling option shown inside a drilled-in section of the
 * horizontal Cinema Dock.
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

enum class TvCinemaDockSection {
    Subtitles,
    Audio,
    Chapters,
    Options,
    Stats,
}

data class TvCinemaDockSectionRequest(
    val section: TvCinemaDockSection,
    val nonce: Int,
)

/**
 * Horizontal Morphing Cinema Dock Pill — full-width pill sharing exact height,
 * radius, and horizontal edges with the glass scrubber pill directly below it:
 *
 * - **Root dock:** `[ ▶ Resume/Pause | Subtitles · EN | Audio · … | Chapters | Up Next | Options   …   ‹ Exit ]`
 *   with flush left and right rounded endcaps (zero horizontal shift!).
 * - **In-place morphing drill-in:** Selecting Subtitles, Audio, Chapters,
 *   Options, or Stats morphs this bar cleanly in place without covering the video.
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
    statsOptions: List<TvCinemaDockOption> = emptyList(),
    requestedSection: TvCinemaDockSectionRequest? = null,
) {
    var drilledSection by remember { mutableStateOf<TvCinemaDockSection?>(null) }
    var pendingReturnSection by remember { mutableStateOf<TvCinemaDockSection?>(null) }

    LaunchedEffect(requestedSection?.nonce) {
        requestedSection?.let { req ->
            drilledSection = req.section
        }
    }

    val subsFocus = remember { FocusRequester() }
    val audioFocus = remember { FocusRequester() }
    val chaptersFocus = remember { FocusRequester() }
    val optionsFocus = remember { FocusRequester() }

    fun rootRequesterFor(section: TvCinemaDockSection): FocusRequester = when (section) {
        TvCinemaDockSection.Subtitles -> subsFocus
        TvCinemaDockSection.Audio -> audioFocus
        TvCinemaDockSection.Chapters -> chaptersFocus
        TvCinemaDockSection.Options, TvCinemaDockSection.Stats -> optionsFocus
    }

    fun drillOutToRoot() {
        val current = drilledSection ?: return
        if (current == TvCinemaDockSection.Stats) {
            drilledSection = TvCinemaDockSection.Options
            return
        }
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

    val middleScroll = rememberScrollState()

    LaunchedEffect(drilledSection) {
        middleScroll.scrollTo(0)
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.CenterStart,
    ) {
        val activeSection = drilledSection
        if (activeSection == null) {
            // ---- ONE CONTINUOUS FULL-WIDTH SILO OPS BAR (Left Transport | Clean Center | Right Tracks & Options) ----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CinemaDockHeight)
                    .clip(SiloOpsPanelShape)
                    .background(CinemaDockBg, SiloOpsPanelShape)
                    .border(1.dp, Color.White.copy(alpha = 0.14f), SiloOpsPanelShape)
                    .siloOpsCornerNotch(visible = true, color = SiloPeach.copy(alpha = 0.45f), notchSize = 8.dp)
                    .padding(horizontal = 6.dp, vertical = 5.dp)
                    .focusGroup()
                    .onPreviewKeyEvent { event ->
                        when {
                            event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown && onMoveDownToScrubber != null -> {
                                onMoveDownToScrubber()
                                true
                            }
                            event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp && onMoveDownToScrubber == null -> {
                                onMoveUpToScrubber()
                                true
                            }
                            else -> false
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    CinemaDockRootSlot(
                        icon = Icons.Rounded.FastRewind,
                        label = "${skipBackSeconds}s",
                        value = null,
                        slotShape = DockInnerSlotShape,
                        onClick = onSkipBack,
                    )

                    CinemaDockRootSlot(
                        icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        label = stringResource(
                            if (isPlaying) CommonR.string.player_audio_pause else CommonR.string.player_audio_play,
                        ),
                        value = null,
                        isPrimary = true,
                        slotShape = DockInnerSlotShape,
                        focusRequester = playPauseFocus,
                        onClick = onPlayPause,
                    )

                    CinemaDockRootSlot(
                        icon = Icons.Rounded.FastForward,
                        label = "${skipForwardSeconds}s",
                        value = null,
                        slotShape = DockInnerSlotShape,
                        onClick = onSkipForward,
                    )

                    onUpNext?.let { showUpNext ->
                        CinemaDockRootSlot(
                            icon = Icons.Rounded.SkipNext,
                            label = stringResource(CommonR.string.player_transport_upNext),
                            value = null,
                            slotShape = DockInnerSlotShape,
                            onClick = showUpNext,
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .horizontalScroll(middleScroll),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    CinemaDockRootSlot(
                        icon = Icons.Rounded.Subtitles,
                        label = stringResource(CommonR.string.player_hud_subtitles),
                        value = compactDockValue(subtitlesValue),
                        slotShape = DockInnerSlotShape,
                        focusRequester = subsFocus,
                        onClick = {
                            if (subtitleOptions.isNotEmpty()) {
                                drilledSection = TvCinemaDockSection.Subtitles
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
                            slotShape = DockInnerSlotShape,
                            focusRequester = audioFocus,
                            onClick = { drilledSection = TvCinemaDockSection.Audio },
                        )
                    }

                    if (chapterOptions.isNotEmpty()) {
                        CinemaDockRootSlot(
                            icon = Icons.AutoMirrored.Rounded.List,
                            label = stringResource(CommonR.string.options_tabChapters),
                            value = null,
                            slotShape = DockInnerSlotShape,
                            focusRequester = chaptersFocus,
                            onClick = { drilledSection = TvCinemaDockSection.Chapters },
                        )
                    }

                    CinemaDockRootSlot(
                        icon = Icons.Rounded.Tune,
                        label = stringResource(CommonR.string.player_hud_options),
                        value = compactDockValue(optionsValue),
                        slotShape = DockInnerSlotShape,
                        focusRequester = optionsFocus,
                        onClick = {
                            if (quickOptions.isNotEmpty()) {
                                drilledSection = TvCinemaDockSection.Options
                            } else {
                                onOpenHUD()
                            }
                        },
                    )

                    CinemaDockRootSlot(
                        icon = Icons.Rounded.ChevronLeft,
                        label = stringResource(CommonR.string.player_transport_close),
                        value = null,
                        isBackStyle = true,
                        slotShape = DockInnerSlotShape,
                        onClick = onClose,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CinemaDockHeight)
                    .clip(SiloOpsPanelShape)
                    .background(CinemaDockBg, SiloOpsPanelShape)
                    .border(1.dp, Color.White.copy(alpha = 0.14f), SiloOpsPanelShape)
                    .siloOpsCornerNotch(visible = true, color = SiloPeach.copy(alpha = 0.45f), notchSize = 8.dp)
                    .padding(horizontal = 6.dp, vertical = 5.dp)
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                    )
                    .focusGroup()
                    .onPreviewKeyEvent { event ->
                        when {
                            (event.key == Key.Back || event.key == Key.Escape) -> {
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
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // ---- ONE CONTINUOUS FULL-WIDTH DRILLED-IN BAR ----
                val (sectionLabel, sectionIcon, options) = when (activeSection) {
                    TvCinemaDockSection.Subtitles -> Triple(
                        stringResource(CommonR.string.player_hud_subtitles),
                        Icons.Rounded.Subtitles,
                        subtitleOptions,
                    )
                    TvCinemaDockSection.Audio -> Triple(
                        stringResource(CommonR.string.options_tabAudio),
                        Icons.AutoMirrored.Rounded.VolumeUp,
                        audioOptions,
                    )
                    TvCinemaDockSection.Chapters -> Triple(
                        stringResource(CommonR.string.options_tabChapters),
                        Icons.AutoMirrored.Rounded.List,
                        chapterOptions,
                    )
                    TvCinemaDockSection.Options -> Triple(
                        stringResource(CommonR.string.player_hud_options),
                        Icons.Rounded.Tune,
                        quickOptions,
                    )
                    TvCinemaDockSection.Stats -> Triple(
                        stringResource(CommonR.string.options_tabStats),
                        Icons.AutoMirrored.Rounded.List,
                        statsOptions,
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

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .horizontalScroll(middleScroll),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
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
    isPrimary: Boolean = false,
    isBackStyle: Boolean = false,
    slotShape: Shape = RectangleShape,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val accent = SiloPeach
    val onAccent = DockActiveInk

    val bg by animateColorAsState(
        targetValue = when {
            isFocused -> accent
            isPrimary -> DockPrimaryIdleBg
            else -> Color.Transparent
        },
        animationSpec = tween(120),
        label = "dockRootBg",
    )
    val fg by animateColorAsState(
        targetValue = when {
            isFocused -> onAccent
            isPrimary -> Color.White
            isBackStyle -> DockBackInk
            else -> Color(0xFFEAE5DF)
        },
        animationSpec = tween(120),
        label = "dockRootFg",
    )
    val drawPrimaryBottomBar = isPrimary && !isFocused

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(slotShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = bg,
            contentColor = fg,
            focusedContainerColor = accent,
            focusedContentColor = onAccent,
            pressedContainerColor = accent,
            pressedContentColor = onAccent,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(border = BorderStroke(0.dp, Color.Transparent), shape = slotShape),
            focusedBorder = Border(border = BorderStroke(0.dp, Color.Transparent), shape = slotShape),
        ),
        modifier = Modifier
            .fillMaxHeight()
            .drawWithContent {
                drawContent()
                if (drawPrimaryBottomBar) {
                    val barHeight = 2.dp.toPx()
                    drawRect(
                        color = accent,
                        topLeft = Offset(0f, size.height - barHeight),
                        size = Size(size.width, barHeight),
                    )
                }
            }
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 16.dp),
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
                style = LocalTextStyle.current.copy(platformStyle = SiloOpsAlignedPlatformStyle),
                fontSize = 13.5.sp,
                fontWeight = if (isPrimary || isFocused) FontWeight.Bold else FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!value.isNullOrBlank()) {
                val isOffValue = value.equals("OFF", ignoreCase = true)
                Text(
                    text = value,
                    style = LocalTextStyle.current.copy(platformStyle = SiloOpsAlignedPlatformStyle),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    color = when {
                        isFocused -> onAccent.copy(alpha = 0.78f)
                        isOffValue -> DockMutedInk
                        else -> accent
                    },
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
    Row(
        modifier = Modifier
            .fillMaxHeight()
            .clip(DockInnerSlotShape)
            .background(DockPrimaryIdleBg, DockInnerSlotShape)
            .focusProperties { canFocus = false }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SiloPeach,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            style = LocalTextStyle.current.copy(platformStyle = SiloOpsAlignedPlatformStyle),
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            color = SiloPeach,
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
    val accent = SiloPeach
    val onAccent = DockActiveInk

    val enterProgress = remember(option.id) { Animatable(0f) }
    LaunchedEffect(option.id) {
        delay((staggerIndex * 18L).coerceAtMost(100L))
        enterProgress.animateTo(1f, animationSpec = tween(150))
    }

    val bg = when {
        isFocused -> accent
        option.isActive -> DockActiveTint
        else -> Color.Transparent
    }
    val fg = when {
        isFocused -> onAccent
        option.isActive -> Color.White
        else -> DockMutedInk
    }
    val drawActiveBottomBar = option.isActive && !isFocused

    Surface(
        onClick = onSelect,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(DockInnerSlotShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = bg,
            contentColor = fg,
            focusedContainerColor = accent,
            focusedContentColor = onAccent,
            pressedContainerColor = accent,
            pressedContentColor = onAccent,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(border = BorderStroke(0.dp, Color.Transparent), shape = DockInnerSlotShape),
            focusedBorder = Border(border = BorderStroke(0.dp, Color.Transparent), shape = DockInnerSlotShape),
        ),
        modifier = Modifier
            .fillMaxHeight()
            .graphicsLayer {
                alpha = enterProgress.value
                translationX = (1f - enterProgress.value) * -10f
            }
            .drawWithContent {
                drawContent()
                if (drawActiveBottomBar) {
                    val barHeight = 2.5.dp.toPx()
                    drawRect(
                        color = accent,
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
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Text(
                text = option.label,
                style = LocalTextStyle.current.copy(platformStyle = SiloOpsAlignedPlatformStyle),
                fontSize = 13.sp,
                fontWeight = if (option.isActive || isFocused) FontWeight.SemiBold else FontWeight.Medium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!option.value.isNullOrBlank()) {
                Text(
                    text = option.value.uppercase(Locale.getDefault()),
                    style = LocalTextStyle.current.copy(platformStyle = SiloOpsAlignedPlatformStyle),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    color = when {
                        isFocused -> onAccent.copy(alpha = 0.78f)
                        option.isCycle -> accent
                        else -> DockValueInk
                    },
                    maxLines = 1,
                )
            }
            if (option.isActive) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = if (isFocused) onAccent else accent,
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
    val shape = DockBarEndCapShape
    val accent = SiloPeach
    val onAccent = DockActiveInk

    val enterProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay((staggerIndex * 18L).coerceAtMost(100L))
        enterProgress.animateTo(1f, animationSpec = tween(150))
    }

    val fg = if (isFocused) onAccent else DockBackInk

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (isFocused) accent else Color.Transparent,
            contentColor = fg,
            focusedContainerColor = accent,
            focusedContentColor = onAccent,
            pressedContainerColor = accent,
            pressedContentColor = onAccent,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(border = BorderStroke(0.dp, Color.Transparent), shape = shape),
            focusedBorder = Border(border = BorderStroke(0.dp, Color.Transparent), shape = shape),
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
                .padding(horizontal = 18.dp),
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
                style = LocalTextStyle.current.copy(platformStyle = SiloOpsAlignedPlatformStyle),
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
