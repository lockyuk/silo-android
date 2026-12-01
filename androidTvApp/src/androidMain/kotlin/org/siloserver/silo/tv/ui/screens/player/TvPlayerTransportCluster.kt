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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.HighQuality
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import org.siloserver.silo.tv.ui.theme.DarkSurface
import org.siloserver.silo.tv.ui.theme.FocusedContainer
import org.siloserver.silo.tv.ui.theme.FocusedContent
import org.siloserver.silo.tv.ui.theme.OpsBorderSubtle
import org.siloserver.silo.tv.ui.theme.OpsMuted
import org.siloserver.silo.tv.ui.theme.SiloOnSurface
import org.siloserver.silo.tv.ui.theme.SiloOpsAlignedPlatformStyle
import org.siloserver.silo.tv.ui.theme.SiloPeach
import java.util.Locale

internal val CinemaDockHeight = 48.dp
private val SilkIslandBg = DarkSurface.copy(alpha = 0.84f)
private val SilkIslandShape = RoundedCornerShape(999.dp)
private val SilkSlotShape = RoundedCornerShape(999.dp)
private val SilkActiveTint = SiloPeach.copy(alpha = 0.16f)

/**
 * One selectable or cycling option shown inside a drilled-in section of the
 * Obsidian Silk player bar.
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
    Quality,
    Aspect,
    Chapters,
    Options,
    Stats,
}

data class TvCinemaDockSectionRequest(
    val section: TvCinemaDockSection,
    val nonce: Int,
)

/**
 * Obsidian Silk Floating Capsules — clean split pill islands directly below
 * the scrubber (no redundant 10s/30s/Exit buttons; remote Left/Right & Back
 * handle skipping and exiting):
 *
 * - **Left:** Standalone Warm Ivory `▶ Resume / ❚❚ Pause` pill (or paired with
 *   `⏭ Up Next` in a smoked-glass pill island for series).
 * - **Right:** Smoked-glass pill island with `Subtitles · Audio · Quality ·
 *   Aspect · Chapters · Options`.
 * - **Drill-in:** Selecting any section morphs into a sleek rounded Obsidian
 *   Silk bar without obscuring the paused frame.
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
    qualityValue: String? = null,
    aspectValue: String? = null,
    optionsValue: String? = null,
    subtitleOptions: List<TvCinemaDockOption> = emptyList(),
    audioOptions: List<TvCinemaDockOption> = emptyList(),
    qualityOptions: List<TvCinemaDockOption> = emptyList(),
    aspectOptions: List<TvCinemaDockOption> = emptyList(),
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
    val qualityFocus = remember { FocusRequester() }
    val aspectFocus = remember { FocusRequester() }
    val chaptersFocus = remember { FocusRequester() }
    val optionsFocus = remember { FocusRequester() }

    fun rootRequesterFor(section: TvCinemaDockSection): FocusRequester = when (section) {
        TvCinemaDockSection.Subtitles -> subsFocus
        TvCinemaDockSection.Audio -> audioFocus
        TvCinemaDockSection.Quality -> qualityFocus
        TvCinemaDockSection.Aspect -> aspectFocus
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
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterStart,
    ) {
        val activeSection = drilledSection
        if (activeSection == null) {
            // ---- SPLIT FLOATING OBSIDIAN SILK PILL ISLANDS ----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CinemaDockHeight)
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
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // LEFT ISLAND: Standalone Warm Ivory Resume/Pause pill, or Resume + Up Next island on series
                val playPauseLabel = stringResource(
                    if (isPlaying) CommonR.string.player_audio_pause else CommonR.string.player_audio_play,
                )
                if (onUpNext != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .clip(SilkIslandShape)
                            .background(SilkIslandBg, SilkIslandShape)
                            .border(1.dp, OpsBorderSubtle, SilkIslandShape)
                            .padding(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        SilkDockSlot(
                            icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            label = playPauseLabel,
                            value = null,
                            isPrimary = true,
                            focusRequester = playPauseFocus,
                            onClick = onPlayPause,
                        )
                        SilkDockSlot(
                            icon = Icons.Rounded.SkipNext,
                            label = stringResource(CommonR.string.player_transport_upNext),
                            value = null,
                            onClick = onUpNext,
                        )
                    }
                } else {
                    SilkDockSlot(
                        icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        label = playPauseLabel,
                        value = null,
                        isPrimary = true,
                        standalonePrimary = true,
                        focusRequester = playPauseFocus,
                        onClick = onPlayPause,
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // RIGHT ISLAND: Subtitles · Audio · Quality · Aspect · Chapters · Options
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .clip(SilkIslandShape)
                        .background(SilkIslandBg, SilkIslandShape)
                        .border(1.dp, OpsBorderSubtle, SilkIslandShape)
                        .padding(5.dp)
                        .horizontalScroll(middleScroll),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    SilkDockSlot(
                        icon = Icons.Rounded.Subtitles,
                        label = stringResource(CommonR.string.player_hud_subtitles),
                        value = compactDockValue(subtitlesValue),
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
                        SilkDockSlot(
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            label = stringResource(CommonR.string.options_tabAudio),
                            value = compactDockValue(audioValue),
                            focusRequester = audioFocus,
                            onClick = { drilledSection = TvCinemaDockSection.Audio },
                        )
                    }

                    if (qualityOptions.isNotEmpty()) {
                        SilkDockSlot(
                            icon = Icons.Rounded.HighQuality,
                            label = "Quality",
                            value = compactDockValue(qualityValue),
                            focusRequester = qualityFocus,
                            onClick = { drilledSection = TvCinemaDockSection.Quality },
                        )
                    }

                    if (aspectOptions.isNotEmpty()) {
                        SilkDockSlot(
                            icon = Icons.Rounded.AspectRatio,
                            label = "Aspect",
                            value = compactDockValue(aspectValue),
                            focusRequester = aspectFocus,
                            onClick = { drilledSection = TvCinemaDockSection.Aspect },
                        )
                    }

                    if (chapterOptions.isNotEmpty()) {
                        SilkDockSlot(
                            icon = Icons.AutoMirrored.Rounded.List,
                            label = stringResource(CommonR.string.options_tabChapters),
                            value = null,
                            focusRequester = chaptersFocus,
                            onClick = { drilledSection = TvCinemaDockSection.Chapters },
                        )
                    }

                    SilkDockSlot(
                        icon = Icons.Rounded.Tune,
                        label = stringResource(CommonR.string.player_hud_options),
                        value = compactDockValue(optionsValue),
                        focusRequester = optionsFocus,
                        onClick = {
                            if (quickOptions.isNotEmpty()) {
                                drilledSection = TvCinemaDockSection.Options
                            } else {
                                onOpenHUD()
                            }
                        },
                    )
                }
            }
        } else {
            // ---- DRILLED-IN OBSIDIAN SILK PILL BAR ----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CinemaDockHeight)
                    .clip(SilkIslandShape)
                    .background(SilkIslandBg, SilkIslandShape)
                    .border(1.dp, OpsBorderSubtle, SilkIslandShape)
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
                    TvCinemaDockSection.Quality -> Triple(
                        "Quality",
                        Icons.Rounded.HighQuality,
                        qualityOptions,
                    )
                    TvCinemaDockSection.Aspect -> Triple(
                        "Aspect",
                        Icons.Rounded.AspectRatio,
                        aspectOptions,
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
                    SilkDockHeaderCap(
                        icon = sectionIcon,
                        label = sectionLabel,
                    )

                    options.forEachIndexed { idx, opt ->
                        key("${activeSection}_${opt.id}") {
                            SilkDockOptionSlot(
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

                SilkDockBackCap(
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
private fun SilkDockSlot(
    icon: ImageVector,
    label: String,
    value: String?,
    isPrimary: Boolean = false,
    standalonePrimary: Boolean = false,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val idleBg = when {
        isPrimary -> FocusedContainer
        else -> Color.Transparent
    }
    val idleFg = when {
        isPrimary -> FocusedContent
        else -> SiloOnSurface.copy(alpha = 0.90f)
    }

    val bg by animateColorAsState(
        targetValue = if (isFocused) FocusedContainer else idleBg,
        animationSpec = tween(120),
        label = "silkDockBg",
    )
    val fg by animateColorAsState(
        targetValue = if (isFocused) FocusedContent else idleFg,
        animationSpec = tween(120),
        label = "silkDockFg",
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(SilkSlotShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = bg,
            contentColor = fg,
            focusedContainerColor = FocusedContainer,
            focusedContentColor = FocusedContent,
            pressedContainerColor = FocusedContainer,
            pressedContentColor = FocusedContent,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = if (isPrimary) 1.03f else 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(if (standalonePrimary) 1.dp else 0.dp, if (standalonePrimary) FocusedContainer else Color.Transparent),
                shape = SilkSlotShape,
            ),
            focusedBorder = Border(
                border = BorderStroke(1.5.dp, if (isPrimary) SiloPeach else FocusedContainer),
                shape = SilkSlotShape,
            ),
        ),
        modifier = Modifier
            .then(if (standalonePrimary) Modifier.height(42.dp) else Modifier.fillMaxHeight())
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = if (standalonePrimary) 22.dp else if (isPrimary) 18.dp else 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = LocalTextStyle.current.copy(platformStyle = SiloOpsAlignedPlatformStyle),
                fontSize = 12.5.sp,
                fontWeight = if (isPrimary || isFocused) FontWeight.Bold else FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!value.isNullOrBlank()) {
                val isOff = value.equals("OFF", ignoreCase = true)
                Text(
                    text = value,
                    style = LocalTextStyle.current.copy(platformStyle = SiloOpsAlignedPlatformStyle),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = when {
                        isFocused -> FocusedContent.copy(alpha = 0.72f)
                        isOff -> OpsMuted.copy(alpha = 0.62f)
                        else -> SiloPeach.copy(alpha = 0.85f)
                    },
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SilkDockHeaderCap(
    icon: ImageVector,
    label: String,
) {
    Row(
        modifier = Modifier
            .fillMaxHeight()
            .focusProperties { canFocus = false }
            .padding(start = 12.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SiloPeach,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = label.uppercase(Locale.getDefault()),
            fontFamily = FontFamily.Monospace,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.1.sp,
            color = SiloPeach,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(18.dp)
                .background(OpsBorderSubtle),
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SilkDockOptionSlot(
    option: TvCinemaDockOption,
    staggerIndex: Int,
    focusRequester: FocusRequester,
    onSelect: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val enterProgress = remember(option.id) { Animatable(0f) }
    LaunchedEffect(option.id) {
        delay((staggerIndex * 16L).coerceAtMost(90L))
        enterProgress.animateTo(1f, animationSpec = tween(140))
    }

    val bg = when {
        isFocused -> FocusedContainer
        option.isActive -> SilkActiveTint
        else -> Color.Transparent
    }
    val fg = when {
        isFocused -> FocusedContent
        option.isActive -> SiloPeach
        else -> SiloOnSurface.copy(alpha = 0.82f)
    }

    Surface(
        onClick = onSelect,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(SilkSlotShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = bg,
            contentColor = fg,
            focusedContainerColor = FocusedContainer,
            focusedContentColor = FocusedContent,
            pressedContainerColor = FocusedContainer,
            pressedContentColor = FocusedContent,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(border = BorderStroke(0.dp, Color.Transparent), shape = SilkSlotShape),
            focusedBorder = Border(border = BorderStroke(0.dp, Color.Transparent), shape = SilkSlotShape),
        ),
        modifier = Modifier
            .fillMaxHeight()
            .graphicsLayer {
                alpha = enterProgress.value
                translationX = (1f - enterProgress.value) * -8f
            }
            .focusRequester(focusRequester),
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (option.isActive) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = if (isFocused) FocusedContent else SiloPeach,
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = option.label,
                style = LocalTextStyle.current.copy(platformStyle = SiloOpsAlignedPlatformStyle),
                fontSize = 12.5.sp,
                fontWeight = if (option.isActive || isFocused) FontWeight.SemiBold else FontWeight.Medium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!option.value.isNullOrBlank()) {
                Text(
                    text = option.value,
                    style = LocalTextStyle.current.copy(platformStyle = SiloOpsAlignedPlatformStyle),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = when {
                        isFocused -> FocusedContent.copy(alpha = 0.72f)
                        option.isCycle -> SiloPeach.copy(alpha = 0.88f)
                        else -> OpsMuted
                    },
                    maxLines = 1,
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SilkDockBackCap(
    label: String,
    staggerIndex: Int,
    focusRequester: FocusRequester,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val enterProgress = remember(Unit) { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay((staggerIndex * 16L).coerceAtMost(90L))
        enterProgress.animateTo(1f, animationSpec = tween(140))
    }

    val fg = if (isFocused) FocusedContent else OpsMuted

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(SilkSlotShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (isFocused) FocusedContainer else Color.Transparent,
            contentColor = fg,
            focusedContainerColor = FocusedContainer,
            focusedContentColor = FocusedContent,
            pressedContainerColor = FocusedContainer,
            pressedContentColor = FocusedContent,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(border = BorderStroke(0.dp, Color.Transparent), shape = SilkSlotShape),
            focusedBorder = Border(border = BorderStroke(0.dp, Color.Transparent), shape = SilkSlotShape),
        ),
        modifier = Modifier
            .fillMaxHeight()
            .graphicsLayer {
                alpha = enterProgress.value
                translationX = (1f - enterProgress.value) * -8f
            }
            .focusRequester(focusRequester),
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.ChevronLeft,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = LocalTextStyle.current.copy(platformStyle = SiloOpsAlignedPlatformStyle),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
            )
        }
    }
}

private fun compactDockValue(raw: String?): String? {
    val cleaned = raw?.trim()?.takeIf { it.isNotBlank() } ?: return null
    return cleaned.take(10)
}
