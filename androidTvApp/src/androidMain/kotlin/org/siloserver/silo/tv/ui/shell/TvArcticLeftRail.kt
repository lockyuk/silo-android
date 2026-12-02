package org.siloserver.silo.tv.ui.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import org.siloserver.silo.common.ui.components.ThumbhashImage
import org.siloserver.silo.common.ui.components.profileAvatarDisplayText
import org.siloserver.silo.common.ui.components.rememberProfileAvatarImage
import org.siloserver.silo.tv.ui.focus.claimFocusOrReport
import org.siloserver.silo.tv.ui.theme.OpsBorderSubtle
import org.siloserver.silo.tv.ui.theme.OpsGreen
import org.siloserver.silo.tv.ui.theme.OpsMuted
import org.siloserver.silo.tv.ui.theme.OpsRed
import org.siloserver.silo.tv.ui.theme.SiloOnSurface
import org.siloserver.silo.tv.ui.theme.SiloOpsAlignedPlatformStyle
import org.siloserver.silo.tv.ui.theme.SiloOpsButtonShape
import org.siloserver.silo.tv.ui.theme.SiloOpsCompactButtonShape
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.SiloPeachBright
import org.siloserver.silo.tv.ui.theme.TvPerformanceProfile
import org.siloserver.silo.tv.ui.theme.navRailLabel
import org.siloserver.silo.tv.ui.theme.siloOpsCornerNotch

private val RailCollapsedBg = org.siloserver.silo.tv.ui.theme.DarkBackground.copy(alpha = 0.96f)
private val RailExpandedBg = org.siloserver.silo.tv.ui.theme.DarkBackground.copy(alpha = 0.98f)
private val RailItemFocusedBg = org.siloserver.silo.tv.ui.theme.DarkSurfaceElevated
private val RailItemActiveBg = org.siloserver.silo.tv.ui.theme.DarkSurfaceVariant

private sealed class ArcticRailFocus {
    data object Search : ArcticRailFocus()
    data object Home : ArcticRailFocus()
    data class Tab(val type: TvLibraryTabType) : ArcticRailFocus()
    data object ForYou : ArcticRailFocus()
    data object Calendar : ArcticRailFocus()
    data object Extra : ArcticRailFocus()
    data object Profile : ArcticRailFocus()
}

private sealed class ArcticSubGroup {
    data class Library(val type: TvLibraryTabType) : ArcticSubGroup()
    data object ForYou : ArcticSubGroup()
    data object Profile : ArcticSubGroup()
}

private fun TvLibraryTabType.arcticIcon(): ImageVector = when (this) {
    TvLibraryTabType.Movies -> Icons.Outlined.Movie
    TvLibraryTabType.Series -> Icons.Outlined.Tv
    TvLibraryTabType.Music -> Icons.Outlined.MusicNote
    TvLibraryTabType.Audiobooks -> Icons.Outlined.Headphones
}

/**
 * Arctic Cinema collapsible left navigation rail + drawer for Android TV.
 *
 * - Collapsed (52.dp): matte charcoal strip pinned cleanly on the left edge
 *   showing monochrome icons + glowing `#F5A642` vertical left indicator on the
 *   active destination.
 * - Expanded (228.dp): slides out smoothly over the left margin with full
 *   destination labels and indented sub-items (`Recommended`, `Browse A–Z`,
 *   `Collections`, `Premieres`, `Top Rated`, or `Profile` actions) directly
 *   beneath the active/focused section. Pressing Right or selecting any entry
 *   hands focus directly back into page content and collapses the drawer.
 */
@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun TvArcticLeftRail(
    selectedRoot: TvRootDestination?,
    destinations: List<TvRootDestination>,
    accountState: TvAccountState,
    onSelectRoot: (TvRootDestination) -> Unit,
    onSelectTab: (TvLibraryTabType) -> Unit = {},
    onSearchClick: () -> Unit,
    onProfileClick: () -> Unit,
    onMoveToContent: () -> Unit,
    isMenuFocused: Boolean,
    onMenuFocusChange: (focused: Boolean, focusedPanel: TvTopMenuPanel?) -> Unit,
    isFocusSuppressed: Boolean,
    focusRequest: Int,
    focusRequestTarget: TvTopMenuPanel? = null,
    onInstallAnchorFocus: ((TvTopMenuPanel?) -> Boolean) -> Unit = {},
    profileFocusRequest: Int = 0,
    isSearchActive: Boolean = false,
    visible: Boolean = true,
    librarySubItems: (TvLibraryTabType) -> List<TvRailSubItem> = { emptyList() },
    forYouSubItems: List<TvRailSubItem> = emptyList(),
    profileSubItems: List<TvRailSubItem> = emptyList(),
    extraRailItem: TvRailSubItem? = null,
    isProfileSectionActive: Boolean = false,
    onDrillStateChanged: (Boolean) -> Unit = {},
    drillOutRequest: Int = 0,
    modifier: Modifier = Modifier,
) {
    val searchFocusRequester = remember { FocusRequester() }
    val homeFocusRequester = remember { FocusRequester() }
    val forYouFocusRequester = remember { FocusRequester() }
    val calendarFocusRequester = remember { FocusRequester() }
    val extraFocusRequester = remember { FocusRequester() }
    val profileFocusRequester = remember { FocusRequester() }
    val tabFocusRequesters = remember {
        TvLibraryTabType.entries.associateWith { FocusRequester() }
    }

    var focusedButton by remember { mutableStateOf<ArcticRailFocus?>(null) }
    var railHasFocus by remember { mutableStateOf(false) }
    var expandedSubGroup by remember { mutableStateOf<ArcticSubGroup?>(null) }
    var lastHandledDrillOutRequest by remember { mutableStateOf(drillOutRequest) }
    var dwellSuppressedButton by remember { mutableStateOf<ArcticRailFocus?>(null) }

    val libraryTabs = remember(destinations) {
        destinations.filterIsInstance<TvRootDestination.LibraryType>().map { it.type }
    }
    val hasForYou = TvRootDestination.ForYou in destinations
    val hasCalendar = TvRootDestination.Calendar in destinations

    fun focusForRoot(root: TvRootDestination): ArcticRailFocus = when (root) {
        TvRootDestination.Home -> ArcticRailFocus.Home
        TvRootDestination.ForYou -> ArcticRailFocus.ForYou
        TvRootDestination.Calendar -> ArcticRailFocus.Calendar
        is TvRootDestination.LibraryType -> ArcticRailFocus.Tab(root.type)
    }

    fun focusForPanel(panel: TvTopMenuPanel): ArcticRailFocus = when (panel) {
        is TvTopMenuPanel.Root -> focusForRoot(panel.dest)
        TvTopMenuPanel.Profile -> ArcticRailFocus.Profile
    }

    fun requesterFor(focus: ArcticRailFocus): FocusRequester = when (focus) {
        ArcticRailFocus.Search -> searchFocusRequester
        ArcticRailFocus.Home -> homeFocusRequester
        is ArcticRailFocus.Tab -> tabFocusRequesters.getValue(focus.type)
        ArcticRailFocus.ForYou -> forYouFocusRequester
        ArcticRailFocus.Calendar -> calendarFocusRequester
        ArcticRailFocus.Extra -> extraFocusRequester
        ArcticRailFocus.Profile -> profileFocusRequester
    }

    fun isFocusEnabled(focus: ArcticRailFocus): Boolean = when (focus) {
        ArcticRailFocus.Search -> true
        ArcticRailFocus.Home -> TvRootDestination.Home in destinations
        is ArcticRailFocus.Tab -> focus.type in libraryTabs
        ArcticRailFocus.ForYou -> hasForYou
        ArcticRailFocus.Calendar -> hasCalendar
        ArcticRailFocus.Extra -> extraRailItem != null
        ArcticRailFocus.Profile -> true
    }

    fun currentPanel(): TvTopMenuPanel? = when (val f = focusedButton) {
        ArcticRailFocus.Home -> TvTopMenuPanel.Root(TvRootDestination.Home)
        ArcticRailFocus.ForYou -> TvTopMenuPanel.Root(TvRootDestination.ForYou)
        ArcticRailFocus.Calendar -> TvTopMenuPanel.Root(TvRootDestination.Calendar)
        is ArcticRailFocus.Tab -> TvTopMenuPanel.Root(TvRootDestination.LibraryType(f.type))
        ArcticRailFocus.Profile -> TvTopMenuPanel.Profile
        ArcticRailFocus.Search, ArcticRailFocus.Extra, null -> null
    }

    val isExpanded = railHasFocus || isMenuFocused || expandedSubGroup != null
    LaunchedEffect(isExpanded) {
        onDrillStateChanged(expandedSubGroup != null)
    }

    LaunchedEffect(railHasFocus) {
        if (!railHasFocus) {
            expandedSubGroup = null
            onMenuFocusChange(false, null)
        } else {
            onMenuFocusChange(true, currentPanel())
        }
    }

    LaunchedEffect(drillOutRequest) {
        if (drillOutRequest != lastHandledDrillOutRequest) {
            lastHandledDrillOutRequest = drillOutRequest
            expandedSubGroup = null
        }
    }

    val handoffAnchor = dwellSuppressedButton?.takeIf { it != focusedButton }
    fun canFocusButton(focus: ArcticRailFocus): Boolean =
        !isFocusSuppressed && visible && (handoffAnchor == null || handoffAnchor == focus)

    LaunchedEffect(handoffAnchor) {
        if (handoffAnchor != null) {
            delay(450L)
            if (dwellSuppressedButton == handoffAnchor) dwellSuppressedButton = null
        }
    }

    fun resolveEntryFocus(target: TvTopMenuPanel?): ArcticRailFocus {
        val preferred = target?.let(::focusForPanel)
            ?: selectedRoot?.let(::focusForRoot)
            ?: ArcticRailFocus.Home
        return if (isFocusEnabled(preferred)) preferred else ArcticRailFocus.Home
    }

    LaunchedEffect(onInstallAnchorFocus, destinations, selectedRoot, extraRailItem) {
        onInstallAnchorFocus { target ->
            val resolved = resolveEntryFocus(target)
            requesterFor(resolved).claimFocusOrReport(target = "arctic_rail", action = "anchor_focus")
        }
    }

    LaunchedEffect(focusRequest) {
        if (focusRequest == 0 || !visible) return@LaunchedEffect
        dwellSuppressedButton = null
        val target = resolveEntryFocus(focusRequestTarget)
        withFrameNanos { }
        requesterFor(target).claimFocusOrReport(target = "arctic_rail", action = "menu_focus_request")
        // Automatically open the active library's sub-items if we entered on a library tab or profile
        expandedSubGroup = when (target) {
            is ArcticRailFocus.Tab -> ArcticSubGroup.Library(target.type)
            ArcticRailFocus.Profile -> ArcticSubGroup.Profile
            else -> null
        }
    }

    LaunchedEffect(profileFocusRequest) {
        if (profileFocusRequest == 0 || !visible) return@LaunchedEffect
        expandedSubGroup = ArcticSubGroup.Profile
        withFrameNanos { }
        profileFocusRequester.claimFocusOrReport(target = "arctic_rail", action = "profile_focus")
    }

    if (!visible) return

    val railWidth by animateDpAsState(
        targetValue = if (isExpanded) 232.dp else TvTopMenuLayout.leftRailInset,
        animationSpec = tween(durationMillis = if (TvPerformanceProfile.lowPowerMode) 0 else 150),
        label = "arctic-rail-width",
    )

    Box(
        modifier = modifier
            .width(railWidth)
            .fillMaxHeight()
            .background(if (isExpanded) RailExpandedBg else RailCollapsedBg)
            .onFocusChanged { railHasFocus = it.hasFocus }
            .focusProperties {
                enter = {
                    val target = resolveEntryFocus(focusRequestTarget)
                    requesterFor(target)
                }
            }
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown && (ev.key == Key.DirectionRight || ev.key == Key.Back)) {
                    expandedSubGroup = null
                    onMoveToContent()
                    true
                } else {
                    false
                }
            }
            .focusGroup(),
    ) {
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(top = 20.dp, bottom = 18.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // 1. Search
            ArcticRailNavRow(
                label = stringResource(CommonR.string.topBar_search),
                icon = Icons.Outlined.Search,
                expanded = isExpanded,
                isActive = isSearchActive,
                canFocus = canFocusButton(ArcticRailFocus.Search),
                focusRequester = searchFocusRequester,
                onFocused = {
                    focusedButton = ArcticRailFocus.Search
                    expandedSubGroup = null
                    onMenuFocusChange(true, null)
                },
                onClick = {
                    expandedSubGroup = null
                    onSearchClick()
                },
            )

            // 2. Home
            if (TvRootDestination.Home in destinations) {
                ArcticRailNavRow(
                    label = stringResource(CommonR.string.topBar_home),
                    icon = Icons.Outlined.Home,
                    expanded = isExpanded,
                    isActive = selectedRoot == TvRootDestination.Home,
                    canFocus = canFocusButton(ArcticRailFocus.Home),
                    focusRequester = homeFocusRequester,
                    onFocused = {
                        focusedButton = ArcticRailFocus.Home
                        expandedSubGroup = null
                        onMenuFocusChange(true, TvTopMenuPanel.Root(TvRootDestination.Home))
                    },
                    onClick = {
                        expandedSubGroup = null
                        onSelectRoot(TvRootDestination.Home)
                    },
                )
            }

            // 3. Dynamic library tabs (Movies, Series, Music, Audiobooks) with inline sub-items
            libraryTabs.forEach { tab ->
                val active = selectedRoot == TvRootDestination.LibraryType(tab)
                val subItems = librarySubItems(tab)
                val subExpanded = isExpanded && expandedSubGroup == ArcticSubGroup.Library(tab) && subItems.isNotEmpty()
                ArcticRailNavRow(
                    label = stringResource(tab.titleRes),
                    icon = tab.arcticIcon(),
                    expanded = isExpanded,
                    isActive = active,
                    canFocus = canFocusButton(ArcticRailFocus.Tab(tab)),
                    focusRequester = tabFocusRequesters.getValue(tab),
                    onFocused = {
                        focusedButton = ArcticRailFocus.Tab(tab)
                        if (subItems.isNotEmpty()) {
                            expandedSubGroup = ArcticSubGroup.Library(tab)
                        } else {
                            expandedSubGroup = null
                        }
                        onMenuFocusChange(true, TvTopMenuPanel.Root(TvRootDestination.LibraryType(tab)))
                    },
                    onClick = {
                        if (active && subItems.isNotEmpty()) {
                            expandedSubGroup = if (subExpanded) null else ArcticSubGroup.Library(tab)
                        } else {
                            expandedSubGroup = null
                            onSelectTab(tab)
                        }
                    },
                )
                AnimatedVisibility(
                    visible = subExpanded,
                    enter = expandVertically(tween(if (TvPerformanceProfile.lowPowerMode) 0 else 130)),
                    exit = shrinkVertically(tween(if (TvPerformanceProfile.lowPowerMode) 0 else 100)),
                ) {
                    ArcticRailSubItemColumn(
                        items = subItems,
                        onSelectSubItem = { sub ->
                            expandedSubGroup = null
                            sub.onClick()
                        },
                    )
                }
            }

            // 4. For You
            if (hasForYou) {
                val active = selectedRoot == TvRootDestination.ForYou
                val subExpanded = isExpanded && expandedSubGroup == ArcticSubGroup.ForYou && forYouSubItems.isNotEmpty()
                ArcticRailNavRow(
                    label = stringResource(CommonR.string.topBar_forYou),
                    icon = Icons.Outlined.FavoriteBorder,
                    expanded = isExpanded,
                    isActive = active,
                    canFocus = canFocusButton(ArcticRailFocus.ForYou),
                    focusRequester = forYouFocusRequester,
                    onFocused = {
                        focusedButton = ArcticRailFocus.ForYou
                        expandedSubGroup = if (forYouSubItems.isNotEmpty()) ArcticSubGroup.ForYou else null
                        onMenuFocusChange(true, TvTopMenuPanel.Root(TvRootDestination.ForYou))
                    },
                    onClick = {
                        expandedSubGroup = null
                        onSelectRoot(TvRootDestination.ForYou)
                    },
                )
                AnimatedVisibility(
                    visible = subExpanded,
                    enter = expandVertically(tween(if (TvPerformanceProfile.lowPowerMode) 0 else 130)),
                    exit = shrinkVertically(tween(if (TvPerformanceProfile.lowPowerMode) 0 else 100)),
                ) {
                    ArcticRailSubItemColumn(
                        items = forYouSubItems,
                        onSelectSubItem = { sub ->
                            expandedSubGroup = null
                            sub.onClick()
                        },
                    )
                }
            }

            // 5. Calendar
            if (hasCalendar) {
                ArcticRailNavRow(
                    label = stringResource(CommonR.string.topBar_calendar),
                    icon = Icons.Outlined.CalendarToday,
                    expanded = isExpanded,
                    isActive = selectedRoot == TvRootDestination.Calendar,
                    canFocus = canFocusButton(ArcticRailFocus.Calendar),
                    focusRequester = calendarFocusRequester,
                    onFocused = {
                        focusedButton = ArcticRailFocus.Calendar
                        expandedSubGroup = null
                        onMenuFocusChange(true, TvTopMenuPanel.Root(TvRootDestination.Calendar))
                    },
                    onClick = {
                        expandedSubGroup = null
                        onSelectRoot(TvRootDestination.Calendar)
                    },
                )
            }

            // 6. Ops Portal (Admin quick monitor)
            if (extraRailItem != null) {
                ArcticRailNavRow(
                    label = extraRailItem.label,
                    icon = extraRailItem.icon,
                    expanded = isExpanded,
                    isActive = extraRailItem.isActive,
                    showLiveDot = true,
                    canFocus = canFocusButton(ArcticRailFocus.Extra),
                    focusRequester = extraFocusRequester,
                    onFocused = {
                        focusedButton = ArcticRailFocus.Extra
                        expandedSubGroup = null
                        onMenuFocusChange(true, null)
                    },
                    onClick = {
                        expandedSubGroup = null
                        extraRailItem.onClick()
                    },
                )
            }

            Spacer(modifier = Modifier.weight(1f, fill = true))

            // 7. Bottom-anchored Profile / Settings menu
            val profileSubExpanded = isExpanded && expandedSubGroup == ArcticSubGroup.Profile && profileSubItems.isNotEmpty()
            AnimatedVisibility(
                visible = profileSubExpanded,
                enter = expandVertically(tween(if (TvPerformanceProfile.lowPowerMode) 0 else 130)),
                exit = shrinkVertically(tween(if (TvPerformanceProfile.lowPowerMode) 0 else 100)),
            ) {
                ArcticRailSubItemColumn(
                    items = profileSubItems,
                    onSelectSubItem = { sub ->
                        expandedSubGroup = null
                        sub.onClick()
                    },
                )
            }

            ArcticProfileRailRow(
                accountState = accountState,
                expanded = isExpanded,
                isActive = isProfileSectionActive,
                canFocus = canFocusButton(ArcticRailFocus.Profile),
                focusRequester = profileFocusRequester,
                onFocused = {
                    focusedButton = ArcticRailFocus.Profile
                    expandedSubGroup = ArcticSubGroup.Profile
                    onMenuFocusChange(true, TvTopMenuPanel.Profile)
                },
                onClick = {
                    expandedSubGroup = if (profileSubExpanded) null else ArcticSubGroup.Profile
                    onProfileClick()
                },
            )
        }

        // Right 1dp hairline edge separating rail/drawer from screen canvas
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(1.dp)
                .background(OpsBorderSubtle),
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ArcticRailNavRow(
    label: String,
    icon: ImageVector,
    expanded: Boolean,
    isActive: Boolean,
    canFocus: Boolean,
    focusRequester: FocusRequester,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    showLiveDot: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val container = when {
        isFocused -> RailItemFocusedBg
        isActive -> RailItemActiveBg
        else -> Color.Transparent
    }
    val fg = when {
        isFocused -> Color.White
        isActive -> SiloPeach
        else -> OpsMuted
    }
    val shape = SiloOpsButtonShape

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = container,
            contentColor = fg,
            focusedContainerColor = RailItemFocusedBg,
            focusedContentColor = Color.White,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(0.dp, Color.Transparent), shape = shape),
            focusedBorder = Border(BorderStroke(1.dp, SiloPeach.copy(alpha = 0.45f)), shape = shape),
        ),
        glow = ClickableSurfaceDefaults.glow(focusedGlow = Glow.None),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp)
            .height(40.dp)
            .siloOpsCornerNotch(visible = isActive || isFocused, color = SiloPeach)
            .focusRequester(focusRequester)
            .focusProperties { this.canFocus = canFocus }
            .onFocusChanged { if (it.isFocused) onFocused() },
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (expanded) Arrangement.spacedBy(12.dp) else Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(20.dp),
            )
            if (expanded) {
                Text(
                    text = label,
                    style = navRailLabel.copy(
                        fontSize = 14.sp,
                        fontWeight = if (isFocused || isActive) FontWeight.SemiBold else FontWeight.Medium,
                        platformStyle = SiloOpsAlignedPlatformStyle,
                    ),
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (showLiveDot) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(OpsGreen),
                    )
                }
            }
        }
    }
}

@Composable
private fun ArcticRailSubItemColumn(
    items: List<TvRailSubItem>,
    onSelectSubItem: (TvRailSubItem) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 10.dp, top = 2.dp, bottom = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .width(1.dp)
                .height((items.size * 34).dp)
                .background(Color.White.copy(alpha = 0.14f)),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items.forEach { item ->
                key(item.id) {
                    ArcticRailSubItemRow(item = item, onClick = { onSelectSubItem(item) })
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ArcticRailSubItemRow(
    item: TvRailSubItem,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val tint = when {
        item.isDestructive -> OpsRed
        isFocused || item.isActive -> SiloPeach
        else -> SiloOnSurface.copy(alpha = 0.72f)
    }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(shape = SiloOpsCompactButtonShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (isFocused) RailItemFocusedBg else Color.Transparent,
            contentColor = tint,
            focusedContainerColor = RailItemFocusedBg,
            focusedContentColor = if (item.isDestructive) OpsRed else SiloPeachBright,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(0.dp, Color.Transparent), shape = SiloOpsCompactButtonShape),
            focusedBorder = Border(BorderStroke(1.dp, SiloPeach.copy(alpha = 0.40f)), shape = SiloOpsCompactButtonShape),
        ),
        glow = ClickableSurfaceDefaults.glow(focusedGlow = Glow.None),
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .siloOpsCornerNotch(visible = isFocused, color = if (item.isDestructive) OpsRed else SiloPeach),
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = item.label,
                style = navRailLabel.copy(
                    fontSize = 13.sp,
                    fontWeight = if (item.isActive || isFocused) FontWeight.SemiBold else FontWeight.Normal,
                    platformStyle = SiloOpsAlignedPlatformStyle,
                ),
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ArcticProfileRailRow(
    accountState: TvAccountState,
    expanded: Boolean,
    isActive: Boolean,
    canFocus: Boolean,
    focusRequester: FocusRequester,
    onFocused: () -> Unit,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val label = accountState.shownName()
    val container = when {
        isFocused -> RailItemFocusedBg
        isActive -> RailItemActiveBg
        else -> Color.Transparent
    }
    val shape = SiloOpsButtonShape
    val avatarImage = rememberProfileAvatarImage(accountState.avatar)

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = container,
            contentColor = Color.White,
            focusedContainerColor = RailItemFocusedBg,
            focusedContentColor = Color.White,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(0.dp, Color.Transparent), shape = shape),
            focusedBorder = Border(BorderStroke(1.dp, SiloPeach.copy(alpha = 0.45f)), shape = shape),
        ),
        glow = ClickableSurfaceDefaults.glow(focusedGlow = Glow.None),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp)
            .height(42.dp)
            .siloOpsCornerNotch(visible = isActive || isFocused, color = SiloPeach)
            .focusRequester(focusRequester)
            .focusProperties { this.canFocus = canFocus }
            .onFocusChanged { if (it.isFocused) onFocused() },
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (expanded) Arrangement.spacedBy(10.dp) else Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(org.siloserver.silo.tv.ui.theme.DarkSurfaceElevated)
                    .border(
                        1.dp,
                        if (isFocused || isActive) SiloPeach else Color.White.copy(alpha = 0.25f),
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (avatarImage != null) {
                    ThumbhashImage(
                        url = avatarImage.url,
                        thumbhash = null,
                        contentDescription = label,
                        contentScale = ContentScale.Crop,
                        transparent = true,
                        decodeSizePx = 64,
                        cacheKey = avatarImage.cacheKey,
                        onError = avatarImage.onLoadFailed,
                        modifier = Modifier.size(24.dp).clip(CircleShape),
                    )
                } else {
                    Text(
                        text = profileAvatarDisplayText(accountState.avatar, label),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
            if (expanded) {
                Text(
                    text = label,
                    style = navRailLabel.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        platformStyle = SiloOpsAlignedPlatformStyle,
                    ),
                    color = if (isFocused || isActive) SiloPeachBright else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
