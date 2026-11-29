package org.siloserver.silo.tv.ui.shell

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalMovies
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalMovies
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import org.siloserver.silo.common.i18n.UiText
import org.siloserver.silo.common.ui.components.ProfileAvatarRef
import org.siloserver.silo.common.ui.components.ThumbhashImage
import org.siloserver.silo.common.ui.components.profileAvatarDisplayText
import org.siloserver.silo.common.ui.components.rememberProfileAvatarImage
import org.siloserver.silo.tv.ui.focus.claimFocusOrReport
import org.siloserver.silo.tv.ui.screens.player.TvPlayerChrome
import org.siloserver.silo.tv.ui.theme.SiloOnPeach
import org.siloserver.silo.tv.ui.theme.SiloOnSurface
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.TvSkyline
import org.siloserver.silo.tv.ui.theme.navRailLabel

private const val TopMenuSuppressionHandoffGraceMillis = 120L
private const val TopMenuHandoffTimeoutMillis = 500L

// Exact obsidian-pill palette copied from silo-final (.nav)
private val ClaudePillBg = Color(0xFF0E141D)
private val ClaudePillMutedInk = Color(0xFF9AA6B8)
private val ClaudePillBackInk = Color(0xFFC9D3E3)
private val ClaudePillActiveInk = Color(0xFF0A0E14)
private val ClaudePillBorderIdle = Color.White.copy(alpha = 0.12f)
private val ClaudePillBorderOpen = lerp(ClaudePillBorderIdle, SiloPeach, 0.40f)
private val ClaudePillLocFill = lerp(ClaudePillBg, SiloPeach, 0.30f)
private val ClaudePillFocusWash = Color.White.copy(alpha = 0.12f)
private val ClaudePillRadius = 22.dp
private val ClaudeSlotMidHeight = 36.dp
private val ClaudeSlotCapHeight = 42.dp

/**
 * A sub-page item rendered inside the in-rail drilled section of the Claude side menu.
 */
data class TvRailSubItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val isActive: Boolean = false,
    val isDestructive: Boolean = false,
    val showDividerAbove: Boolean = false,
    val onClick: () -> Unit,
)

private sealed class TvRailDrillSection {
    data class Library(val type: TvLibraryTabType) : TvRailDrillSection()
    data object ForYou : TvRailDrillSection()
    data object Profile : TvRailDrillSection()
}

/**
 * Layout constants shared by root screens and anchored overlays.
 * With the floating left glass rail, vertical clearance at the top is minimal
 * and leading clearance sits at [TvSkyline.safeAreaX].
 */
object TvTopMenuLayout {
    val barTopInset: Dp = TvSkyline.barTopInset
    val barHeight: Dp = TvSkyline.barHeight
    val leadingInset: Dp = TvSkyline.safeAreaX
    val trailingInset: Dp = TvSkyline.safeAreaX
    val profileMenuTopInset: Dp = TvSkyline.dropdownTopInset

    /** Compact top breathing room aligned with [TvPageBreadcrumbTopInset]. */
    val contentTopInset: Dp = 24.dp
}

private sealed class TvTopMenuFocus {
    data object Home : TvTopMenuFocus()
    data class Tab(val type: TvLibraryTabType) : TvTopMenuFocus()
    data object ForYou : TvTopMenuFocus()
    data object Calendar : TvTopMenuFocus()
    data object Search : TvTopMenuFocus()
    data object Extra : TvTopMenuFocus()
    data object Profile : TvTopMenuFocus()
}

private enum class SlotPosition { First, Middle, Last, Single }

private fun slotShapeFor(position: SlotPosition): Shape = when (position) {
    SlotPosition.First -> RoundedCornerShape(topStart = ClaudePillRadius, topEnd = ClaudePillRadius)
    SlotPosition.Last -> RoundedCornerShape(bottomStart = ClaudePillRadius, bottomEnd = ClaudePillRadius)
    SlotPosition.Single -> RoundedCornerShape(ClaudePillRadius)
    SlotPosition.Middle -> RectangleShape
}

private fun slotHeightFor(position: SlotPosition): Dp = when (position) {
    SlotPosition.First, SlotPosition.Last, SlotPosition.Single -> ClaudeSlotCapHeight
    SlotPosition.Middle -> ClaudeSlotMidHeight
}

/**
 * Floating left Claude-style navigation pill for Android TV.
 *
 * Mirrors `silo-final`'s `.nav` pill verbatim:
 * - Compact `48dp` rounded obsidian pill (`#0E141D`, `22dp` cap radius) at rest,
 *   smoothly expanding to `188dp` when focus enters.
 * - Zero horizontal padding inside the pill: highlight bars sweep 100% edge-to-edge
 *   with flush rounded top/bottom caps on the first and last slots.
 * - Distinct active vs location vs focus grammar:
 *   - Active leaf (`Home`, `Calendar`, `Search`) and drilled section headers fill
 *     solid warm peach (`SiloPeach`) with deep obsidian ink (`#0A0E14`).
 *   - Active parent sections (`Movies`, `Series`, `For You`, `Profile`) and active
 *     sub-pages render a 30% warm-peach tinted bar + `3dp` left accent strip.
 *   - Focused items draw a crisp `2dp` inset white ring so cursor focus and current
 *     location are always unambiguous.
 * - **In-rail drill-in / drill-out**: selecting or pressing Right on an expandable
 *   section transforms the pill in place — the chosen section becomes the solid
 *   peach header at top, its sub-items glide in below, and `‹ Back` sits at the
 *   bottom. Pressing Left, Back, or `‹ Back` glides back to the root list.
 */
@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun TvTopMenuBar(
    selectedRoot: TvRootDestination?,
    destinations: List<TvRootDestination>,
    accountState: TvAccountState,
    onSelectRoot: (TvRootDestination) -> Unit,
    onSelectTab: (TvLibraryTabType) -> Unit = {},
    onSearchClick: () -> Unit,
    onProfileClick: () -> Unit,
    onProfileDwell: () -> Unit = {},
    onProfileBlur: () -> Unit = {},
    onEnterProfileMenu: () -> Unit = {},
    onMoveDown: () -> Unit,
    isMenuFocused: Boolean,
    onMenuFocusChange: (focused: Boolean, focusedPanel: TvTopMenuPanel?) -> Unit,
    isFocusSuppressed: Boolean,
    focusRequest: Int,
    focusRequestTarget: TvTopMenuPanel? = null,
    focusRequestSuppressesDwell: Boolean = false,
    onInstallAnchorFocus: ((TvTopMenuPanel?) -> Boolean) -> Unit = {},
    profileFocusRequest: Int = 0,
    isSearchActive: Boolean = false,
    visibility: Float = 1f,
    openPanel: TvTopMenuPanel? = null,
    onDwell: (TvTopMenuPanel?) -> Unit = {},
    onEnterPanel: (TvTopMenuPanel) -> Unit = {},
    onTabAnchor: (TvTopMenuPanel, androidx.compose.ui.layout.LayoutCoordinates) -> Unit = { _, _ -> },
    librarySubItems: (TvLibraryTabType) -> List<TvRailSubItem> = { emptyList() },
    forYouSubItems: List<TvRailSubItem> = emptyList(),
    profileSubItems: List<TvRailSubItem> = emptyList(),
    extraRailItem: TvRailSubItem? = null,
    isProfileSectionActive: Boolean = false,
    onDrillStateChanged: (Boolean) -> Unit = {},
    drillOutRequest: Int = 0,
    modifier: Modifier = Modifier,
) {
    val homeFocusRequester = remember { FocusRequester() }
    val calendarFocusRequester = remember { FocusRequester() }
    val forYouFocusRequester = remember { FocusRequester() }
    val searchFocusRequester = remember { FocusRequester() }
    val extraFocusRequester = remember { FocusRequester() }
    val profileFocusRequester = remember { FocusRequester() }
    val tabFocusRequesters = remember {
        TvLibraryTabType.entries.associateWith { FocusRequester() }
    }

    var focusedButton by remember { mutableStateOf<TvTopMenuFocus?>(null) }
    var railHasFocus by remember { mutableStateOf(false) }
    var dwellSuppressedButton by remember { mutableStateOf<TvTopMenuFocus?>(null) }

    // In-rail drill state: null = root list, non-null = drilled into that section.
    var drilledSection by remember { mutableStateOf<TvRailDrillSection?>(null) }
    var pendingReturnSection by remember { mutableStateOf<TvRailDrillSection?>(null) }
    var lastHandledDrillOutRequest by remember { mutableStateOf(drillOutRequest) }

    // Report drill state to TvMainShell so Back drills out cleanly before navigating Home.
    LaunchedEffect(drilledSection) {
        onDrillStateChanged(drilledSection != null)
    }

    val handoffAnchor = dwellSuppressedButton?.takeIf { it != focusedButton }
    fun canFocusButton(focus: TvTopMenuFocus): Boolean =
        !isFocusSuppressed && (handoffAnchor == null || handoffAnchor == focus)

    LaunchedEffect(handoffAnchor) {
        if (handoffAnchor != null) {
            delay(TopMenuHandoffTimeoutMillis)
            if (dwellSuppressedButton == handoffAnchor) dwellSuppressedButton = null
        }
    }

    fun focusForRoot(root: TvRootDestination): TvTopMenuFocus = when (root) {
        TvRootDestination.Home -> TvTopMenuFocus.Home
        TvRootDestination.ForYou -> TvTopMenuFocus.ForYou
        TvRootDestination.Calendar -> TvTopMenuFocus.Calendar
        is TvRootDestination.LibraryType -> TvTopMenuFocus.Tab(root.type)
    }

    fun focusForPanel(panel: TvTopMenuPanel): TvTopMenuFocus = when (panel) {
        is TvTopMenuPanel.Root -> focusForRoot(panel.dest)
        TvTopMenuPanel.Profile -> TvTopMenuFocus.Profile
    }

    fun requesterForFocus(focus: TvTopMenuFocus): FocusRequester = when (focus) {
        TvTopMenuFocus.Home -> homeFocusRequester
        is TvTopMenuFocus.Tab -> tabFocusRequesters[focus.type] ?: homeFocusRequester
        TvTopMenuFocus.ForYou -> forYouFocusRequester
        TvTopMenuFocus.Calendar -> calendarFocusRequester
        TvTopMenuFocus.Search -> searchFocusRequester
        TvTopMenuFocus.Extra -> extraFocusRequester
        TvTopMenuFocus.Profile -> profileFocusRequester
    }

    fun requesterForDrillSection(section: TvRailDrillSection): FocusRequester = when (section) {
        is TvRailDrillSection.Library -> tabFocusRequesters[section.type] ?: homeFocusRequester
        TvRailDrillSection.ForYou -> forYouFocusRequester
        TvRailDrillSection.Profile -> profileFocusRequester
    }

    fun panelForFocus(focus: TvTopMenuFocus?): TvTopMenuPanel? = when (focus) {
        is TvTopMenuFocus.Tab ->
            TvTopMenuPanel.Root(TvRootDestination.LibraryType(focus.type))
        TvTopMenuFocus.ForYou -> TvTopMenuPanel.Root(TvRootDestination.ForYou)
        else -> null
    }

    fun selectedEntryRequester(): FocusRequester = when (val root = selectedRoot) {
        TvRootDestination.Home -> homeFocusRequester
        TvRootDestination.Calendar -> calendarFocusRequester
        is TvRootDestination.LibraryType -> tabFocusRequesters[root.type] ?: homeFocusRequester
        TvRootDestination.ForYou -> forYouFocusRequester
        null -> when {
            isSearchActive -> searchFocusRequester
            extraRailItem?.isActive == true -> extraFocusRequester
            isProfileSectionActive -> profileFocusRequester
            else -> homeFocusRequester
        }
    }

    fun drillOutToRoot() {
        val current = drilledSection ?: return
        pendingReturnSection = current
        drilledSection = null
    }

    // External Back request from TvMainShell drills out in place.
    LaunchedEffect(drillOutRequest) {
        if (drillOutRequest > lastHandledDrillOutRequest) {
            lastHandledDrillOutRequest = drillOutRequest
            drillOutToRoot()
        }
    }

    // Restore focus to the parent root item after drilling out.
    LaunchedEffect(drilledSection, pendingReturnSection) {
        val target = pendingReturnSection
        if (drilledSection == null && target != null) {
            val requester = requesterForDrillSection(target)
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

    // When focus completely leaves the rail (not mid-transition), settle back to root.
    LaunchedEffect(railHasFocus, drilledSection, pendingReturnSection) {
        if (!railHasFocus && drilledSection != null && pendingReturnSection == null) {
            delay(260)
            if (!railHasFocus) {
                drilledSection = null
            }
        }
    }

    val currentFocusRequestTarget by rememberUpdatedState(focusRequestTarget)
    val currentDestinations by rememberUpdatedState(destinations)
    var lastHandledFocusRequest by remember { mutableStateOf<Pair<Int, TvTopMenuPanel?>>(0 to null) }
    val focusRequestIdentity = focusRequest to focusRequestTarget
    val focusRequestTargetAvailable =
        isTopMenuFocusTargetAvailable(focusRequestTarget, destinations)

    LaunchedEffect(
        focusRequest,
        focusRequestTarget,
        isFocusSuppressed,
        focusRequestTargetAvailable,
    ) {
        lastHandledFocusRequest = handleTopMenuFocusRequestIfAvailable(
            requestIdentity = focusRequestIdentity,
            lastHandledRequest = lastHandledFocusRequest,
            isFocusSuppressed = isFocusSuppressed,
            isTargetAvailable = true,
            requestFocus = {
                // Always enter the rail cleanly at root level.
                drilledSection = null
                pendingReturnSection = null
                val explicitFocus = focusRequestTarget
                    ?.takeIf { focusRequestTargetAvailable }
                    ?.let(::focusForPanel)
                dwellSuppressedButton = explicitFocus.takeIf { focusRequestSuppressesDwell }
                val requester = explicitFocus?.let(::requesterForFocus) ?: selectedEntryRequester()
                requestTopMenuFocusUntilApplied(
                    awaitFrame = { withFrameNanos { } },
                    isTargetCurrent = {
                        currentFocusRequestTarget == focusRequestTarget &&
                            isTopMenuFocusTargetAvailable(focusRequestTarget, currentDestinations)
                    },
                    requestFocus = {
                        runCatching { requester.requestFocus() }.getOrDefault(false)
                    },
                )
            },
        )
    }

    // Report rail focus accurately whether at root or inside a drilled sub-menu.
    LaunchedEffect(railHasFocus, focusedButton, drilledSection) {
        val activeFocus = railHasFocus || focusedButton != null || drilledSection != null
        onMenuFocusChange(activeFocus, if (drilledSection == null) panelForFocus(focusedButton) else null)
    }

    LaunchedEffect(profileFocusRequest) {
        if (profileFocusRequest > 0) {
            drilledSection = null
            dwellSuppressedButton = TvTopMenuFocus.Profile
            withFrameNanos { }
            runCatching { profileFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(focusedButton, dwellSuppressedButton) {
        val focus = focusedButton
        val suppressed = dwellSuppressedButton
        if (suppressed != null && focus != null && focus != suppressed) {
            delay(TopMenuSuppressionHandoffGraceMillis)
            dwellSuppressedButton = null
        }
    }

    val isExpanded = isMenuFocused || railHasFocus || drilledSection != null || openPanel != null
    val railWidth by animateDpAsState(
        targetValue = if (isExpanded) TvSkyline.railExpandedWidth else TvSkyline.railCollapsedWidth,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "claudePillRailWidth",
    )
    val labelAlpha by animateFloatAsState(
        targetValue = if (isExpanded) 1f else 0f,
        animationSpec = tween(durationMillis = if (isExpanded) 180 else 90),
        label = "claudePillLabelAlpha",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isExpanded) ClaudePillBorderOpen else ClaudePillBorderIdle,
        animationSpec = tween(durationMillis = 180),
        label = "claudePillBorderColor",
    )

    val barEntryRequester = selectedEntryRequester()

    SideEffect {
        onInstallAnchorFocus { panel ->
            drilledSection = null
            val target = panel?.let(::focusForPanel)
            val requester = target?.let(::requesterForFocus) ?: selectedEntryRequester()
            val accepted = requester.claimFocusOrReport(
                target = "menu_anchor",
                action = "back_close_anchor",
            )
            if (accepted) dwellSuppressedButton = target
            accepted
        }
    }

    val pillShape = RoundedCornerShape(ClaudePillRadius)

    Box(
        modifier = modifier
            .padding(start = TvSkyline.railStartInset, top = TvSkyline.railTopInset)
            .graphicsLayer {
                alpha = visibility
                translationX = -size.width * (1f - visibility)
            },
        contentAlignment = Alignment.TopStart,
    ) {
        Column(
            modifier = Modifier
                .width(railWidth)
                .shadow(
                    elevation = if (isExpanded) 28.dp else 18.dp,
                    shape = pillShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.72f),
                    spotColor = Color.Black.copy(alpha = 0.78f),
                )
                .clip(pillShape)
                .background(ClaudePillBg.copy(alpha = if (isExpanded) 0.98f else 0.93f))
                .border(width = 1.dp, color = borderColor, shape = pillShape)
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                )
                .onFocusChanged { railHasFocus = it.hasFocus }
                .focusGroup()
                .focusProperties {
                    canFocus = !isFocusSuppressed
                    enter = {
                        dwellSuppressedButton?.let(::requesterForFocus) ?: barEntryRequester
                    }
                }
                .onPreviewKeyEvent { event ->
                    val currentDrill = drilledSection
                    if (currentDrill != null) {
                        when {
                            event.type == KeyEventType.KeyDown && event.key == Key.DirectionLeft -> {
                                drillOutToRoot()
                                true
                            }
                            event.type == KeyEventType.KeyUp &&
                                (event.key == Key.Back || event.key == Key.Escape) -> {
                                drillOutToRoot()
                                true
                            }
                            event.type == KeyEventType.KeyDown && event.key == Key.DirectionRight -> {
                                drilledSection = null
                                pendingReturnSection = null
                                onMoveDown()
                                true
                            }
                            else -> false
                        }
                    } else {
                        val focus = focusedButton
                        when {
                            event.type == KeyEventType.KeyDown && event.key == Key.DirectionRight -> {
                                when (focus) {
                                    is TvTopMenuFocus.Tab -> {
                                        if (librarySubItems(focus.type).isNotEmpty()) {
                                            drilledSection = TvRailDrillSection.Library(focus.type)
                                        } else {
                                            onMoveDown()
                                        }
                                    }
                                    TvTopMenuFocus.ForYou -> {
                                        if (forYouSubItems.isNotEmpty()) {
                                            drilledSection = TvRailDrillSection.ForYou
                                        } else {
                                            onMoveDown()
                                        }
                                    }
                                    TvTopMenuFocus.Profile -> {
                                        if (profileSubItems.isNotEmpty()) {
                                            drilledSection = TvRailDrillSection.Profile
                                        } else {
                                            onEnterProfileMenu()
                                        }
                                    }
                                    else -> onMoveDown()
                                }
                                true
                            }
                            (event.key == Key.DirectionCenter || event.key == Key.Enter) &&
                                focus is TvTopMenuFocus.Tab -> {
                                if (event.type == KeyEventType.KeyUp) {
                                    if (librarySubItems(focus.type).isNotEmpty()) {
                                        drilledSection = TvRailDrillSection.Library(focus.type)
                                    } else {
                                        onSelectTab(focus.type)
                                    }
                                }
                                true
                            }
                            else -> false
                        }
                    }
                },
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            val activeDrill = drilledSection
            if (activeDrill == null) {
                // ---- ROOT LEVEL ----
                // Order: visibleRoots (Home, Movies, Series, ..., For You, Calendar) + Search + Profile
                val totalRootSlots = destinations.size + 2
                destinations.forEachIndexed { index, destination ->
                    val slotPos = when (index) {
                        0 -> SlotPosition.First
                        else -> SlotPosition.Middle
                    }
                    when (destination) {
                        TvRootDestination.Home -> ClaudeRailSlot(
                            icon = Icons.Outlined.Home,
                            selectedIcon = Icons.Rounded.Home,
                            label = stringResource(CommonR.string.topBar_home),
                            slotPosition = slotPos,
                            isActiveLeaf = selectedRoot == TvRootDestination.Home,
                            isActiveLocation = false,
                            hasChildren = false,
                            isFocused = focusedButton == TvTopMenuFocus.Home,
                            isExpanded = isExpanded,
                            labelAlpha = labelAlpha,
                            canFocus = canFocusButton(TvTopMenuFocus.Home),
                            focusRequester = homeFocusRequester,
                            onFocusChanged = { hasFocus ->
                                focusedButton = if (hasFocus) {
                                    TvTopMenuFocus.Home
                                } else {
                                    focusedButton.takeUnless { it == TvTopMenuFocus.Home }
                                }
                            },
                            onClick = { onSelectRoot(TvRootDestination.Home) },
                        )

                        is TvRootDestination.LibraryType -> {
                            val type = destination.type
                            val panel = TvTopMenuPanel.Root(destination)
                            val subItems = librarySubItems(type)
                            val hasKids = subItems.isNotEmpty()
                            val isSelected = selectedRoot == destination
                            ClaudeRailSlot(
                                icon = type.railOutlinedIcon(),
                                selectedIcon = type.railFilledIcon(),
                                label = stringResource(type.titleRes),
                                slotPosition = slotPos,
                                isActiveLeaf = isSelected && !hasKids,
                                isActiveLocation = isSelected && hasKids,
                                hasChildren = hasKids,
                                isFocused = focusedButton == TvTopMenuFocus.Tab(type),
                                isExpanded = isExpanded,
                                labelAlpha = labelAlpha,
                                canFocus = canFocusButton(TvTopMenuFocus.Tab(type)),
                                focusRequester = tabFocusRequesters[type] ?: homeFocusRequester,
                                onFocusChanged = { hasFocus ->
                                    focusedButton = if (hasFocus) {
                                        TvTopMenuFocus.Tab(type)
                                    } else {
                                        focusedButton.takeUnless { it == TvTopMenuFocus.Tab(type) }
                                    }
                                },
                                onClick = {
                                    if (hasKids) {
                                        drilledSection = TvRailDrillSection.Library(type)
                                    } else {
                                        onSelectTab(type)
                                    }
                                },
                                modifier = Modifier.onGloballyPositioned { onTabAnchor(panel, it) },
                            )
                        }

                        TvRootDestination.ForYou -> {
                            val hasKids = forYouSubItems.isNotEmpty()
                            val isSelected = selectedRoot == TvRootDestination.ForYou
                            ClaudeRailSlot(
                                icon = Icons.Outlined.AutoAwesome,
                                selectedIcon = Icons.Rounded.AutoAwesome,
                                label = stringResource(CommonR.string.topBar_forYou),
                                slotPosition = slotPos,
                                isActiveLeaf = isSelected && !hasKids,
                                isActiveLocation = isSelected && hasKids,
                                hasChildren = hasKids,
                                isFocused = focusedButton == TvTopMenuFocus.ForYou,
                                isExpanded = isExpanded,
                                labelAlpha = labelAlpha,
                                canFocus = canFocusButton(TvTopMenuFocus.ForYou),
                                focusRequester = forYouFocusRequester,
                                onFocusChanged = { hasFocus ->
                                    focusedButton = if (hasFocus) {
                                        TvTopMenuFocus.ForYou
                                    } else {
                                        focusedButton.takeUnless { it == TvTopMenuFocus.ForYou }
                                    }
                                },
                                onClick = {
                                    if (hasKids) {
                                        drilledSection = TvRailDrillSection.ForYou
                                    } else {
                                        onSelectRoot(TvRootDestination.ForYou)
                                    }
                                },
                                modifier = Modifier.onGloballyPositioned {
                                    onTabAnchor(TvTopMenuPanel.Root(TvRootDestination.ForYou), it)
                                },
                            )
                        }

                        TvRootDestination.Calendar -> ClaudeRailSlot(
                            icon = Icons.Outlined.CalendarMonth,
                            selectedIcon = Icons.Rounded.CalendarMonth,
                            label = stringResource(CommonR.string.topBar_calendar),
                            slotPosition = slotPos,
                            isActiveLeaf = selectedRoot == TvRootDestination.Calendar,
                            isActiveLocation = false,
                            hasChildren = false,
                            isFocused = focusedButton == TvTopMenuFocus.Calendar,
                            isExpanded = isExpanded,
                            labelAlpha = labelAlpha,
                            canFocus = canFocusButton(TvTopMenuFocus.Calendar),
                            focusRequester = calendarFocusRequester,
                            onFocusChanged = { hasFocus ->
                                focusedButton = if (hasFocus) {
                                    TvTopMenuFocus.Calendar
                                } else {
                                    focusedButton.takeUnless { it == TvTopMenuFocus.Calendar }
                                }
                            },
                            onClick = { onSelectRoot(TvRootDestination.Calendar) },
                        )
                    }
                }

                // Search slot
                ClaudeRailSlot(
                    icon = Icons.Outlined.Search,
                    selectedIcon = Icons.Rounded.Search,
                    label = stringResource(CommonR.string.topBar_search),
                    slotPosition = if (totalRootSlots == 2) SlotPosition.First else SlotPosition.Middle,
                    isActiveLeaf = isSearchActive,
                    isActiveLocation = false,
                    hasChildren = false,
                    isFocused = focusedButton == TvTopMenuFocus.Search,
                    isExpanded = isExpanded,
                    labelAlpha = labelAlpha,
                    canFocus = canFocusButton(TvTopMenuFocus.Search),
                    focusRequester = searchFocusRequester,
                    onFocusChanged = { hasFocus ->
                        focusedButton = if (hasFocus) {
                            TvTopMenuFocus.Search
                        } else {
                            focusedButton.takeUnless { it == TvTopMenuFocus.Search }
                        }
                    },
                    onClick = onSearchClick,
                )

                // Optional extra leaf slot (used by demo/PoC surfaces such as Admin Ops)
                if (extraRailItem != null) {
                    ClaudeRailSlot(
                        icon = extraRailItem.icon,
                        selectedIcon = extraRailItem.icon,
                        label = extraRailItem.label,
                        slotPosition = SlotPosition.Middle,
                        isActiveLeaf = extraRailItem.isActive,
                        isActiveLocation = false,
                        hasChildren = false,
                        isFocused = focusedButton == TvTopMenuFocus.Extra,
                        isExpanded = isExpanded,
                        labelAlpha = labelAlpha,
                        canFocus = canFocusButton(TvTopMenuFocus.Extra),
                        focusRequester = extraFocusRequester,
                        onFocusChanged = { hasFocus ->
                            focusedButton = if (hasFocus) {
                                TvTopMenuFocus.Extra
                            } else {
                                focusedButton.takeUnless { it == TvTopMenuFocus.Extra }
                            }
                        },
                        onClick = extraRailItem.onClick,
                    )
                }

                // Profile slot (bottom rounded cap of the pill)
                val profileHasKids = profileSubItems.isNotEmpty()
                ClaudeRailProfileSlot(
                    accountState = accountState,
                    isActiveLocation = isProfileSectionActive,
                    hasChildren = profileHasKids,
                    isFocused = focusedButton == TvTopMenuFocus.Profile,
                    isExpanded = isExpanded,
                    labelAlpha = labelAlpha,
                    canFocus = canFocusButton(TvTopMenuFocus.Profile),
                    focusRequester = profileFocusRequester,
                    onFocusChanged = { hasFocus ->
                        focusedButton = if (hasFocus) {
                            TvTopMenuFocus.Profile
                        } else {
                            focusedButton.takeUnless { it == TvTopMenuFocus.Profile }
                        }
                        if (!hasFocus) onProfileBlur()
                    },
                    onClick = {
                        if (profileHasKids) {
                            drilledSection = TvRailDrillSection.Profile
                        } else {
                            onProfileClick()
                        }
                    },
                    modifier = Modifier.onGloballyPositioned {
                        onTabAnchor(TvTopMenuPanel.Profile, it)
                    },
                )
            } else {
                // ---- DRILLED-IN SECTION LEVEL ----
                // Top cap: solid peach non-focusable section header (.slot.hd)
                // Middle: section's sub-pages with staggered slide-in (.slot.sub)
                // Bottom cap: Back button (.slot.last .it.back)
                val (headerLabel, headerIcon, subItems, isProfileHeader) = when (activeDrill) {
                    is TvRailDrillSection.Library -> Quadruple(
                        stringResource(activeDrill.type.titleRes),
                        activeDrill.type.railFilledIcon(),
                        librarySubItems(activeDrill.type),
                        false,
                    )
                    TvRailDrillSection.ForYou -> Quadruple(
                        stringResource(CommonR.string.topBar_forYou),
                        Icons.Rounded.AutoAwesome,
                        forYouSubItems,
                        false,
                    )
                    TvRailDrillSection.Profile -> Quadruple(
                        accountState.shownName(),
                        Icons.Rounded.Home,
                        profileSubItems,
                        true,
                    )
                }

                val subRequesters = remember(activeDrill, subItems.size) {
                    List(subItems.size) { FocusRequester() }
                }
                val backRequester = remember(activeDrill) { FocusRequester() }

                // Focus the currently active sub-item (or first sub-item) upon drill-in.
                LaunchedEffect(activeDrill) {
                    val targetIdx = subItems.indexOfFirst { it.isActive }.takeIf { it >= 0 } ?: 0
                    val targetRequester = subRequesters.getOrNull(targetIdx) ?: backRequester
                    repeat(4) {
                        withFrameNanos { }
                        if (runCatching { targetRequester.requestFocus() }.getOrDefault(false)) {
                            return@LaunchedEffect
                        }
                    }
                }

                // 1. Top section header cap (solid warm peach, dark ink, non-focusable)
                ClaudeDrilledHeaderSlot(
                    label = headerLabel,
                    icon = headerIcon,
                    accountState = if (isProfileHeader) accountState else null,
                )

                // 2. Sub-page slots with staggered entrance
                subItems.forEachIndexed { idx, sub ->
                    key("${activeDrill}_${sub.id}") {
                        if (sub.showDividerAbove) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 2.dp)
                                    .height(1.dp)
                                    .background(Color.White.copy(alpha = 0.12f)),
                            )
                        }
                        ClaudeDrilledSubSlot(
                            item = sub,
                            staggerIndex = idx,
                            focusRequester = subRequesters[idx],
                            onClick = {
                                drilledSection = null
                                pendingReturnSection = null
                                sub.onClick()
                            },
                        )
                    }
                }

                // 3. Bottom rounded Back cap
                ClaudeDrilledBackSlot(
                    label = stringResource(CommonR.string.common_back),
                    staggerIndex = subItems.size,
                    focusRequester = backRequester,
                    onClick = { drillOutToRoot() },
                )
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

private fun TvLibraryTabType.railOutlinedIcon(): ImageVector = when (this) {
    TvLibraryTabType.Movies -> Icons.Outlined.LocalMovies
    TvLibraryTabType.Series -> Icons.Outlined.Tv
    TvLibraryTabType.Music -> Icons.Outlined.MusicNote
    TvLibraryTabType.Audiobooks -> Icons.Outlined.Headphones
}

private fun TvLibraryTabType.railFilledIcon(): ImageVector = when (this) {
    TvLibraryTabType.Movies -> Icons.Rounded.LocalMovies
    TvLibraryTabType.Series -> Icons.Rounded.Tv
    TvLibraryTabType.Music -> Icons.Rounded.MusicNote
    TvLibraryTabType.Audiobooks -> Icons.Rounded.Headphones
}

/** Minimal account view-data the rail + profile menu render. */
data class TvAccountState(
    val displayName: String? = null,
    val avatar: ProfileAvatarRef = ProfileAvatarRef.None,
    val subtitle: UiText? = null,
    val serverName: String = "",
)

@Composable
internal fun TvAccountState.shownName(): String =
    displayName ?: stringResource(CommonR.string.topBar_profileFallback)

/**
 * Edge-to-edge root slot inside the Claude floating pill.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ClaudeRailSlot(
    icon: ImageVector,
    selectedIcon: ImageVector,
    label: String,
    slotPosition: SlotPosition,
    isActiveLeaf: Boolean,
    isActiveLocation: Boolean,
    hasChildren: Boolean,
    isFocused: Boolean,
    isExpanded: Boolean,
    labelAlpha: Float,
    canFocus: Boolean,
    focusRequester: FocusRequester,
    onFocusChanged: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isInteractionFocused by interactionSource.collectIsFocusedAsState()
    LaunchedEffect(isInteractionFocused) { onFocusChanged(isInteractionFocused) }

    val shape = slotShapeFor(slotPosition)
    val slotHeight = slotHeightFor(slotPosition)
    val topExtra = if (slotPosition == SlotPosition.First) 4.dp else 0.dp
    val bottomExtra = if (slotPosition == SlotPosition.Last) 4.dp else 0.dp

    val targetContainer = when {
        isActiveLeaf -> SiloPeach
        isActiveLocation -> ClaudePillLocFill
        isFocused -> ClaudePillFocusWash
        else -> Color.Transparent
    }
    val targetContent = when {
        isActiveLeaf -> ClaudePillActiveInk
        isActiveLocation || isFocused -> Color.White
        else -> ClaudePillMutedInk
    }
    val containerColor by animateColorAsState(
        targetValue = targetContainer,
        animationSpec = tween(durationMillis = 140),
        label = "claudeSlotBg",
    )
    val contentColor by animateColorAsState(
        targetValue = targetContent,
        animationSpec = tween(durationMillis = 140),
        label = "claudeSlotFg",
    )

    val drawLeftAccentBar = isActiveLocation && !isFocused

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = containerColor,
            contentColor = contentColor,
            focusedContainerColor = if (isActiveLeaf) SiloPeach else if (isActiveLocation) ClaudePillLocFill else ClaudePillFocusWash,
            focusedContentColor = if (isActiveLeaf) ClaudePillActiveInk else Color.White,
            pressedContainerColor = SiloPeach,
            pressedContentColor = ClaudePillActiveInk,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(border = BorderStroke(0.dp, Color.Transparent), shape = shape),
            focusedBorder = Border(border = BorderStroke(2.dp, Color.White), shape = shape),
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(slotHeight)
            .drawWithContent {
                drawContent()
                if (drawLeftAccentBar) {
                    drawRect(
                        color = SiloPeach,
                        topLeft = Offset.Zero,
                        size = Size(width = 3.dp.toPx(), height = size.height),
                    )
                }
            }
            .focusProperties { this.canFocus = canFocus }
            .focusRequester(focusRequester),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 15.dp,
                    end = 12.dp,
                    top = topExtra,
                    bottom = bottomExtra,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            Box(
                modifier = Modifier.size(18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isActiveLeaf || isActiveLocation || isFocused) selectedIcon else icon,
                    contentDescription = label,
                    tint = contentColor,
                    modifier = Modifier.size(17.dp),
                )
            }
            if (isExpanded || labelAlpha > 0.01f) {
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = label,
                    style = navRailLabel,
                    fontSize = 13.5.sp,
                    fontWeight = if (isActiveLeaf || isActiveLocation || isFocused) FontWeight.SemiBold else FontWeight.Medium,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer { alpha = labelAlpha },
                )
                if (hasChildren) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier
                            .size(15.dp)
                            .graphicsLayer { alpha = labelAlpha * 0.78f },
                    )
                }
            }
        }
    }
}

/**
 * Bottom rounded-cap Profile slot inside the Claude pill.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ClaudeRailProfileSlot(
    accountState: TvAccountState,
    isActiveLocation: Boolean,
    hasChildren: Boolean,
    isFocused: Boolean,
    isExpanded: Boolean,
    labelAlpha: Float,
    canFocus: Boolean,
    focusRequester: FocusRequester,
    onFocusChanged: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isInteractionFocused by interactionSource.collectIsFocusedAsState()
    LaunchedEffect(isInteractionFocused) { onFocusChanged(isInteractionFocused) }

    val displayName = accountState.shownName()
    val shape = slotShapeFor(SlotPosition.Last)
    val targetContainer = when {
        isActiveLocation -> ClaudePillLocFill
        isFocused -> ClaudePillFocusWash
        else -> Color.Transparent
    }
    val targetContent = when {
        isActiveLocation || isFocused -> Color.White
        else -> ClaudePillBackInk
    }
    val containerColor by animateColorAsState(
        targetValue = targetContainer,
        animationSpec = tween(durationMillis = 140),
        label = "claudeProfileBg",
    )
    val contentColor by animateColorAsState(
        targetValue = targetContent,
        animationSpec = tween(durationMillis = 140),
        label = "claudeProfileFg",
    )
    val drawLeftAccentBar = isActiveLocation && !isFocused

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = containerColor,
            contentColor = contentColor,
            focusedContainerColor = if (isActiveLocation) ClaudePillLocFill else ClaudePillFocusWash,
            focusedContentColor = Color.White,
            pressedContainerColor = SiloPeach,
            pressedContentColor = ClaudePillActiveInk,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(border = BorderStroke(0.dp, Color.Transparent), shape = shape),
            focusedBorder = Border(border = BorderStroke(2.dp, Color.White), shape = shape),
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(ClaudeSlotCapHeight)
            .drawWithContent {
                drawContent()
                if (drawLeftAccentBar) {
                    drawRect(
                        color = SiloPeach,
                        topLeft = Offset.Zero,
                        size = Size(width = 3.dp.toPx(), height = size.height),
                    )
                }
            }
            .focusProperties { this.canFocus = canFocus }
            .focusRequester(focusRequester),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 13.dp, end = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            TvRailAvatarBadge(
                accountState = accountState,
                inverted = false,
            )
            if (isExpanded || labelAlpha > 0.01f) {
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = displayName,
                    style = navRailLabel,
                    fontSize = 13.5.sp,
                    fontWeight = if (isFocused || isActiveLocation) FontWeight.SemiBold else FontWeight.Medium,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer { alpha = labelAlpha },
                )
                if (hasChildren) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier
                            .size(15.dp)
                            .graphicsLayer { alpha = labelAlpha * 0.78f },
                    )
                }
            }
        }
    }
}

/**
 * Top non-focusable solid-peach cap shown when drilled into a section (`.slot.hd .it.sel`).
 */
@Composable
private fun ClaudeDrilledHeaderSlot(
    label: String,
    icon: ImageVector,
    accountState: TvAccountState?,
) {
    val shape = slotShapeFor(SlotPosition.First)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(ClaudeSlotCapHeight)
            .clip(shape)
            .background(SiloPeach)
            .focusProperties { canFocus = false },
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 14.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            if (accountState != null) {
                TvRailAvatarBadge(accountState = accountState, inverted = true)
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ClaudePillActiveInk,
                    modifier = Modifier.size(17.dp),
                )
            }
            Spacer(modifier = Modifier.width(11.dp))
            Text(
                text = label,
                style = navRailLabel,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = ClaudePillActiveInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Drilled sub-page slot (`.slot.sub`): slides in with staggered delay, active page
 * carries the 30% warm-peach tint + 3dp left accent strip, focus draws crisp 2dp white border.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ClaudeDrilledSubSlot(
    item: TvRailSubItem,
    staggerIndex: Int,
    focusRequester: FocusRequester,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val enterProgress = remember(item.id) { Animatable(0f) }
    LaunchedEffect(item.id) {
        delay((staggerIndex * 24L).coerceAtMost(140L))
        enterProgress.animateTo(1f, animationSpec = tween(durationMillis = 200))
    }

    val containerColor = when {
        item.isActive -> ClaudePillLocFill
        isFocused -> ClaudePillFocusWash
        else -> Color.Transparent
    }
    val contentColor = when {
        item.isDestructive && !isFocused -> TvPlayerChrome.StopText
        item.isActive || isFocused -> Color.White
        else -> ClaudePillMutedInk
    }
    val drawLeftAccentBar = item.isActive && !isFocused

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(shape = RectangleShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = containerColor,
            contentColor = contentColor,
            focusedContainerColor = if (item.isActive) ClaudePillLocFill else ClaudePillFocusWash,
            focusedContentColor = Color.White,
            pressedContainerColor = SiloPeach,
            pressedContentColor = ClaudePillActiveInk,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(border = BorderStroke(0.dp, Color.Transparent), shape = RectangleShape),
            focusedBorder = Border(border = BorderStroke(2.dp, Color.White), shape = RectangleShape),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(ClaudeSlotMidHeight)
            .graphicsLayer {
                alpha = enterProgress.value
                translationX = (1f - enterProgress.value) * -14f
            }
            .drawWithContent {
                drawContent()
                if (drawLeftAccentBar) {
                    drawRect(
                        color = SiloPeach,
                        topLeft = Offset.Zero,
                        size = Size(width = 3.dp.toPx(), height = size.height),
                    )
                }
            }
            .focusRequester(focusRequester),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 21.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            Text(
                text = item.label,
                style = navRailLabel,
                fontSize = 13.5.sp,
                fontWeight = if (item.isActive || isFocused) FontWeight.SemiBold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Bottom rounded-cap `‹ Back` slot in a drilled section (`.slot.last .it.back`).
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ClaudeDrilledBackSlot(
    label: String,
    staggerIndex: Int,
    focusRequester: FocusRequester,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = slotShapeFor(SlotPosition.Last)

    val enterProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay((staggerIndex * 24L).coerceAtMost(140L))
        enterProgress.animateTo(1f, animationSpec = tween(durationMillis = 200))
    }

    val contentColor = if (isFocused) Color.White else ClaudePillBackInk

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (isFocused) ClaudePillFocusWash else Color.Transparent,
            contentColor = contentColor,
            focusedContainerColor = ClaudePillFocusWash,
            focusedContentColor = Color.White,
            pressedContainerColor = SiloPeach,
            pressedContentColor = ClaudePillActiveInk,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(border = BorderStroke(0.dp, Color.Transparent), shape = shape),
            focusedBorder = Border(border = BorderStroke(2.dp, Color.White), shape = shape),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(ClaudeSlotCapHeight)
            .graphicsLayer {
                alpha = enterProgress.value
                translationX = (1f - enterProgress.value) * -14f
            }
            .focusRequester(focusRequester),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 14.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            Icon(
                imageVector = Icons.Rounded.ChevronLeft,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                style = navRailLabel,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TvRailAvatarBadge(
    accountState: TvAccountState,
    inverted: Boolean,
) {
    val displayName = accountState.shownName()
    val avatarText = remember(accountState.avatar, displayName) {
        profileAvatarDisplayText(accountState.avatar, displayName)
    }
    val avatarImage = rememberProfileAvatarImage(accountState.avatar)

    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(
                if (inverted) ClaudePillActiveInk.copy(alpha = 0.16f)
                else lerp(ClaudePillBg, SiloPeach, 0.36f),
            )
            .border(
                width = 1.dp,
                color = if (inverted) ClaudePillActiveInk.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.22f),
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (avatarImage != null) {
            ThumbhashImage(
                url = avatarImage.url,
                thumbhash = null,
                contentDescription = displayName,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                transparent = true,
                cacheKey = avatarImage.cacheKey,
                onError = avatarImage.onLoadFailed,
            )
        } else {
            Text(
                text = avatarText,
                color = if (inverted) ClaudePillActiveInk else SiloOnSurface,
                fontWeight = FontWeight.Bold,
                style = navRailLabel,
                fontSize = 10.sp,
            )
        }
    }
}
