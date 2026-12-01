package org.siloserver.silo.tv.ui.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.tv.material3.Glow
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
import org.siloserver.silo.tv.ui.theme.FocusedContainer
import org.siloserver.silo.tv.ui.theme.FocusedContent
import org.siloserver.silo.tv.ui.theme.OpsBorderIdle
import org.siloserver.silo.tv.ui.theme.OpsBorderSubtle
import org.siloserver.silo.tv.ui.theme.OpsGreen
import org.siloserver.silo.tv.ui.theme.OpsMuted
import org.siloserver.silo.tv.ui.theme.OpsRed
import org.siloserver.silo.tv.ui.theme.OpsSurface
import org.siloserver.silo.tv.ui.theme.SiloOnPeach
import org.siloserver.silo.tv.ui.theme.SiloOnSurface
import org.siloserver.silo.tv.ui.theme.SiloOpsAlignedPlatformStyle
import org.siloserver.silo.tv.ui.theme.SiloOpsButtonShape
import org.siloserver.silo.tv.ui.theme.SiloOpsCompactButtonShape
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.SiloPeachBright
import org.siloserver.silo.tv.ui.theme.TvSkyline
import org.siloserver.silo.tv.ui.theme.navRailLabel
import org.siloserver.silo.tv.ui.theme.siloOpsCornerNotch

private const val TopMenuSuppressionHandoffGraceMillis = 120L
private const val TopMenuHandoffTimeoutMillis = 500L

/**
 * A sub-page item rendered inside the slide-open sub-tab strip directly under
 * the Flat Top Silo Ops Navigation Bar.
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

private sealed class TvTopSubSection {
    data class Library(val type: TvLibraryTabType) : TvTopSubSection()
    data object ForYou : TvTopSubSection()
    data object Profile : TvTopSubSection()
}

/**
 * Shared top navigation layout geometry for every in-shell root screen.
 */
object TvTopMenuLayout {
    val barTopInset: Dp = TvSkyline.barTopInset
    val barHeight: Dp = TvSkyline.barHeight
    val leadingInset: Dp = TvSkyline.safeAreaX
    val trailingInset: Dp = TvSkyline.safeAreaX
    val profileMenuTopInset: Dp = TvSkyline.dropdownTopInset

    /** Top clearance under the floating Moonfin Pure Glass top pill bar. */
    val contentTopInset: Dp = 76.dp
    /** Legacy rail width retained for TvArcticLeftRail compatibility. */
    val leftRailInset: Dp = 52.dp
}

private sealed class TvTopMenuFocus {
    data object Search : TvTopMenuFocus()
    data object Home : TvTopMenuFocus()
    data class Tab(val type: TvLibraryTabType) : TvTopMenuFocus()
    data object ForYou : TvTopMenuFocus()
    data object Calendar : TvTopMenuFocus()
    data object Extra : TvTopMenuFocus()
    data object Profile : TvTopMenuFocus()
}

/**
 * Flat zero-shadow Silo Ops Portal Top Navigation Bar for Android TV.
 *
 * - Single-quad obsidian header (`#0E141D` @ 95%, 1dp bottom border, zero drop
 *   shadows, zero blur, zero button bounce animations).
 * - Search button on the leading edge, centered destination tabs (`Home`,
 *   `Movies`, `Series`, `For You`, `Calendar`, `Ops Portal •`), and Profile
 *   button on the trailing edge — all using [SiloOpsButtonShape] (single
 *   top-right 45° cut corner) with aligned text (`includeFontPadding = false`).
 * - Pressing `Center`/`Enter` (or `Down` when already on an expandable tab)
 *   slides open the crisp inline sub-tab strip directly underneath (e.g.
 *   Movies → `Recommended` · `Browse A–Z` · `Collections`, Profile →
 *   `History` · `Requests` · `Settings` · `Sign Out`).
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
    showCollapsedMarker: Boolean = true,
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
    var barHasFocus by remember { mutableStateOf(false) }
    var subBarHasFocus by remember { mutableStateOf(false) }
    var dwellSuppressedButton by remember { mutableStateOf<TvTopMenuFocus?>(null) }

    // Explicitly opened sub-bar (e.g. Profile dropdown or hovered/clicked Movies/Series/For You)
    var expandedSubSection by remember { mutableStateOf<TvTopSubSection?>(null) }
    var pendingReturnSection by remember { mutableStateOf<TvTopSubSection?>(null) }
    var suppressSubPreviewUntilBlur by remember { mutableStateOf(false) }
    var lastHandledDrillOutRequest by remember { mutableStateOf(drillOutRequest) }

    // Only show the sub-bar while explicitly expanded inside the top menu;
    // selecting a sub-item or dropping focus into content collapses it immediately.
    val shownSubSection: TvTopSubSection? = expandedSubSection

    LaunchedEffect(expandedSubSection, subBarHasFocus) {
        onDrillStateChanged(expandedSubSection != null && (barHasFocus || subBarHasFocus))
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

    fun requesterForSubSection(section: TvTopSubSection): FocusRequester = when (section) {
        is TvTopSubSection.Library -> tabFocusRequesters[section.type] ?: homeFocusRequester
        TvTopSubSection.ForYou -> forYouFocusRequester
        TvTopSubSection.Profile -> profileFocusRequester
    }

    fun subSectionForFocus(focus: TvTopMenuFocus?): TvTopSubSection? = when (focus) {
        is TvTopMenuFocus.Tab ->
            TvTopSubSection.Library(focus.type).takeIf { librarySubItems(focus.type).isNotEmpty() }
        TvTopMenuFocus.ForYou ->
            TvTopSubSection.ForYou.takeIf { forYouSubItems.isNotEmpty() }
        TvTopMenuFocus.Profile ->
            TvTopSubSection.Profile.takeIf { profileSubItems.isNotEmpty() }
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

    fun closeSubToParent() {
        val current = expandedSubSection ?: return
        pendingReturnSection = current
        expandedSubSection = null
    }

    LaunchedEffect(drillOutRequest) {
        if (drillOutRequest > lastHandledDrillOutRequest) {
            lastHandledDrillOutRequest = drillOutRequest
            closeSubToParent()
        }
    }

    LaunchedEffect(expandedSubSection, pendingReturnSection) {
        val target = pendingReturnSection
        if (expandedSubSection == null && target != null) {
            val requester = requesterForSubSection(target)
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

    // Collapse explicitly-opened sub-bar (e.g. Profile) once focus leaves the entire chrome.
    LaunchedEffect(barHasFocus, subBarHasFocus, expandedSubSection) {
        if (!barHasFocus && !subBarHasFocus && expandedSubSection != null) {
            delay(200)
            if (!barHasFocus && !subBarHasFocus) {
                expandedSubSection = null
            }
        }
    }

    // Automatically preview sub-bar when top-bar focus moves onto Movies / Series / For You.
    LaunchedEffect(focusedButton, barHasFocus) {
        if (!barHasFocus) {
            if (!subBarHasFocus) suppressSubPreviewUntilBlur = false
            return@LaunchedEffect
        }
        if (suppressSubPreviewUntilBlur) return@LaunchedEffect
        val sub = subSectionForFocus(focusedButton)
        if (sub is TvTopSubSection.Library || sub is TvTopSubSection.ForYou) {
            expandedSubSection = sub
        } else if (focusedButton != TvTopMenuFocus.Profile && !subBarHasFocus) {
            expandedSubSection = null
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

    LaunchedEffect(barHasFocus, subBarHasFocus, focusedButton) {
        val activeFocus = barHasFocus || subBarHasFocus || focusedButton != null
        onMenuFocusChange(activeFocus, null)
    }

    LaunchedEffect(profileFocusRequest) {
        if (profileFocusRequest > 0) {
            expandedSubSection = null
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

    val barEntryRequester = selectedEntryRequester()

    SideEffect {
        onInstallAnchorFocus { panel ->
            expandedSubSection = null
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

    val activeSubItems = remember(shownSubSection, librarySubItems, forYouSubItems, profileSubItems) {
        when (val s = shownSubSection) {
            is TvTopSubSection.Library -> librarySubItems(s.type)
            TvTopSubSection.ForYou -> forYouSubItems
            TvTopSubSection.Profile -> profileSubItems
            null -> emptyList()
        }
    }
    val subRequesters = remember(shownSubSection, activeSubItems.size) {
        List(activeSubItems.size) { FocusRequester() }
    }
    var pendingFocusSubBar by remember { mutableStateOf(false) }

    LaunchedEffect(pendingFocusSubBar, shownSubSection, subRequesters.size) {
        if (!pendingFocusSubBar || subRequesters.isEmpty()) return@LaunchedEffect
        val targetIdx = activeSubItems.indexOfFirst { it.isActive }.takeIf { it >= 0 } ?: 0
        val req = subRequesters.getOrNull(targetIdx) ?: subRequesters.first()
        repeat(4) {
            withFrameNanos { }
            if (runCatching { req.requestFocus() }.getOrDefault(false)) {
                pendingFocusSubBar = false
                return@LaunchedEffect
            }
        }
        pendingFocusSubBar = false
    }

    Box(modifier = modifier.fillMaxWidth()) {
        // ---- OBSIDIAN SILK COLLAPSED LIGHT-BAR (shown when top Silk Dock is popped out) ----
        val markerAlpha = (1f - visibility).coerceIn(0f, 1f)
        if (showCollapsedMarker && markerAlpha > 0.01f) {
            val lightBarShape = RoundedCornerShape(999.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
                    .graphicsLayer {
                        alpha = markerAlpha
                        translationY = -12.dp.toPx() * visibility
                    }
                    .width(44.dp)
                    .height(4.dp)
                    .clip(lightBarShape)
                    .background(SiloPeach.copy(alpha = 0.62f))
                    .focusProperties { canFocus = false },
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = visibility
                    translationY = -size.height * (1f - visibility)
                },
        ) {
        // ---- FLOATING OBSIDIAN SILK TOP DOCK ----
        val silkPillShape = RoundedCornerShape(999.dp)
        val silkPillBg = Color(0xFF141210).copy(alpha = 0.92f)
        val silkPillBorder = OpsBorderIdle
        var clockLabel by remember { mutableStateOf("") }
        LaunchedEffect(Unit) {
            val fmt = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
            while (true) {
                clockLabel = fmt.format(java.util.Date())
                kotlinx.coroutines.delay(15_000L)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = TvSkyline.safeAreaX,
                    end = TvSkyline.safeAreaX,
                    top = TvSkyline.barTopInset,
                )
                .height(TvSkyline.barHeight)
                .onFocusChanged { barHasFocus = it.hasFocus }
                .focusGroup()
                .focusProperties {
                    canFocus = !isFocusSuppressed
                    enter = {
                        dwellSuppressedButton?.let(::requesterForFocus) ?: barEntryRequester
                    }
                }
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                        val sub = subSectionForFocus(focusedButton)
                        if (sub != null) {
                            if (shownSubSection != sub) {
                                expandedSubSection = sub
                            }
                            pendingFocusSubBar = true
                            true
                        } else {
                            expandedSubSection = null
                            onMoveDown()
                            true
                        }
                    } else {
                        false
                    }
                },
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Far left: Obsidian Silk Search Orb (matches TV navigation layout + mockup)
                TopOpsIconButton(
                    icon = Icons.Outlined.Search,
                    contentDescription = stringResource(CommonR.string.topBar_search),
                    isActive = isSearchActive,
                    isFocused = focusedButton == TvTopMenuFocus.Search,
                    canFocus = canFocusButton(TvTopMenuFocus.Search),
                    focusRequester = searchFocusRequester,
                    onFocusChanged = { hasFocus ->
                        focusedButton = if (hasFocus) TvTopMenuFocus.Search else focusedButton.takeUnless { it == TvTopMenuFocus.Search }
                    },
                    onClick = {
                        expandedSubSection = null
                        onSearchClick()
                    },
                )

                // Center: Floating Obsidian Silk Dock Pill
                Row(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(silkPillShape)
                        .background(silkPillBg)
                        .border(1.dp, silkPillBorder, silkPillShape)
                        .padding(horizontal = 5.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    destinations.forEach { destination ->
                        when (destination) {
                            TvRootDestination.Home -> TopOpsTabButton(
                                label = stringResource(CommonR.string.topBar_home),
                                isActive = selectedRoot == TvRootDestination.Home,
                                isFocused = focusedButton == TvTopMenuFocus.Home,
                                canFocus = canFocusButton(TvTopMenuFocus.Home),
                                focusRequester = homeFocusRequester,
                                onFocusChanged = { hasFocus ->
                                    focusedButton = if (hasFocus) TvTopMenuFocus.Home else focusedButton.takeUnless { it == TvTopMenuFocus.Home }
                                },
                                onClick = {
                                    expandedSubSection = null
                                    onSelectRoot(TvRootDestination.Home)
                                },
                            )

                            is TvRootDestination.LibraryType -> {
                                val type = destination.type
                                val panel = TvTopMenuPanel.Root(destination)
                                val hasKids = librarySubItems(type).isNotEmpty()
                                TopOpsTabButton(
                                    label = stringResource(type.titleRes),
                                    isActive = selectedRoot == destination,
                                    isFocused = focusedButton == TvTopMenuFocus.Tab(type),
                                    canFocus = canFocusButton(TvTopMenuFocus.Tab(type)),
                                    focusRequester = tabFocusRequesters[type] ?: homeFocusRequester,
                                    onFocusChanged = { hasFocus ->
                                        focusedButton = if (hasFocus) TvTopMenuFocus.Tab(type) else focusedButton.takeUnless { it == TvTopMenuFocus.Tab(type) }
                                    },
                                    onClick = {
                                        if (selectedRoot != destination) {
                                            onSelectTab(type)
                                        }
                                        if (hasKids) {
                                            expandedSubSection = TvTopSubSection.Library(type)
                                            pendingFocusSubBar = true
                                        }
                                    },
                                    modifier = Modifier.onGloballyPositioned { onTabAnchor(panel, it) },
                                )
                            }

                            TvRootDestination.ForYou -> {
                                val hasKids = forYouSubItems.isNotEmpty()
                                TopOpsTabButton(
                                    label = stringResource(CommonR.string.topBar_forYou),
                                    isActive = selectedRoot == TvRootDestination.ForYou,
                                    isFocused = focusedButton == TvTopMenuFocus.ForYou,
                                    canFocus = canFocusButton(TvTopMenuFocus.ForYou),
                                    focusRequester = forYouFocusRequester,
                                    onFocusChanged = { hasFocus ->
                                        focusedButton = if (hasFocus) TvTopMenuFocus.ForYou else focusedButton.takeUnless { it == TvTopMenuFocus.ForYou }
                                    },
                                    onClick = {
                                        if (selectedRoot != TvRootDestination.ForYou) {
                                            onSelectRoot(TvRootDestination.ForYou)
                                        }
                                        if (hasKids) {
                                            expandedSubSection = TvTopSubSection.ForYou
                                            pendingFocusSubBar = true
                                        }
                                    },
                                    modifier = Modifier.onGloballyPositioned {
                                        onTabAnchor(TvTopMenuPanel.Root(TvRootDestination.ForYou), it)
                                    },
                                )
                            }

                            TvRootDestination.Calendar -> TopOpsTabButton(
                                label = stringResource(CommonR.string.topBar_calendar),
                                isActive = selectedRoot == TvRootDestination.Calendar,
                                isFocused = focusedButton == TvTopMenuFocus.Calendar,
                                canFocus = canFocusButton(TvTopMenuFocus.Calendar),
                                focusRequester = calendarFocusRequester,
                                onFocusChanged = { hasFocus ->
                                    focusedButton = if (hasFocus) TvTopMenuFocus.Calendar else focusedButton.takeUnless { it == TvTopMenuFocus.Calendar }
                                },
                                onClick = {
                                    expandedSubSection = null
                                    onSelectRoot(TvRootDestination.Calendar)
                                },
                            )
                        }
                    }

                    if (extraRailItem != null) {
                        TopOpsTabButton(
                            label = extraRailItem.label,
                            isActive = extraRailItem.isActive,
                            isFocused = focusedButton == TvTopMenuFocus.Extra,
                            showLiveDot = true,
                            canFocus = canFocusButton(TvTopMenuFocus.Extra),
                            focusRequester = extraFocusRequester,
                            onFocusChanged = { hasFocus ->
                                focusedButton = if (hasFocus) TvTopMenuFocus.Extra else focusedButton.takeUnless { it == TvTopMenuFocus.Extra }
                            },
                            onClick = {
                                expandedSubSection = null
                                extraRailItem.onClick()
                            },
                        )
                    }

                }

                // Far right: Subtle warm clock + Obsidian Silk Profile Medallion
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (clockLabel.isNotBlank()) {
                        Text(
                            text = clockLabel,
                            style = navRailLabel.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                platformStyle = SiloOpsAlignedPlatformStyle,
                            ),
                            color = SiloOnSurface.copy(alpha = 0.70f),
                            maxLines = 1,
                        )
                    }
                    val profileHasKids = profileSubItems.isNotEmpty()
                    TopOpsProfileButton(
                        accountState = accountState,
                        isActive = isProfileSectionActive,
                        isFocused = focusedButton == TvTopMenuFocus.Profile,
                        canFocus = canFocusButton(TvTopMenuFocus.Profile),
                        focusRequester = profileFocusRequester,
                        onFocusChanged = { hasFocus ->
                            focusedButton = if (hasFocus) TvTopMenuFocus.Profile else focusedButton.takeUnless { it == TvTopMenuFocus.Profile }
                            if (!hasFocus) onProfileBlur()
                        },
                        onClick = {
                            if (profileHasKids) {
                                expandedSubSection = TvTopSubSection.Profile
                                pendingFocusSubBar = true
                            } else {
                                onProfileClick()
                            }
                        },
                        modifier = Modifier.onGloballyPositioned { onTabAnchor(TvTopMenuPanel.Profile, it) },
                    )
                }
            }
        }

        // ---- FLOATING OBSIDIAN SILK SUB-MENU PILL STRIP ----
        AnimatedVisibility(
            visible = shownSubSection != null && activeSubItems.isNotEmpty() && (barHasFocus || subBarHasFocus),
            enter = expandVertically(animationSpec = tween(140)),
            exit = shrinkVertically(animationSpec = tween(110)),
        ) {
            val isProfileSub = shownSubSection == TvTopSubSection.Profile
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TvSkyline.safeAreaX, vertical = 6.dp)
                    .onFocusChanged { subBarHasFocus = it.hasFocus }
                    .focusGroup()
                    .onPreviewKeyEvent { ev ->
                        when {
                            ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp -> {
                                val parent = shownSubSection
                                expandedSubSection = null
                                if (parent != null) {
                                    runCatching { requesterForSubSection(parent).requestFocus() }
                                }
                                true
                            }
                            ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionDown -> {
                                expandedSubSection = null
                                onMoveDown()
                                true
                            }
                            ev.type == KeyEventType.KeyUp && (ev.key == Key.Back || ev.key == Key.Escape) -> {
                                closeSubToParent()
                                true
                            }
                            else -> false
                        }
                    },
            ) {
                Row(
                    modifier = Modifier
                        .align(if (isProfileSub) Alignment.CenterEnd else Alignment.Center)
                        .clip(silkPillShape)
                        .background(Color(0xFF141210).copy(alpha = 0.94f))
                        .border(1.dp, silkPillBorder, silkPillShape)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    activeSubItems.forEachIndexed { idx, sub ->
                        key("${shownSubSection}_${sub.id}") {
                            if (sub.showDividerAbove) {
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(16.dp)
                                        .background(Color.White.copy(alpha = 0.16f)),
                                )
                            }
                            TopOpsSubTabButton(
                                item = sub,
                                focusRequester = subRequesters[idx],
                                onClick = {
                                    suppressSubPreviewUntilBlur = true
                                    expandedSubSection = null
                                    pendingReturnSection = null
                                    sub.onClick()
                                },
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

/** Minimal account view-data the bar + profile menu render. */
data class TvAccountState(
    val displayName: String? = null,
    val avatar: ProfileAvatarRef = ProfileAvatarRef.None,
    val subtitle: UiText? = null,
    val serverName: String = "",
    val isAdmin: Boolean = false,
)

@Composable
internal fun TvAccountState.shownName(): String =
    displayName ?: stringResource(CommonR.string.topBar_profileFallback)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TopOpsTabButton(
    label: String,
    isActive: Boolean,
    isFocused: Boolean,
    canFocus: Boolean,
    focusRequester: FocusRequester,
    onFocusChanged: (Boolean) -> Unit,
    onClick: () -> Unit,
    showLiveDot: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(999.dp)
    val container = when {
        isFocused -> FocusedContainer
        isActive -> SiloPeach.copy(alpha = 0.14f)
        else -> Color.Transparent
    }
    val ink = when {
        isFocused -> FocusedContent
        isActive -> SiloOnSurface
        else -> SiloOnSurface.copy(alpha = 0.72f)
    }
    val border = when {
        isFocused -> BorderStroke(1.dp, SiloPeachBright)
        isActive -> BorderStroke(1.dp, SiloPeach.copy(alpha = 0.28f))
        else -> BorderStroke(0.dp, Color.Transparent)
    }

    Box(modifier = modifier, contentAlignment = Alignment.BottomCenter) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = ClickableSurfaceDefaults.shape(shape = shape),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = container,
                contentColor = ink,
                focusedContainerColor = FocusedContainer,
                focusedContentColor = FocusedContent,
                pressedContainerColor = FocusedContainer,
                pressedContentColor = FocusedContent,
            ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
            border = ClickableSurfaceDefaults.border(
                border = Border(border = border, shape = shape),
                focusedBorder = Border(border = BorderStroke(1.dp, SiloPeachBright), shape = shape),
            ),
            glow = ClickableSurfaceDefaults.glow(focusedGlow = Glow.None),
            modifier = Modifier
                .height(31.dp)
                .focusRequester(focusRequester)
                .focusProperties { this.canFocus = canFocus }
                .onFocusChanged { onFocusChanged(it.isFocused) },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(horizontal = 14.dp, vertical = 0.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            ) {
                Text(
                    text = label,
                    style = navRailLabel.copy(
                        fontSize = 13.sp,
                        fontWeight = if (isFocused || isActive) FontWeight.SemiBold else FontWeight.Medium,
                        platformStyle = SiloOpsAlignedPlatformStyle,
                    ),
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (showLiveDot) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (isFocused) FocusedContent else OpsGreen),
                    )
                }
            }
        }
        if (isActive && !isFocused) {
            Box(
                modifier = Modifier
                    .padding(bottom = 2.dp)
                    .width(14.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(SiloPeach),
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TopOpsIconButton(
    icon: ImageVector,
    contentDescription: String,
    isActive: Boolean,
    isFocused: Boolean,
    canFocus: Boolean,
    focusRequester: FocusRequester,
    onFocusChanged: (Boolean) -> Unit,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = CircleShape
    val container = when {
        isFocused -> FocusedContainer
        isActive -> SiloPeach.copy(alpha = 0.18f)
        else -> Color(0xFF141210).copy(alpha = 0.90f)
    }
    val ink = when {
        isFocused -> FocusedContent
        isActive -> SiloPeachBright
        else -> SiloOnSurface.copy(alpha = 0.86f)
    }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = container,
            contentColor = ink,
            focusedContainerColor = FocusedContainer,
            focusedContentColor = FocusedContent,
            pressedContainerColor = FocusedContainer,
            pressedContentColor = FocusedContent,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(1.dp, if (isActive) SiloPeach.copy(alpha = 0.55f) else OpsBorderIdle),
                shape = shape,
            ),
            focusedBorder = Border(border = BorderStroke(1.25.dp, SiloPeachBright), shape = shape),
        ),
        glow = ClickableSurfaceDefaults.glow(focusedGlow = Glow.None),
        modifier = Modifier
            .size(36.dp)
            .focusRequester(focusRequester)
            .focusProperties { this.canFocus = canFocus }
            .onFocusChanged { onFocusChanged(it.isFocused) },
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = ink,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TopOpsProfileButton(
    accountState: TvAccountState,
    isActive: Boolean,
    isFocused: Boolean,
    canFocus: Boolean,
    focusRequester: FocusRequester,
    onFocusChanged: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = CircleShape
    val displayName = accountState.shownName()
    val avatarText = remember(accountState.avatar, displayName) {
        profileAvatarDisplayText(accountState.avatar, displayName)
    }
    val avatarImage = rememberProfileAvatarImage(accountState.avatar)
    val container = when {
        isFocused -> FocusedContainer
        isActive -> SiloPeach.copy(alpha = 0.18f)
        else -> Color(0xFF141210).copy(alpha = 0.90f)
    }
    val ink = when {
        isFocused -> FocusedContent
        else -> SiloOnSurface
    }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = container,
            contentColor = ink,
            focusedContainerColor = FocusedContainer,
            focusedContentColor = FocusedContent,
            pressedContainerColor = FocusedContainer,
            pressedContentColor = FocusedContent,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f),
        border = ClickableSurfaceDefaults.border(
            border = Border(border = BorderStroke(1.dp, if (isActive) SiloPeach.copy(alpha = 0.55f) else OpsBorderIdle), shape = shape),
            focusedBorder = Border(border = BorderStroke(1.5.dp, SiloPeachBright), shape = shape),
        ),
        glow = ClickableSurfaceDefaults.glow(focusedGlow = Glow.None),
        modifier = modifier
            .size(36.dp)
            .focusRequester(focusRequester)
            .focusProperties { this.canFocus = canFocus }
            .onFocusChanged { onFocusChanged(it.isFocused) },
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            if (avatarImage != null) {
                ThumbhashImage(
                    url = avatarImage.url,
                    thumbhash = null,
                    contentDescription = displayName,
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                    contentScale = ContentScale.Crop,
                    transparent = true,
                    decodeSizePx = 72,
                    cacheKey = avatarImage.cacheKey,
                    onError = avatarImage.onLoadFailed,
                )
            } else {
                Text(
                    text = avatarText,
                    color = ink,
                    fontWeight = FontWeight.Bold,
                    style = navRailLabel.copy(fontSize = 13.sp, platformStyle = SiloOpsAlignedPlatformStyle),
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TopOpsSubTabButton(
    item: TvRailSubItem,
    focusRequester: FocusRequester,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = SiloOpsCompactButtonShape
    val container = when {
        isFocused -> if (item.isDestructive) OpsRed else FocusedContainer
        item.isActive -> SiloPeach.copy(alpha = 0.14f)
        else -> Color.Transparent
    }
    val ink = when {
        isFocused -> if (item.isDestructive) Color.White else FocusedContent
        item.isDestructive -> OpsRed
        item.isActive -> SiloPeachBright
        else -> SiloOnSurface.copy(alpha = 0.78f)
    }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = container,
            contentColor = ink,
            focusedContainerColor = if (item.isDestructive) OpsRed else FocusedContainer,
            focusedContentColor = if (item.isDestructive) Color.White else FocusedContent,
            pressedContainerColor = FocusedContainer,
            pressedContentColor = FocusedContent,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border.None,
            focusedBorder = Border(border = BorderStroke(1.dp, SiloPeachBright), shape = shape),
        ),
        glow = ClickableSurfaceDefaults.glow(focusedGlow = Glow.None),
        modifier = Modifier
            .height(28.dp)
            .focusRequester(focusRequester),
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = ink,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = item.label,
                style = navRailLabel.copy(
                    fontSize = 12.5.sp,
                    fontWeight = if (isFocused || item.isActive) FontWeight.Bold else FontWeight.Medium,
                    platformStyle = SiloOpsAlignedPlatformStyle,
                ),
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
