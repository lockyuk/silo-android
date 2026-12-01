package org.siloserver.silo.tv.ui.screens.calendar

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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import java.time.LocalDate
import org.koin.compose.viewmodel.koinViewModel
import org.siloserver.silo.common.R as CommonR
import org.siloserver.silo.common.calendar.localDisplayAirTime
import org.siloserver.silo.common.i18n.LocaleFormat
import org.siloserver.silo.common.i18n.currentFormatLocale
import org.siloserver.silo.common.i18n.isRightToLeftText
import org.siloserver.silo.common.i18n.text
import org.siloserver.silo.common.ui.components.DefaultArtworkKind
import org.siloserver.silo.common.ui.components.ThumbhashImage
import org.siloserver.silo.model.calendar.CalendarFilter
import org.siloserver.silo.model.calendar.CalendarItem
import org.siloserver.silo.model.calendar.CalendarItemType
import org.siloserver.silo.model.calendar.calendarBadgeLabel
import org.siloserver.silo.tv.ui.components.LocalAmbientBackdropTint
import org.siloserver.silo.tv.ui.components.TvLoadingScreen
import org.siloserver.silo.tv.ui.components.TvPageBreadcrumb
import org.siloserver.silo.tv.ui.components.TvPageBreadcrumbTopInset
import org.siloserver.silo.tv.ui.components.TvRootHeroBackdrop
import org.siloserver.silo.tv.ui.components.bidiIsolated
import org.siloserver.silo.tv.ui.components.rememberAmbientBackdropTintState
import org.siloserver.silo.tv.ui.focus.TvFrameRelocationMaxAttempts
import org.siloserver.silo.tv.ui.focus.TvObservedFocusResult
import org.siloserver.silo.tv.ui.focus.claimFocusOrReport
import org.siloserver.silo.tv.ui.focus.requestFocusUntilObserved
import org.siloserver.silo.tv.ui.theme.DarkBackground
import org.siloserver.silo.tv.ui.theme.DarkSurface
import org.siloserver.silo.tv.ui.theme.DarkSurfaceElevated
import org.siloserver.silo.tv.ui.theme.FocusedContainer
import org.siloserver.silo.tv.ui.theme.FocusedContent
import org.siloserver.silo.tv.ui.theme.GlassBorderTop
import org.siloserver.silo.tv.ui.theme.OpsBorderSubtle
import org.siloserver.silo.tv.ui.theme.OpsGreen
import org.siloserver.silo.tv.ui.theme.OpsMuted
import org.siloserver.silo.tv.ui.theme.SiloOnPeach
import org.siloserver.silo.tv.ui.theme.SiloOnSurface
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.TvSkyline
import org.siloserver.silo.util.IsoDate
import org.siloserver.silo.viewmodel.CalendarUiState
import org.siloserver.silo.viewmodel.CalendarViewMode
import org.siloserver.silo.viewmodel.CalendarViewModel

internal data class TvCalendarDetailTarget(
    val contentId: String,
    val seasonNumber: Int? = null,
    val episodeContentId: String? = null,
)

/** Carries an aired episode into the exact mode of the combined Series page. */
internal fun tvCalendarDetailTarget(item: CalendarItem): TvCalendarDetailTarget {
    val seriesContentId = item.seriesId?.trim()?.takeIf { it.isNotEmpty() }
    if (item.isEpisode && seriesContentId != null && item.seasonNumber != null) {
        return TvCalendarDetailTarget(
            contentId = seriesContentId,
            seasonNumber = item.seasonNumber,
            episodeContentId = item.contentId,
        )
    }

    return TvCalendarDetailTarget(contentId = item.contentId)
}

internal fun shouldReturnCalendarFocusToControls(
    focusedShelfIndex: Int?,
    firstFocusableShelfIndex: Int,
    isReturningToControls: Boolean,
): Boolean = focusedShelfIndex != null &&
    focusedShelfIndex == firstFocusableShelfIndex &&
    !isReturningToControls

internal enum class CalendarControlFocusZone { Filter, WeekStrip }

internal enum class CalendarUpFallbackAction {
    EnterMenu,
    FocusFilter,
    ReturnToControls,
    StayInContent,
    MoveWithinContent,
}

internal fun calendarUpFallbackAction(
    focusedShelfIndex: Int?,
    firstFocusableShelfIndex: Int,
    isReturningToControls: Boolean,
    focusedControlZone: CalendarControlFocusZone?,
    isRepeat: Boolean = false,
): CalendarUpFallbackAction = when {
    isRepeat && isReturningToControls -> CalendarUpFallbackAction.StayInContent
    shouldReturnCalendarFocusToControls(
        focusedShelfIndex = focusedShelfIndex,
        firstFocusableShelfIndex = firstFocusableShelfIndex,
        isReturningToControls = isReturningToControls,
    ) -> if (isRepeat) CalendarUpFallbackAction.StayInContent else CalendarUpFallbackAction.ReturnToControls
    focusedShelfIndex == null && isRepeat -> CalendarUpFallbackAction.StayInContent
    focusedControlZone == CalendarControlFocusZone.WeekStrip -> CalendarUpFallbackAction.FocusFilter
    focusedControlZone == CalendarControlFocusZone.Filter -> CalendarUpFallbackAction.EnterMenu
    else -> CalendarUpFallbackAction.MoveWithinContent
}

private val ObsidianPanel = DarkSurface.copy(alpha = 0.78f)
private val ObsidianCell = DarkSurface.copy(alpha = 0.68f)
private val ObsidianTrack = DarkSurface.copy(alpha = 0.84f)
private val CalendarPosterBg = DarkSurface
private val CalendarPillShape = RoundedCornerShape(999.dp)
private val CalendarCardShape = RoundedCornerShape(11.dp)
private val CalendarAgendaPanelShape = RoundedCornerShape(18.dp)
private val CalendarAgendaRowShape = RoundedCornerShape(10.dp)
private val CalendarMiniPosterShape = RoundedCornerShape(4.dp)
private val CalendarAgendaPosterShape = RoundedCornerShape(7.dp)
private val CalendarPosterScrim = Brush.verticalGradient(
    0f to Color.Transparent,
    0.46f to DarkBackground.copy(alpha = 0.74f),
    1f to DarkBackground.copy(alpha = 0.96f),
)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvCalendarScreen(
    onOpenItemDetailSelection: (
        contentId: String,
        seasonNumber: Int?,
        episodeContentId: String?,
    ) -> Unit,
    onInitialContentFocus: () -> Unit = {},
    onMoveUpToMenu: () -> Unit = {},
    focusRequest: Int = 0,
    onContentUpFallbackChanged: ((((Boolean) -> Boolean)?) -> Unit)? = null,
    viewModel: CalendarViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current

    var controlsHaveFocus by remember { mutableStateOf(false) }
    val viewModeFocusRequesters = remember {
        mapOf(
            CalendarViewMode.Week to FocusRequester(),
            CalendarViewMode.Month to FocusRequester(),
        )
    }
    val filterFocusRequesters = remember {
        mapOf(
            CalendarFilter.Following to FocusRequester(),
            CalendarFilter.Trending to FocusRequester(),
            CalendarFilter.All to FocusRequester(),
        )
    }
    val firstAgendaFocusRequester = remember { FocusRequester() }
    val selectedMonthDayFocusRequester = remember { FocusRequester() }
    var lastAppliedFocusRequest by remember { mutableIntStateOf(-1) }
    var focusedItem by remember { mutableStateOf<CalendarItem?>(null) }

    val tintState = rememberAmbientBackdropTintState()
    val initialTintItem = remember(state.days, state.visibleDates) {
        state.visibleDates
            .asSequence()
            .mapNotNull { date ->
                state.itemsFor(date).firstOrNull { !it.posterUrl.isNullOrBlank() }
            }
            .firstOrNull()
    }
    LaunchedEffect(initialTintItem?.contentId, initialTintItem?.posterUrl) {
        if (focusedItem == null) {
            tintState.set(null, initialTintItem?.posterUrl)
        }
    }

    // Clear stale focusedItem when period/view/filter changes.
    LaunchedEffect(state.viewMode, state.rangeStart, state.filter) {
        focusedItem = null
    }

    // Shell-to-screen initial focus handoff.
    LaunchedEffect(focusRequest, state.isLoading) {
        if (focusRequest == lastAppliedFocusRequest) return@LaunchedEffect
        if (state.isLoading) return@LaunchedEffect
        withFrameNanos { }
        withFrameNanos { }
        val targetRequester = viewModeFocusRequesters[state.viewMode]
            ?: filterFocusRequesters[state.filter]
            ?: filterFocusRequesters.getValue(CalendarFilter.Following)
        val applied = requestFocusUntilObserved(
            maxAttempts = TvFrameRelocationMaxAttempts,
            awaitAttempt = { withFrameNanos { } },
            requestFocus = targetRequester::requestFocus,
            isFocused = { controlsHaveFocus },
        ) == TvObservedFocusResult.Focused
        if (applied) {
            kotlinx.coroutines.delay(100)
            requestFocusUntilObserved(
                maxAttempts = TvFrameRelocationMaxAttempts,
                awaitAttempt = { withFrameNanos { } },
                requestFocus = targetRequester::requestFocus,
                isFocused = { controlsHaveFocus },
            )
            withFrameNanos { }
            if (lastAppliedFocusRequest != focusRequest) {
                lastAppliedFocusRequest = focusRequest
                onInitialContentFocus()
            }
        }
    }

    // Up-fallback protocol with TvMainShell.
    val currentUpFallback = rememberUpdatedState<(Boolean) -> Boolean> { isRepeat ->
        when {
            controlsHaveFocus && !isRepeat -> {
                onMoveUpToMenu()
                true
            }
            controlsHaveFocus && isRepeat -> true
            else -> focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Up)
        }
    }
    val upFallbackRegistration: (Boolean) -> Boolean = remember {
        { isRepeat -> currentUpFallback.value(isRepeat) }
    }
    DisposableEffect(onContentUpFallbackChanged, upFallbackRegistration) {
        onContentUpFallbackChanged?.invoke(upFallbackRegistration)
        onDispose { onContentUpFallbackChanged?.invoke(null) }
    }

    val openItem: (CalendarItem) -> Unit = { item ->
        val target = tvCalendarDetailTarget(item)
        TvCalendarDetailHints.record(target, item)
        onOpenItemDetailSelection(
            target.contentId,
            target.seasonNumber,
            target.episodeContentId,
        )
    }

    val onItemFocus: (CalendarItem, Boolean) -> Unit = { item, focused ->
        if (focused) {
            focusedItem = item
            tintState.set(null, item.posterUrl)
        } else if (focusedItem?.contentId == item.contentId) {
            focusedItem = null
        }
    }

    CompositionLocalProvider(LocalAmbientBackdropTint provides tintState) {
        Box(modifier = Modifier.fillMaxSize()) {
            TvRootHeroBackdrop(
                content = null,
                emptyWashColor = DarkSurface,
                modifier = Modifier.fillMaxSize(),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = TvSkyline.safeAreaX,
                        end = TvSkyline.safeAreaX,
                        top = org.siloserver.silo.tv.ui.shell.TvTopMenuLayout.contentTopInset,
                        bottom = 18.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CalendarHeaderAndControls(
                    state = state,
                    viewModeFocusRequesters = viewModeFocusRequesters,
                    filterFocusRequesters = filterFocusRequesters,
                    onControlsFocusChanged = { hasFocus ->
                        controlsHaveFocus = hasFocus
                        if (hasFocus && lastAppliedFocusRequest != focusRequest) {
                            lastAppliedFocusRequest = focusRequest
                            onInitialContentFocus()
                        }
                    },
                    onSelectViewMode = viewModel::setViewMode,
                    onPrevPeriod = viewModel::prevPeriod,
                    onToday = viewModel::goToToday,
                    onNextPeriod = viewModel::nextPeriod,
                    onSelectFilter = viewModel::setFilter,
                )

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when {
                        state.isLoading -> TvLoadingScreen()
                        state.error != null -> CalendarMessage(
                            title = state.error?.text() ?: stringResource(CommonR.string.calendar_error_loadFailed),
                            subtitle = stringResource(CommonR.string.calendar_error_tryAnotherWeek),
                            actions = listOf(
                                CalendarAction(stringResource(CommonR.string.states_refresh), viewModel::refresh),
                            ),
                        )
                        state.viewMode == CalendarViewMode.Week -> {
                            if (!state.hasAnyItems) {
                                CalendarMessage(
                                    title = stringResource(emptyTitle(state.filter)),
                                    subtitle = stringResource(emptyCopy(state.filter)),
                                    actions = emptyStateLinks(state.filter).map { (value, label) ->
                                        CalendarAction(stringResource(label)) {
                                            viewModel.setFilter(value)
                                            filterFocusRequesters[value]?.claimFocusOrReport(
                                                target = "calendar_filter",
                                                action = "empty_state_link",
                                            )
                                        }
                                    },
                                )
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    WeeklyCalendarGrid(
                                        state = state,
                                        onItemFocused = onItemFocus,
                                        onItemClicked = openItem,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                    )
                                    val infoItem = focusedItem
                                        ?: state.itemsFor(state.today).firstOrNull()
                                        ?: state.weekDates.firstNotNullOfOrNull { state.itemsFor(it).firstOrNull() }
                                    val infoDate = infoItem?.let { target ->
                                        state.weekDates.firstOrNull { d ->
                                            state.itemsFor(d).any { it.contentId == target.contentId }
                                        }
                                    }
                                    if (infoItem != null) {
                                        CalendarWeekLiveInfoBar(
                                            item = infoItem,
                                            isoDate = infoDate,
                                            isToday = infoDate == state.today,
                                        )
                                    }
                                }
                            }
                        }
                        else -> MonthlyCalendarSplitView(
                            state = state,
                            selectedDayFocusRequester = selectedMonthDayFocusRequester,
                            firstAgendaFocusRequester = firstAgendaFocusRequester,
                            onSelectDay = viewModel::selectDay,
                            onItemFocused = onItemFocus,
                            onItemClicked = openItem,
                        )
                    }
                }
            }
        }
    }
}

// MARK: - Header & Controls

@Composable
private fun CalendarHeaderAndControls(
    state: CalendarUiState,
    viewModeFocusRequesters: Map<CalendarViewMode, FocusRequester>,
    filterFocusRequesters: Map<String, FocusRequester>,
    onControlsFocusChanged: (Boolean) -> Unit,
    onSelectViewMode: (CalendarViewMode) -> Unit,
    onPrevPeriod: () -> Unit,
    onToday: () -> Unit,
    onNextPeriod: () -> Unit,
    onSelectFilter: (String) -> Unit,
) {
    val locale = currentFormatLocale()
    val periodTitle = remember(state.viewMode, state.weekStart, state.monthStart, locale) {
        formatPeriodHeading(state, locale)
    }
    val presets = listOf(
        CalendarFilter.Following to stringResource(CommonR.string.calendar_filter_following),
        CalendarFilter.Trending to stringResource(CommonR.string.calendar_filter_trending),
        CalendarFilter.All to stringResource(CommonR.string.calendar_filter_all),
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Unified Obsidian Silk Header Row: Left Period + [‹ Today ›] | Right Underline Filters + [Week | Month]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { onControlsFocusChanged(it.hasFocus) }
                .focusGroup(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    TvPageBreadcrumb(
                        text = if (state.viewMode == CalendarViewMode.Week) {
                            "CALENDAR  ·  WEEKLY SCHEDULE"
                        } else {
                            "CALENDAR  ·  MONTHLY SCHEDULE"
                        },
                    )
                    Text(
                        text = periodTitle,
                        fontSize = 24.sp,
                        lineHeight = 27.sp,
                        fontWeight = FontWeight.Bold,
                        color = SiloOnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Period Navigation Pill: ‹ | Today | ›
                Row(
                    modifier = Modifier
                        .padding(bottom = 2.dp)
                        .clip(CalendarPillShape)
                        .background(ObsidianTrack)
                        .border(1.dp, OpsBorderSubtle, CalendarPillShape)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CalendarNavIconPill(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = stringResource(CommonR.string.calendar_previousWeek),
                        onClick = onPrevPeriod,
                    )
                    CalendarActionPill(
                        label = stringResource(CommonR.string.calendar_today),
                        highlighted = !state.isCurrentPeriod,
                        onClick = onToday,
                    )
                    CalendarNavIconPill(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(CommonR.string.calendar_nextWeek),
                        onClick = onNextPeriod,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.padding(bottom = 2.dp),
            ) {
                // Clean Typographic Underline Filters: Following · Trending · All
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    presets.forEach { (value, label) ->
                        CalendarUnderlineFilterTab(
                            label = label,
                            selected = state.filter == value,
                            focusRequester = filterFocusRequesters[value],
                            onClick = { onSelectFilter(value) },
                        )
                    }
                }

                // View Switcher: Week | Month
                Row(
                    modifier = Modifier
                        .clip(CalendarPillShape)
                        .background(ObsidianTrack)
                        .border(1.dp, OpsBorderSubtle, CalendarPillShape)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CalendarPillSegment(
                        label = "Week",
                        selected = state.viewMode == CalendarViewMode.Week,
                        focusRequester = viewModeFocusRequesters[CalendarViewMode.Week],
                        onClick = { onSelectViewMode(CalendarViewMode.Week) },
                    )
                    CalendarPillSegment(
                        label = "Month",
                        selected = state.viewMode == CalendarViewMode.Month,
                        focusRequester = viewModeFocusRequesters[CalendarViewMode.Month],
                        onClick = { onSelectViewMode(CalendarViewMode.Month) },
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(OpsBorderSubtle),
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CalendarUnderlineFilterTab(
    label: String,
    selected: Boolean,
    focusRequester: FocusRequester?,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onClick,
            shape = ClickableSurfaceDefaults.shape(shape = CalendarPillShape),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                contentColor = if (selected) SiloOnSurface else OpsMuted.copy(alpha = 0.68f),
                focusedContainerColor = FocusedContainer,
                focusedContentColor = FocusedContent,
                pressedContainerColor = FocusedContainer,
                pressedContentColor = FocusedContent,
            ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
            border = ClickableSurfaceDefaults.border(
                border = Border.None,
                focusedBorder = Border.None,
            ),
            modifier = Modifier
                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                .onFocusChanged { focused = it.hasFocus },
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (selected || focused) FontWeight.SemiBold else FontWeight.Medium,
                color = when {
                    focused -> FocusedContent
                    selected -> SiloOnSurface
                    else -> OpsMuted.copy(alpha = 0.68f)
                },
                maxLines = 1,
                modifier = Modifier.padding(
                    horizontal = if (focused) 11.dp else 4.dp,
                    vertical = 5.dp,
                ),
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .width(if (selected && !focused) 28.dp else 0.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (selected && !focused) SiloPeach else Color.Transparent),
        )
    }
}

// MARK: - Alternate View 1: Weekly 7-Column Schedule

@Composable
private fun WeeklyCalendarGrid(
    state: CalendarUiState,
    onItemFocused: (CalendarItem, Boolean) -> Unit,
    onItemClicked: (CalendarItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = currentFormatLocale()
    val weekdayFormatter = remember(locale) { LocaleFormat.dateFormatter("EEE", "EEE", locale) }

    Row(
        modifier = modifier
            .focusGroup(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        state.weekDates.forEach { date ->
            val localDate = remember(date) { LocalDate.parse(date) }
            val isToday = date == state.today
            val items = state.itemsFor(date)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Day Column Header
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = "${localDate.format(weekdayFormatter).uppercase()} ${localDate.dayOfMonth}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.5.sp,
                            lineHeight = 13.sp,
                            letterSpacing = 1.1.sp,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isToday) SiloPeach else Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                        )
                        if (isToday) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(SiloPeach),
                            )
                            Text(
                                text = "TODAY",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 8.5.sp,
                                lineHeight = 10.sp,
                                letterSpacing = 1.0.sp,
                                fontWeight = FontWeight.Bold,
                                color = SiloPeach,
                                maxLines = 1,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(
                                if (isToday) SiloPeach.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.12f),
                            ),
                    )
                }

                if (items.isEmpty()) {
                    Text(
                        text = stringResource(CommonR.string.calendar_nothingScheduled),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.5.sp,
                        lineHeight = 13.sp,
                        color = Color.White.copy(alpha = 0.34f),
                        modifier = Modifier.padding(top = 6.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        // Safe padding prevents focused borders from ever clipping at column edges
                        contentPadding = PaddingValues(top = 6.dp, bottom = 18.dp, start = 4.dp, end = 4.dp),
                    ) {
                        itemsIndexed(items, key = { _, it -> "$date-${it.contentId}" }) { _, item ->
                            WeeklyPosterCard(
                                item = item,
                                onFocusChanged = { focused -> onItemFocused(item, focused) },
                                onClick = { onItemClicked(item) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun WeeklyPosterCard(
    item: CalendarItem,
    onFocusChanged: (Boolean) -> Unit,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    LaunchedEffect(isFocused, item.contentId) {
        onFocusChanged(isFocused)
    }

    val badges = remember(item.badges) { item.badges.mapNotNull(::calendarBadgeLabel) }
    val shortMeta = shortEpisodeOrMovieTag(item)
    val airTime = remember(item) { item.localDisplayAirTime() }

    Card(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = CardDefaults.shape(shape = CalendarCardShape),
        scale = CardDefaults.scale(focusedScale = 1f),
        border = CardDefaults.border(
            border = Border(
                border = BorderStroke(1.dp, OpsBorderSubtle),
                shape = CalendarCardShape,
            ),
            focusedBorder = Border(
                border = BorderStroke(2.dp, FocusedContainer),
                shape = CalendarCardShape,
            ),
        ),
        colors = CardDefaults.colors(containerColor = CalendarPosterBg),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(2f / 3f)
            .alpha(if (item.watched) 0.70f else 1f),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            ThumbhashImage(
                url = item.posterUrl,
                thumbhash = item.posterThumbhash,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                defaultArtwork = DefaultArtworkKind.forItemType(item.type),
            )

            // Warm obsidian bottom gradient for sticker-free editorial typography
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.58f)
                    .align(Alignment.BottomCenter)
                    .background(CalendarPosterScrim),
            )

            // Bottom editorial tag + title + status dot & time (ZERO corner stickers)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                badges.firstOrNull()?.let { badge ->
                    Text(
                        text = badge.text().uppercase(),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        lineHeight = 10.sp,
                        letterSpacing = 0.9.sp,
                        fontWeight = FontWeight.Bold,
                        color = SiloPeach,
                        maxLines = 1,
                    )
                }
                Text(
                    text = item.title,
                    fontSize = 11.5.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = SiloOnSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val footer = listOfNotNull(shortMeta, airTime).joinToString(" · ")
                if (footer.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(if (item.watched) OpsGreen else SiloPeach),
                        )
                        Text(
                            text = footer,
                            fontSize = 9.5.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isFocused) SiloPeach else OpsMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarWeekLiveInfoBar(
    item: CalendarItem,
    isoDate: String?,
    isToday: Boolean,
) {
    val locale = currentFormatLocale()
    val dayFmt = remember(locale) { LocaleFormat.dateFormatter("EEEdMMM", "EEE d MMM", locale) }
    val dateLabel = remember(isoDate, locale) {
        isoDate?.let { runCatching { LocalDate.parse(it).format(dayFmt) }.getOrNull() }
    }
    val subtitle = cardSubtitle(item)
    val airTime = remember(item) { item.localDisplayAirTime() }
    val statusDotColor = when {
        item.watched -> OpsGreen
        isToday -> SiloPeach
        else -> OpsMuted
    }
    val statusLabel = when {
        item.watched -> "✓ ${stringResource(CommonR.string.calendar_watched)}"
        isToday && !airTime.isNullOrBlank() -> "Today · $airTime"
        isToday -> "Today"
        !airTime.isNullOrBlank() -> airTime
        else -> "Scheduled"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(CalendarPillShape)
            .background(DarkSurface.copy(alpha = 0.86f))
            .border(1.dp, OpsBorderSubtle, CalendarPillShape)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Text(
                text = item.title,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = SiloOnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(text = "·", fontSize = 12.5.sp, color = OpsBorderSubtle)
                Text(
                    text = subtitle,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SiloPeach,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val whenText = listOfNotNull(dateLabel, airTime).joinToString(" · ")
            if (whenText.isNotBlank()) {
                Text(text = "·", fontSize = 12.5.sp, color = OpsBorderSubtle)
                Text(
                    text = whenText,
                    fontSize = 12.sp,
                    color = OpsMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(statusDotColor),
            )
            Text(
                text = statusLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = statusDotColor,
                maxLines = 1,
            )
        }
    }
}

// MARK: - Alternate View 2: Monthly Grid + Smoked-Glass Day Agenda Panel

@Composable
private fun MonthlyCalendarSplitView(
    state: CalendarUiState,
    selectedDayFocusRequester: FocusRequester,
    firstAgendaFocusRequester: FocusRequester,
    onSelectDay: (String) -> Unit,
    onItemFocused: (CalendarItem, Boolean) -> Unit,
    onItemClicked: (CalendarItem) -> Unit,
) {
    val monthDates = state.monthDates
    if (monthDates.isEmpty()) return

    val firstDate = monthDates.first()
    val leadingBlanks = remember(firstDate) { (IsoDate.isoDayOfWeek(firstDate) - 1).coerceIn(0, 6) }
    val cells: List<String?> = remember(monthDates, leadingBlanks) {
        val raw = List<String?>(leadingBlanks) { null } + monthDates
        val remainder = raw.size % 7
        if (remainder == 0) raw else raw + List<String?>(7 - remainder) { null }
    }
    val weeks: List<List<String?>> = remember(cells) { cells.chunked(7) }

    val selectedDate = state.selectedDay
        .takeIf { it in monthDates }
        ?: state.today.takeIf { it in monthDates }
        ?: firstDate
    val agendaItems = state.itemsFor(selectedDate)

    val weekdayHeaders = remember { listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN") }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // LEFT: 7-Column Calendar Grid
        Column(
            modifier = Modifier
                .weight(0.67f)
                .fillMaxHeight()
                .focusGroup(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                weekdayHeaders.forEach { dayName ->
                    Text(
                        text = dayName,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.56f),
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 6.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                weeks.forEach { weekRow ->
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        weekRow.forEachIndexed { colIndex, isoDate ->
                            if (isoDate == null) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.03f)),
                                )
                            } else {
                                val dayItems = state.itemsFor(isoDate)
                                val isToday = isoDate == state.today
                                val isSelected = isoDate == selectedDate
                                val isRightEdge = colIndex == 6 || isoDate == monthDates.last()
                                MonthDayCell(
                                    date = isoDate,
                                    items = dayItems,
                                    isToday = isToday,
                                    isSelected = isSelected,
                                    focusRequester = if (isSelected) selectedDayFocusRequester else null,
                                    onFocused = { onSelectDay(isoDate) },
                                    onClick = {
                                        onSelectDay(isoDate)
                                        if (dayItems.isNotEmpty()) {
                                            firstAgendaFocusRequester.claimFocusOrReport(
                                                target = "calendar_month_agenda",
                                                action = "day_click",
                                            )
                                        }
                                    },
                                    onMoveRightToAgenda = if (isRightEdge && dayItems.isNotEmpty()) {
                                        {
                                            firstAgendaFocusRequester.claimFocusOrReport(
                                                target = "calendar_month_agenda",
                                                action = "right_edge",
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                            }
                        }
                    }
                }
            }
        }

        // RIGHT: Smoked-Glass Day Agenda Panel
        MonthDayAgendaPanel(
            date = selectedDate,
            isToday = selectedDate == state.today,
            items = agendaItems,
            firstItemFocusRequester = firstAgendaFocusRequester,
            onReturnToGrid = {
                selectedDayFocusRequester.claimFocusOrReport(
                    target = "calendar_month_selected_day",
                    action = "agenda_left",
                )
            },
            onItemFocused = onItemFocused,
            onItemClicked = onItemClicked,
            modifier = Modifier
                .weight(0.33f)
                .fillMaxHeight(),
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun MonthDayCell(
    date: String,
    items: List<CalendarItem>,
    isToday: Boolean,
    isSelected: Boolean,
    focusRequester: FocusRequester?,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    onMoveRightToAgenda: (() -> Boolean)?,
    modifier: Modifier = Modifier,
) {
    val localDate = remember(date) { LocalDate.parse(date) }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(shape = CalendarCardShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (isSelected) SiloPeach.copy(alpha = 0.14f) else ObsidianCell,
            contentColor = SiloOnSurface,
            focusedContainerColor = SiloPeach.copy(alpha = 0.18f),
            focusedContentColor = SiloOnSurface,
            pressedContainerColor = SiloPeach.copy(alpha = 0.22f),
            pressedContentColor = SiloOnSurface,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.02f),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = when {
                        isSelected -> FocusedContainer
                        isToday -> SiloPeach.copy(alpha = 0.50f)
                        else -> OpsBorderSubtle
                    },
                ),
                shape = CalendarCardShape,
            ),
            focusedBorder = Border(
                border = BorderStroke(2.dp, FocusedContainer),
                shape = CalendarCardShape,
            ),
        ),
        modifier = modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { if (it.isFocused) onFocused() }
            .onPreviewKeyEvent { event ->
                if (
                    onMoveRightToAgenda != null &&
                    event.type == KeyEventType.KeyDown &&
                    event.key == Key.DirectionRight
                ) {
                    onMoveRightToAgenda()
                } else {
                    false
                }
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = localDate.dayOfMonth.toString(),
                    fontSize = 12.5.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        isFocused || isSelected -> SiloOnSurface
                        isToday -> SiloPeach
                        else -> OpsMuted
                    },
                )
                if (isToday) {
                    Box(
                        modifier = Modifier
                            .size(5.5.dp)
                            .clip(CircleShape)
                            .background(SiloPeach),
                    )
                }
            }

            if (items.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    items.take(3).forEach { item ->
                        ThumbhashImage(
                            url = item.posterUrl,
                            thumbhash = item.posterThumbhash,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            decodeSizePx = 64,
                            crossfadeMillis = 0,
                            defaultArtwork = DefaultArtworkKind.forItemType(item.type),
                            modifier = Modifier
                                .size(width = 19.dp, height = 28.dp)
                                .clip(CalendarMiniPosterShape)
                                .border(
                                    0.5.dp,
                                    Color.White.copy(alpha = 0.20f),
                                    CalendarMiniPosterShape,
                                ),
                        )
                    }
                    if (items.size > 3) {
                        Text(
                            text = "+${items.size - 3}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            lineHeight = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = SiloPeach,
                            modifier = Modifier.padding(start = 1.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthDayAgendaPanel(
    date: String,
    isToday: Boolean,
    items: List<CalendarItem>,
    firstItemFocusRequester: FocusRequester,
    onReturnToGrid: () -> Boolean,
    onItemFocused: (CalendarItem, Boolean) -> Unit,
    onItemClicked: (CalendarItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val localDate = remember(date) { LocalDate.parse(date) }
    val locale = currentFormatLocale()
    val dayHeadingFormatter = remember(locale) { LocaleFormat.dateFormatter("EEEdMMM", "EEE, MMM d", locale) }

    Column(
        modifier = modifier
            .clip(CalendarAgendaPanelShape)
            .background(ObsidianPanel)
            .border(1.dp, OpsBorderSubtle, CalendarAgendaPanelShape)
            .padding(vertical = 16.dp)
            .focusGroup(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = buildString {
                    append(localDate.format(dayHeadingFormatter))
                    if (isToday) append(" · Today")
                },
                fontSize = 17.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.Bold,
                color = SiloOnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = if (items.size == 1) "1 RELEASE" else "${items.size} RELEASES",
                fontFamily = FontFamily.Monospace,
                fontSize = 9.5.sp,
                letterSpacing = 1.1.sp,
                fontWeight = FontWeight.Bold,
                color = SiloPeach,
                maxLines = 1,
            )
        }

        Spacer(modifier = Modifier.height(11.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .height(1.dp)
                .background(OpsBorderSubtle),
        )

        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(CommonR.string.calendar_nothingScheduled),
                    fontSize = 12.5.sp,
                    color = OpsMuted.copy(alpha = 0.60f),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 10.dp),
            ) {
                itemsIndexed(items, key = { _, it -> "agenda-$date-${it.contentId}" }) { index, item ->
                    MonthAgendaRow(
                        item = item,
                        focusRequester = if (index == 0) firstItemFocusRequester else null,
                        onReturnToGrid = onReturnToGrid,
                        onFocusChanged = { focused -> onItemFocused(item, focused) },
                        onClick = { onItemClicked(item) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun MonthAgendaRow(
    item: CalendarItem,
    focusRequester: FocusRequester?,
    onReturnToGrid: () -> Boolean,
    onFocusChanged: (Boolean) -> Unit,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    LaunchedEffect(isFocused, item.contentId) {
        onFocusChanged(isFocused)
    }

    val subtitle = cardSubtitle(item)
    val airTime = remember(item) { item.localDisplayAirTime() }

    Column(modifier = Modifier.fillMaxWidth()) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = ClickableSurfaceDefaults.shape(shape = CalendarAgendaRowShape),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                contentColor = SiloOnSurface,
                focusedContainerColor = SiloPeach.copy(alpha = 0.11f),
                focusedContentColor = SiloOnSurface,
                pressedContainerColor = SiloPeach.copy(alpha = 0.15f),
                pressedContentColor = SiloOnSurface,
            ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
            border = ClickableSurfaceDefaults.border(
                border = Border.None,
                focusedBorder = Border.None,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                .drawWithContent {
                    drawContent()
                    if (isFocused) {
                        val barWidth = 3.dp.toPx()
                        val vInset = 10.dp.toPx()
                        drawRoundRect(
                            color = SiloPeach,
                            topLeft = Offset(0f, vInset),
                            size = Size(barWidth, (size.height - vInset * 2f).coerceAtLeast(8f)),
                            cornerRadius = CornerRadius(barWidth, barWidth),
                        )
                    }
                }
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionLeft) {
                        onReturnToGrid()
                    } else {
                        false
                    }
                },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ThumbhashImage(
                    url = item.posterUrl,
                    thumbhash = item.posterThumbhash,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    defaultArtwork = DefaultArtworkKind.forItemType(item.type),
                    modifier = Modifier
                        .size(width = 40.dp, height = 60.dp)
                        .clip(CalendarAgendaPosterShape)
                        .border(1.dp, OpsBorderSubtle, CalendarAgendaPosterShape),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = item.title,
                        fontSize = 13.5.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = SiloOnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = SiloPeach.copy(alpha = 0.86f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.5.dp)
                                .clip(CircleShape)
                                .background(if (item.watched) OpsGreen else SiloPeach),
                        )
                        Text(
                            text = when {
                                item.watched -> stringResource(CommonR.string.calendar_watched)
                                !airTime.isNullOrBlank() -> airTime
                                else -> "Scheduled"
                            },
                            fontSize = 11.sp,
                            color = if (item.watched) OpsGreen else OpsMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.06f)),
        )
    }
}

// MARK: - Obsidian Silk Control Pills

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CalendarPillSegment(
    label: String,
    selected: Boolean,
    focusRequester: FocusRequester?,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = CalendarPillShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) FocusedContainer else Color.Transparent,
            contentColor = if (selected) FocusedContent else OpsMuted,
            focusedContainerColor = FocusedContainer,
            focusedContentColor = FocusedContent,
            pressedContainerColor = FocusedContainer,
            pressedContentColor = FocusedContent,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border.None,
            focusedBorder = Border(
                border = BorderStroke(1.dp, SiloPeach),
                shape = CalendarPillShape,
            ),
        ),
        modifier = if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                lineHeight = 14.sp,
                style = MaterialTheme.typography.labelMedium.copy(platformStyle = org.siloserver.silo.tv.ui.theme.SiloOpsAlignedPlatformStyle),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CalendarActionPill(
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = CalendarPillShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = if (highlighted) SiloPeach else OpsMuted,
            focusedContainerColor = FocusedContainer,
            focusedContentColor = FocusedContent,
            pressedContainerColor = FocusedContainer,
            pressedContentColor = FocusedContent,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border.None,
            focusedBorder = Border.None,
        ),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                lineHeight = 14.sp,
                style = MaterialTheme.typography.labelMedium.copy(platformStyle = org.siloserver.silo.tv.ui.theme.SiloOpsAlignedPlatformStyle),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CalendarNavIconPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val shape = CalendarPillShape
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = OpsMuted,
            focusedContainerColor = FocusedContainer,
            focusedContentColor = FocusedContent,
            pressedContainerColor = FocusedContainer,
            pressedContentColor = FocusedContent,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border.None,
            focusedBorder = Border.None,
        ),
        modifier = Modifier.size(28.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

// MARK: - Empty / Error Message

private data class CalendarAction(val label: String, val onClick: () -> Unit)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CalendarMessage(
    title: String,
    subtitle: String,
    actions: List<CalendarAction>,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.CalendarMonth,
                contentDescription = null,
                tint = SiloPeach.copy(alpha = 0.55f),
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.64f),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                actions.forEach { action ->
                    val btnShape = org.siloserver.silo.tv.ui.theme.SiloOpsButtonShape
                    Surface(
                        onClick = action.onClick,
                        shape = ClickableSurfaceDefaults.shape(shape = btnShape),
                        colors = ClickableSurfaceDefaults.colors(
                            containerColor = ObsidianTrack,
                            contentColor = Color.White,
                            focusedContainerColor = SiloPeach,
                            focusedContentColor = SiloOnPeach,
                            pressedContainerColor = SiloPeach,
                            pressedContentColor = SiloOnPeach,
                        ),
                        border = ClickableSurfaceDefaults.border(
                            border = Border(BorderStroke(1.dp, GlassBorderTop), shape = btnShape),
                            focusedBorder = Border(BorderStroke(1.dp, org.siloserver.silo.tv.ui.theme.SiloPeachBright), shape = btnShape),
                        ),
                        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(140.dp)
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = action.label,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                style = androidx.compose.ui.text.TextStyle(platformStyle = org.siloserver.silo.tv.ui.theme.SiloOpsAlignedPlatformStyle),
                            )
                        }
                    }
                }
            }
        }
    }
}

// MARK: - Formatting Helpers

private fun formatPeriodHeading(state: CalendarUiState, locale: java.util.Locale): String {
    return when (state.viewMode) {
        CalendarViewMode.Month -> {
            val anchor = state.monthStart.takeIf { it.isNotBlank() } ?: state.today
            if (anchor.isBlank()) return ""
            val fmt = LocaleFormat.dateFormatter("yMMMM", "MMMM yyyy", locale)
            LocalDate.parse(anchor).format(fmt)
        }
        CalendarViewMode.Week -> {
            val dates = state.weekDates
            if (dates.isEmpty()) return ""
            val start = LocalDate.parse(dates.first())
            val end = LocalDate.parse(dates.last())
            val shortFmt = LocaleFormat.dateFormatter("dMMM", "d MMM", locale)
            val endFmt = LocaleFormat.dateFormatter("dMMMy", "d MMM yyyy", locale)
            "${start.format(shortFmt)} – ${end.format(endFmt)}"
        }
    }
}

@Composable
private fun shortEpisodeOrMovieTag(item: CalendarItem): String? {
    val season = item.seasonNumber
    val episode = item.episodeNumber
    return when {
        item.isEpisode && season != null && episode != null ->
            stringResource(
                CommonR.string.catalog_episodeCaption,
                LocaleFormat.codeNumber(season),
                LocaleFormat.codeNumber(episode),
            )
        item.type == CalendarItemType.Movie -> stringResource(CommonR.string.calendar_movie)
        else -> null
    }
}

@Composable
private fun cardSubtitle(item: CalendarItem): String? {
    val parts = mutableListOf<String>()
    if (item.isEpisode) {
        val season = item.seasonNumber
        val episode = item.episodeNumber
        if (season != null && episode != null) {
            parts.add(
                stringResource(
                    CommonR.string.catalog_episodeCaption,
                    LocaleFormat.codeNumber(season),
                    LocaleFormat.codeNumber(episode),
                ),
            )
        }
        item.episodeTitle?.takeIf { it.isNotBlank() }?.let {
            parts.add(if (parts.isEmpty()) it else bidiIsolated(it, isRightToLeftText()))
        }
    }
    if (item.type == CalendarItemType.Movie) {
        parts.add(stringResource(CommonR.string.calendar_movie))
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

private fun emptyStateLinks(filter: String): List<Pair<String, Int>> {
    val view = if (filter == CalendarFilter.Everything) CalendarFilter.All else filter
    return listOf(
        CalendarFilter.Following to CommonR.string.calendar_filter_following,
        CalendarFilter.Trending to CommonR.string.calendar_filter_trending,
        CalendarFilter.All to CommonR.string.calendar_filter_all,
    ).filter { (value, _) -> value != view }
}

private fun emptyTitle(filter: String): Int = when (filter) {
    CalendarFilter.Following -> CommonR.string.calendar_empty_following
    CalendarFilter.Trending -> CommonR.string.calendar_empty_trending
    else -> CommonR.string.calendar_empty_everything
}

private fun emptyCopy(filter: String): Int = when (filter) {
    CalendarFilter.Following -> CommonR.string.calendar_empty_followingBody
    CalendarFilter.Trending -> CommonR.string.calendar_empty_trendingReleasesBody
    else -> CommonR.string.calendar_empty_everythingBody
}
