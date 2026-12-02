package org.siloserver.silo.tv.ui.screens.personal

import org.siloserver.silo.model.catalog.BrowseItem
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import org.siloserver.silo.common.ui.components.DefaultArtworkKind
import org.siloserver.silo.common.ui.components.ThumbhashImage
import org.siloserver.silo.common.ui.components.WatchProgressBar
import org.siloserver.silo.tv.ui.theme.SiloOnPeach
import org.siloserver.silo.tv.ui.theme.SiloPeach
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.ui.focus.FocusRequester
import org.siloserver.silo.tv.ui.focus.rememberTvFlatReturnRestoration
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import androidx.annotation.StringRes
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.siloserver.silo.common.R as CommonR
import org.koin.core.parameter.parametersOf
import org.siloserver.silo.tv.ui.components.TvCatalogGrid
import org.siloserver.silo.tv.ui.components.TvErrorScreen
import org.siloserver.silo.tv.ui.components.TvLoadingScreen
import org.siloserver.silo.tv.ui.components.TvFilterChip
import org.siloserver.silo.tv.ui.components.TvPageBreadcrumb
import org.siloserver.silo.tv.ui.components.TvPageBreadcrumbTopInset
import org.siloserver.silo.tv.ui.screens.library.TvBrowseControlRow
import org.siloserver.silo.tv.ui.screens.library.TvBrowseFilterPanel
import org.siloserver.silo.tv.ui.screens.library.TvBrowseSortPanel
import org.siloserver.silo.tv.ui.screens.library.TvLibrarySortOption
import org.siloserver.silo.tv.ui.theme.SiloBlue
import org.siloserver.silo.tv.ui.theme.Spacing
import org.siloserver.silo.tv.ui.theme.sectionEyebrow
import org.siloserver.silo.tv.ui.theme.tvPageContentPadding
import org.siloserver.silo.tv.ui.theme.tvPageStartPadding
import org.siloserver.silo.tv.ui.theme.tvPresetGridColumns
import org.siloserver.silo.viewmodel.FavoritesViewModel
import org.siloserver.silo.viewmodel.HistoryViewModel
import org.siloserver.silo.tv.ui.shell.TvTopMenuLayout
import org.siloserver.silo.viewmodel.PersonalListUiState
import org.siloserver.silo.viewmodel.PersonalListViewModel
import org.siloserver.silo.viewmodel.WatchlistViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.siloserver.silo.common.i18n.text

/**
 * Favorites / Watchlist / History screens all share the same `6-column grid
 * with pagination` layout — the only thing that differs is the header icon,
 * the title, and the ViewModel they read from. This file has one composable
 * per screen that forwards to a shared [PersonalGrid] helper.
 *
 * Favorites and Watchlist additionally carry the Browse Sort/Filter controls,
 * rendered as the grid's header row (the library collection page idiom) so
 * they scroll with the content and never sit over the grid's viewport.
 * History has no controls — it is a chronological log, and re-sorting it is
 * not a thing the list means.
 *
 * Navigated to from Settings → Library shortcuts (Phase F). None of the
 * three appears directly on the navigation rail, matching tvOS.
 */

/** Which overlay panel is open over a personal grid (mirrors Browse). */
private enum class TvPersonalPanel { Sort, Filter }

/** Catalog sources for the two lists that support sort/filter. */
private const val FavoritesSource = "favorites"
private const val WatchlistSource = "watchlist"

/**
 * The facet vocabulary these lists filter on. They are cross-library by
 * nature, so there is no one library type to ask about; "mixed" is any
 * non-audiobook-like value and selects the video facet set.
 */
private const val PersonalListFacetType = "mixed"

private enum class TvFavoriteMediaKind(
    @StringRes val label: Int,
    val mediaType: String,
) {
    Movies(label = CommonR.string.personal_filter_movies, mediaType = "movie"),
    TvShows(label = CommonR.string.personal_filter_tvShows, mediaType = "series"),
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvFavoritesScreen(
    onItemClick: (contentId: String) -> Unit,
    onInitialContentFocus: () -> Unit = {},
    viewModel: FavoritesViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val controls = rememberPersonalListControls(FavoritesSource, viewModel)
    PersonalListResumeRefresh(viewModel.uiState, { viewModel.hasLoadedOnce }, viewModel::refresh)
    PersonalGrid(
        title = stringResource(CommonR.string.personal_favorites_title),
        surfaceKey = "personal-favorites",
        icon = Icons.Filled.Favorite,
        emptyMessage = stringResource(CommonR.string.personal_favorites_emptyYet),
        state = state,
        controls = controls,
        onItemClick = onItemClick,
        onLoadMore = viewModel::loadMore,
        onRetry = viewModel::retry,
        onInitialContentFocus = onInitialContentFocus,
    )
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvWatchlistScreen(
    onItemClick: (contentId: String) -> Unit,
    onInitialContentFocus: () -> Unit = {},
    viewModel: WatchlistViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val controls = rememberPersonalListControls(WatchlistSource, viewModel)
    PersonalListResumeRefresh(viewModel.uiState, { viewModel.hasLoadedOnce }, viewModel::refresh)
    PersonalGrid(
        title = stringResource(CommonR.string.personal_watchlist_title),
        surfaceKey = "personal-watchlist",
        icon = Icons.Outlined.BookmarkBorder,
        emptyMessage = stringResource(CommonR.string.personal_watchlist_emptyYours),
        state = state,
        controls = controls,
        onItemClick = onItemClick,
        onLoadMore = viewModel::loadMore,
        onRetry = viewModel::retry,
        onInitialContentFocus = onInitialContentFocus,
    )
}

/** Saved-list content embedded in the For You page, without secondary-page chrome. */
@Composable
fun TvFavoritesInline(
    onItemClick: (contentId: String) -> Unit,
    modifier: Modifier = Modifier,
    firstItemFocusRequester: FocusRequester? = null,
    viewModel: FavoritesViewModel = koinViewModel(),
) {
    var selectedMediaKind by rememberSaveable { mutableStateOf(TvFavoriteMediaKind.Movies) }
    val state by viewModel.uiState.collectAsState()
    val controls = rememberPersonalListControls(
        source = FavoritesSource,
        listViewModel = viewModel,
        mediaType = selectedMediaKind.mediaType,
    )
    PersonalListResumeRefresh(viewModel.uiState, { viewModel.hasLoadedOnce }, viewModel::refresh)
    PersonalInlineGrid(
        state = state,
        controls = controls,
        emptyMessage = when (selectedMediaKind) {
            TvFavoriteMediaKind.Movies -> stringResource(CommonR.string.personal_favorites_emptyMovies)
            TvFavoriteMediaKind.TvShows -> stringResource(CommonR.string.personal_favorites_emptyTvShows)
        },
        emptyIcon = Icons.Filled.Favorite,
        onItemClick = onItemClick,
        onLoadMore = viewModel::loadMore,
        onRetry = viewModel::retry,
        firstItemFocusRequester = firstItemFocusRequester,
        favoriteMediaKind = selectedMediaKind,
        onFavoriteMediaKindSelected = { selectedMediaKind = it },
        modifier = modifier,
    )
}

/** Saved-list content embedded in the For You page, without secondary-page chrome. */
@Composable
fun TvWatchlistInline(
    onItemClick: (contentId: String) -> Unit,
    modifier: Modifier = Modifier,
    firstItemFocusRequester: FocusRequester? = null,
    viewModel: WatchlistViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val controls = rememberPersonalListControls(WatchlistSource, viewModel)
    PersonalListResumeRefresh(viewModel.uiState, { viewModel.hasLoadedOnce }, viewModel::refresh)
    PersonalInlineGrid(
        state = state,
        controls = controls,
        emptyMessage = stringResource(CommonR.string.personal_watchlist_emptyYours),
        emptyIcon = Icons.Outlined.BookmarkBorder,
        onItemClick = onItemClick,
        onLoadMore = viewModel::loadMore,
        onRetry = viewModel::retry,
        firstItemFocusRequester = firstItemFocusRequester,
        modifier = modifier,
    )
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvHistoryScreen(
    onItemClick: (contentId: String) -> Unit,
    onInitialContentFocus: () -> Unit = {},
    viewModel: HistoryViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    PersonalListResumeRefresh(viewModel.uiState, { viewModel.hasLoadedOnce }, viewModel::refresh)
    LaunchedEffect(state.items.isEmpty(), state.hasMore, state.isLoadingMore, state.isLoading, state.error) {
        if (state.items.isEmpty() && state.hasMore && !state.isLoading && !state.isLoadingMore && !state.isRefreshing && state.error == null) {
            viewModel.loadMore()
        }
    }
    PersonalGrid(
        title = stringResource(CommonR.string.personal_history_watchHistoryTitle),
        surfaceKey = "personal-history",
        icon = Icons.Filled.History,
        emptyMessage = stringResource(CommonR.string.personal_history_emptyYet),
        state = state,
        controls = null,
        onItemClick = onItemClick,
        onLoadMore = viewModel::loadMore,
        onRetry = viewModel::retry,
        onInitialContentFocus = onInitialContentFocus,
    )
}

/**
 * Binds a list's sort/filter holder to the shared list ViewModel that fetches
 * under it. The holder is keyed by source, so the standalone page and the For
 * You inline variant of the same list share one selection, and leaving and
 * returning within the session keeps it.
 *
 * It is resolved against the ACTIVITY's ViewModel store rather than the current
 * owner: inside the nav host the current owner is the destination's back stack
 * entry, so the inline For You surface and the standalone Favorites/Watchlist
 * destination have different stores and the key alone would hand each its own
 * holder — a sort chosen on one would not reach the other (Codex). The activity
 * is the nearest store both entries share.
 */
@Composable
private fun rememberPersonalListControls(
    source: String,
    listViewModel: PersonalListViewModel,
    mediaType: String? = null,
): TvPersonalListControlsViewModel {
    val sharedOwner = LocalActivity.current as? ViewModelStoreOwner
        ?: LocalViewModelStoreOwner.current
        ?: error("No ViewModelStoreOwner for personal list controls")
    val controls: TvPersonalListControlsViewModel = koinViewModel(
        viewModelStoreOwner = sharedOwner,
        key = "personal-controls-$source",
        parameters = { parametersOf(source) },
    )
    val controlsState by controls.uiState.collectAsState()
    // applyQuery no-ops on an unchanged query, so this is safe to re-run on
    // recomposition and on re-entry to the composition.
    LaunchedEffect(controlsState.query, mediaType) {
        listViewModel.applyQuery(controlsState.query.copy(mediaType = mediaType))
    }
    return controls
}

/**
 * Re-pull a personal list when the screen returns to the foreground. TV has no
 * pull-to-refresh, and these lists load once in `init` and never re-fetch on
 * their own. Card long-press toggles (favorite/watchlist/watched) write only to
 * per-card optimistic state, so an item removed here — or on any other surface —
 * would otherwise linger as a ghost entry until this back-stack entry is popped.
 * ON_RESUME re-fetch is the least-invasive self-heal (mirrors the other TV
 * screens). Gating on [PersonalListViewModel.hasLoadedOnce] (VM-scoped, not
 * composition-scoped) keeps the first-entry replay suppressed naturally: the
 * `init` load's isLoading=true covers the very first resume, and re-entering
 * the composition can't reset the gate the way a remembered flag did.
 */
@Composable
private fun PersonalListResumeRefresh(
    uiState: kotlinx.coroutines.flow.StateFlow<PersonalListUiState>,
    hasLoadedOnce: () -> Boolean,
    onRefresh: () -> Unit,
) {
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                val current = uiState.value
                if (hasLoadedOnce() && !current.isLoading && !current.isRefreshing) {
                    onRefresh()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun PersonalGrid(
    title: String,
    icon: ImageVector,
    emptyMessage: String,
    surfaceKey: String,
    state: PersonalListUiState,
    controls: TvPersonalListControlsViewModel?,
    onItemClick: (contentId: String) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onInitialContentFocus: () -> Unit,
) {
    val startPadding = tvPageStartPadding()
    val gridState = rememberLazyGridState()
    val restoreItemFocusRequester = remember { FocusRequester() }
    var openPanel by remember { mutableStateOf<TvPersonalPanel?>(null) }
    var focusedItem by remember(surfaceKey) { mutableStateOf<org.siloserver.silo.model.catalog.BrowseItem?>(null) }
    LaunchedEffect(state.items) {
        if (focusedItem == null || state.items.none { it.contentId == focusedItem?.contentId }) {
            focusedItem = state.items.firstOrNull()
        }
    }

    val restoration = rememberTvFlatReturnRestoration(
        itemIds = state.items.map { it.contentId },
        hasMore = state.hasMore,
        isLoadingMore = state.isLoadingMore,
        // These lists refresh on every resume — exactly when a viewer comes
        // back from a detail page — and a refresh REPLACES the items with page
        // one rather than appending. Folding it into isLoadingMore was not
        // enough: a stale multi-page list still contains the target, so it
        // resolves before that flag is ever consulted. isLoading covers the
        // same shape for a sort/filter change, which reorders in place: the
        // outgoing list still contains the target at a position the incoming
        // one will not agree with.
        isReplacingContent = state.isRefreshing || state.isLoading,
        errorMessage = state.error?.text(),
        surfaceKey = surfaceKey,
        onLoadMore = onLoadMore,
        // All personal lists (Watch History, Watchlist, Favorites) share an
        // identical fixed-height header slot (controls or chronological log bar)
        // ahead of the cards so thumbnails always start at the exact same Y.
        scrollToItem = { itemIndex ->
            gridState.scrollToItem(itemIndex + 1)
        },
        requestFocus = restoreItemFocusRequester::requestFocus,
        onRestored = onInitialContentFocus,
    )

    val isHistory = controls == null
    var historyFilter by rememberSaveable(surfaceKey) { mutableStateOf("ALL") }
    fun isHistoryItemCompleted(item: BrowseItem): Boolean =
        state.historyWatches[item.contentId]?.completed == true || item.userState?.played == true

    fun isHistoryItemInProgress(item: BrowseItem): Boolean {
        if (isHistoryItemCompleted(item)) return false
        val watch = state.historyWatches[item.contentId]
        return (watch != null && watch.durationSeconds > 0.0) || (item.positionSeconds ?: 0.0) > 0.0
    }

    val filteredItems = remember(state.items, state.historyWatches, isHistory, historyFilter) {
        if (!isHistory) state.items
        else when (historyFilter) {
            "COMPLETED" -> state.items.filter(::isHistoryItemCompleted)
            "IN_PROGRESS" -> state.items.filter(::isHistoryItemInProgress)
            else -> state.items
        }
    }
    val completedCount = remember(state.items, state.historyWatches) {
        state.items.count(::isHistoryItemCompleted)
    }
    val inProgressCount = remember(state.items, state.historyWatches) {
        state.items.count(::isHistoryItemInProgress)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
    Column(
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier.padding(
                start = startPadding,
                end = Spacing.safeArea,
                top = TvPageBreadcrumbTopInset,
                bottom = Spacing.xs,
            ),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            TvPageBreadcrumb(
                text = if (isHistory) {
                    "PROFILE  ·  WATCH HISTORY"
                } else {
                    "FOR YOU  ·  ${title.uppercase()}"
                },
            )
            Row(
                modifier = Modifier.fillMaxWidth().height(36.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    if (!isHistory) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = Color(0xFFE5D1B0),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.displaySmall,
                        color = Color(0xFFF6F1E7),
                    )
                }
                if (isHistory && state.items.isNotEmpty()) {
                    val totalLabel = state.total ?: state.items.size
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = totalLabel.toString(),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF6F1E7),
                            )
                            Text(
                                text = "Logged",
                                fontSize = 11.sp,
                                color = Color(0xFFF5F2EC).copy(alpha = 0.62f),
                            )
                        }
                        Text(text = "·", fontSize = 11.sp, color = Color(0xFFF6F1E7).copy(alpha = 0.24f))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(modifier = Modifier.size(5.5.dp).clip(CircleShape).background(Color(0xFF4ADE80)))
                            Text(
                                text = completedCount.toString(),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF6F1E7),
                            )
                            Text(
                                text = "Finished",
                                fontSize = 11.sp,
                                color = Color(0xFFF5F2EC).copy(alpha = 0.62f),
                            )
                        }
                        Text(text = "·", fontSize = 11.sp, color = Color(0xFFF6F1E7).copy(alpha = 0.24f))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(modifier = Modifier.size(5.5.dp).clip(CircleShape).background(Color(0xFFE5D1B0)))
                            Text(
                                text = inProgressCount.toString(),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF6F1E7),
                            )
                            Text(
                                text = "In Progress",
                                fontSize = 11.sp,
                                color = Color(0xFFF5F2EC).copy(alpha = 0.62f),
                            )
                        }
                    }
                }
            }
        }

        val historyWholeSurfaceState = controls == null && state.items.isEmpty()
        when {
            historyWholeSurfaceState && state.isLoading -> TvLoadingScreen()
            historyWholeSurfaceState && state.error != null -> TvErrorScreen(
                message = state.error?.text().orEmpty(),
                onRetry = onRetry,
            )
            historyWholeSurfaceState -> EmptyState(message = emptyMessage, icon = icon)
            isHistory -> {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(tvPresetGridColumns(4)),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(
                        start = startPadding,
                        end = Spacing.safeArea,
                        top = Spacing.xs,
                        bottom = 56.dp,
                    ),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "history-filter-bar") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                                ) {
                                    listOf(
                                        Triple("ALL", "All", state.items.size),
                                        Triple("COMPLETED", "Completed", completedCount),
                                        Triple("IN_PROGRESS", "In Progress", inProgressCount),
                                    ).forEach { (key, label, cnt) ->
                                        HistoryUnderlineTab(
                                            label = label,
                                            count = cnt,
                                            selected = historyFilter == key,
                                            onClick = { historyFilter = key },
                                        )
                                    }
                                }
                                Text(
                                    text = "${filteredItems.size} ${if (filteredItems.size == 1) "ENTRY" else "ENTRIES"}  ·  MOST RECENT FIRST",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.5.sp,
                                    letterSpacing = 0.8.sp,
                                    color = Color(0xFFF5F2EC).copy(alpha = 0.46f),
                                    maxLines = 1,
                                    modifier = Modifier.padding(bottom = 8.dp),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(Color(0xFFF6F1E7).copy(alpha = 0.11f)),
                            )
                        }
                    }
                    itemsIndexed(filteredItems, key = { _, item -> item.contentId }) { index, item ->
                        if (hasMoreHistoryItem(index, filteredItems.size, state.hasMore, state.isLoadingMore)) {
                            LaunchedEffect(filteredItems.size) { onLoadMore() }
                        }
                        HistoryLandscapeCard(
                            item = item,
                            focusRequester = restoreItemFocusRequester.takeIf { index == restoration.requesterItemIndex },
                            onFocused = { focused ->
                                if (focused) {
                                    focusedItem = item
                                    restoration.onItemFocused(item.contentId, index)
                                } else {
                                    restoration.onItemFocusLost(item.contentId)
                                }
                            },
                            onClick = {
                                restoration.onItemClicked(item.contentId, index)
                                onItemClick(item.contentId)
                            },
                        )
                    }
                }
            }
            else -> {
                val controlsState = controls?.uiState?.collectAsState()?.value
                TvCatalogGrid(
                    items = if (state.error != null) emptyList() else state.items,
                    isLoading = state.isLoading || state.isLoadingMore || state.isRefreshing,
                    hasMore = state.hasMore,
                    onItemClick = { contentId ->
                        restoration.onItemClicked(
                            itemId = contentId,
                            index = state.items.indexOfFirst { it.contentId == contentId },
                        )
                        onItemClick(contentId)
                    },
                    onLoadMore = onLoadMore,
                    contentPadding = tvPageContentPadding(top = Spacing.lg, bottom = 56.dp),
                    horizontalSpacing = 12.dp,
                    verticalSpacing = 14.dp,
                    fixedColumnCount = tvPresetGridColumns(6),
                    gridState = gridState,
                    restoreItemIndex = restoration.requesterItemIndex,
                    restoreItemFocusRequester = restoreItemFocusRequester,
                    onRestoreRequesterAttached = restoration::onRequesterAttached,
                    onItemFocusedAtIndex = { item, index, focused ->
                        if (focused) {
                            focusedItem = item
                            restoration.onItemFocused(item.contentId, index)
                        } else {
                            restoration.onItemFocusLost(item.contentId)
                        }
                    },
                    header = {
                        if (controlsState != null) {
                            PersonalControlHeader(
                                controlsState = controlsState,
                                total = state.total,
                                isLoading = state.isLoading,
                                onSort = { openPanel = TvPersonalPanel.Sort },
                                onFilter = { openPanel = TvPersonalPanel.Filter },
                                onClearFilters = { controls.clearFilters() },
                            )
                        }
                    },
                    emptyState = {
                        val error = state.error
                        if (error != null) {
                            TvErrorScreen(message = error.text(), onRetry = onRetry)
                        } else {
                            EmptyState(
                                message = if (controlsState?.facetSelection?.hasActiveFilters == true) {
                                    stringResource(CommonR.string.personal_noMatchesBody)
                                } else {
                                    emptyMessage
                                },
                                icon = icon,
                            )
                        }
                    },
                )
            }
        }
    }

    focusedItem?.takeIf { state.items.isNotEmpty() }?.let { item ->
        PersonalLiveInfoBar(
            item = item,
            isHistory = isHistory,
            horizontalPadding = startPadding,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
    }

    PersonalControlPanels(
        controls = controls,
        openPanel = openPanel,
        onClose = { openPanel = null },
    )
}

@Composable
private fun HistoryUnderlineTab(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val active = selected || focused
    Column(
        modifier = Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick,
        ),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                color = if (active) Color(0xFFF6F1E7) else Color(0xFFF5F2EC).copy(alpha = 0.48f),
                maxLines = 1,
            )
            Text(
                text = count.toString(),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (active) Color(0xFFE5D1B0) else Color(0xFFF5F2EC).copy(alpha = 0.36f),
                maxLines = 1,
            )
        }
        Box(
            modifier = Modifier
                .width(if (active) 32.dp else 0.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (focused) Color(0xFFF6F1E7) else Color(0xFFE5D1B0)),
        )
    }
}

@Composable
private fun PersonalLiveInfoBar(
    item: org.siloserver.silo.model.catalog.BrowseItem,
    isHistory: Boolean,
    horizontalPadding: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    val played = item.userState?.played == true
    val pos = item.positionSeconds ?: 0.0
    val durSec = item.durationSeconds?.takeIf { it > 0.0 } ?: ((item.runtime ?: 0) * 60.0)
    val pct = if (!played && pos > 0.0 && durSec > 0.0) {
        ((pos / durSec) * 100.0).toInt().coerceIn(1, 99)
    } else {
        null
    }
    val meta = remember(item) {
        buildList {
            add(item.type.uppercase())
            if (item.year > 0) add(item.year.toString())
            item.runtime?.takeIf { it > 0 }?.let { mins ->
                add(if (mins >= 60) "${mins / 60}H ${mins % 60}M" else "${mins}M")
            }
        }.joinToString(" · ")
    }
    val trailing = remember(item, isHistory, played, pct) {
        if (isHistory) {
            when {
                played -> "FINISHED"
                pct != null -> "IN PROGRESS · $pct%"
                else -> ""
            }
        } else {
            buildList {
                item.ratingImdb?.takeIf { it > 0.0 }?.let { add("★ ${String.format(java.util.Locale.US, "%.1f", it)} IMDB") }
                item.ratingRtCritic?.takeIf { it > 0 }?.let { add("$it% RT") }
            }.joinToString(" · ")
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xF012100E)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color(0xFFF6F1E7).copy(alpha = 0.10f)),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .padding(horizontal = horizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(15.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFFE5D1B0)),
            )
            Text(
                text = item.title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF6F1E7),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.5.sp,
                    letterSpacing = 0.8.sp,
                    color = Color(0xFFF5F2EC).copy(alpha = 0.68f),
                    maxLines = 1,
                )
            }
            val overview = item.overview?.trim().orEmpty()
            if (overview.isNotEmpty()) {
                Text(
                    text = overview,
                    fontSize = 11.sp,
                    color = Color(0xFFF5F2EC).copy(alpha = 0.48f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
            if (trailing.isNotEmpty()) {
                Text(
                    text = trailing,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = if (isHistory && played) Color(0xFF4ADE80) else Color(0xFFE5D1B0),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PersonalFocusedTelemetryStrip(
    item: org.siloserver.silo.model.catalog.BrowseItem,
) {
    val shape = RoundedCornerShape(999.dp)
    val meta = buildList {
        if (item.year > 0) add(item.year.toString())
        add(item.type.uppercase())
        item.runtime?.takeIf { it > 0 }?.let { mins ->
            add(if (mins >= 60) "${mins / 60}H ${mins % 60}M" else "${mins}M")
        }
    }.joinToString(" · ")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .clip(shape)
            .background(Color(0xD1141210))
            .border(1.dp, Color(0xFFF6F1E7).copy(alpha = 0.12f), shape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = item.title,
            color = Color(0xFFF6F1E7),
            fontWeight = FontWeight.Bold,
            fontSize = 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (meta.isNotEmpty()) {
            Text(
                text = meta,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                letterSpacing = 0.8.sp,
                color = Color(0xFFF5F2EC).copy(alpha = 0.54f),
                maxLines = 1,
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        item.ratingImdb?.takeIf { it > 0.0 }?.let { imdb ->
            Text(
                text = "★ ${String.format(java.util.Locale.US, "%.1f", imdb)} IMDB",
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFE5D1B0),
                maxLines = 1,
            )
        }
        item.ratingRtCritic?.takeIf { it > 0 }?.let { rt ->
            Text(
                text = "$rt% RT",
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFF5F2EC).copy(alpha = 0.72f),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PersonalInlineGrid(
    state: PersonalListUiState,
    controls: TvPersonalListControlsViewModel,
    emptyMessage: String,
    emptyIcon: ImageVector,
    onItemClick: (contentId: String) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    firstItemFocusRequester: FocusRequester? = null,
    favoriteMediaKind: TvFavoriteMediaKind? = null,
    onFavoriteMediaKindSelected: ((TvFavoriteMediaKind) -> Unit)? = null,
) {
    val controlsState by controls.uiState.collectAsState()
    var openPanel by remember { mutableStateOf<TvPersonalPanel?>(null) }
    var focusedInlineItem by remember { mutableStateOf<org.siloserver.silo.model.catalog.BrowseItem?>(null) }
    LaunchedEffect(state.items) {
        if (focusedInlineItem == null || state.items.none { it.contentId == focusedInlineItem?.contentId }) {
            focusedInlineItem = state.items.firstOrNull()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val listIsEmpty = state.items.isEmpty() && !state.isLoading && !state.isRefreshing
        TvCatalogGrid(
            items = if (state.error != null) emptyList() else state.items,
            isLoading = state.isLoading || state.isLoadingMore || state.isRefreshing,
            hasMore = state.hasMore,
            onItemClick = onItemClick,
            onLoadMore = onLoadMore,
            contentPadding = PaddingValues(
                start = org.siloserver.silo.tv.ui.theme.TvSkyline.safeAreaX,
                end = Spacing.safeArea,
                top = Spacing.md,
                bottom = Spacing.xl,
            ),
            horizontalSpacing = 12.dp,
            verticalSpacing = 14.dp,
            fixedColumnCount = tvPresetGridColumns(6),
            firstItemFocusRequester = firstItemFocusRequester.takeIf { !listIsEmpty },
            onItemFocusedAtIndex = { item, _, focused ->
                if (focused) focusedInlineItem = item
            },
            header = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (favoriteMediaKind != null && onFavoriteMediaKindSelected != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TvFavoriteMediaKind.entries.forEach { kind ->
                                TvFilterChip(
                                    text = stringResource(kind.label),
                                    selected = kind == favoriteMediaKind,
                                    onClick = { onFavoriteMediaKindSelected(kind) },
                                    contentPadding = PaddingValues(
                                        horizontal = 16.dp,
                                        vertical = 7.dp,
                                    ),
                                )
                            }
                        }
                    }
                    PersonalControlHeader(
                        controlsState = controlsState,
                        total = state.total,
                        isLoading = state.isLoading,
                        onSort = { openPanel = TvPersonalPanel.Sort },
                        onFilter = { openPanel = TvPersonalPanel.Filter },
                        onClearFilters = controls::clearFilters,
                        sortPillFocusRequester = firstItemFocusRequester.takeIf { listIsEmpty },
                    )
                    focusedInlineItem?.let { item ->
                        PersonalFocusedTelemetryStrip(item = item)
                    }
                }
            },
            emptyState = {
                // Inside the grid, not over it: the pills have to stay
                // reachable so a rejected filter can be changed (Codex).
                val error = state.error
                if (error != null) {
                    TvErrorScreen(message = error.text(), onRetry = onRetry)
                } else {
                    EmptyState(
                        message = if (controlsState.facetSelection.hasActiveFilters) {
                            stringResource(CommonR.string.personal_noMatchesBody)
                        } else {
                            emptyMessage
                        },
                        icon = emptyIcon,
                    )
                }
            },
        )
    }

    PersonalControlPanels(
        controls = controls,
        openPanel = openPanel,
        onClose = { openPanel = null },
    )
}

/** Sort/Filter pills on the left, item count on the right — the grid's header row. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun PersonalControlHeader(
    controlsState: TvPersonalListControlsViewModel.UiState,
    total: Int?,
    isLoading: Boolean,
    onSort: () -> Unit,
    onFilter: () -> Unit,
    onClearFilters: () -> Unit,
    sortPillFocusRequester: FocusRequester? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val sortOption = controlsState.sortOption
        TvBrowseControlRow(
            sortLabel = sortOption.label,
            sortDirection = sortOption.directionLabel(controlsState.order),
            filterCount = controlsState.facetSelection.activeFacetCount,
            onSort = onSort,
            onFilter = onFilter,
            onClearFilters = onClearFilters,
            sortPillFocusRequester = sortPillFocusRequester,
        )
        Spacer(modifier = Modifier.weight(1f))
        // Hidden until a page has landed, so the count never contradicts a
        // list that is still being replaced.
        if (!isLoading && total != null && total > 0) {
            Text(
                text = pluralStringResource(CommonR.plurals.personal_count, total, total),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
            )
        }
    }
}

@Composable
private fun PersonalControlPanels(
    controls: TvPersonalListControlsViewModel?,
    openPanel: TvPersonalPanel?,
    onClose: () -> Unit,
) {
    if (controls == null) return
    val controlsState by controls.uiState.collectAsState()
    when (openPanel) {
        TvPersonalPanel.Sort -> TvBrowseSortPanel(
            options = TvLibrarySortOption.availableForPersonalList(
                shownRatingSources = org.siloserver.silo.tv.ui.screens.library.rememberShownRatingSources(),
                current = controlsState.sort,
            ),
            currentSort = controlsState.sort,
            order = controlsState.order,
            onSelect = { option ->
                controls.onSortSelected(option)
                onClose()
            },
            onClose = onClose,
        )
        TvPersonalPanel.Filter -> TvBrowseFilterPanel(
            libraryType = PersonalListFacetType,
            facetOptions = controlsState.facetOptions,
            initial = controlsState.facetSelection,
            onApply = controls::onFacetSelectionApplied,
            onClose = onClose,
        )
        null -> Unit
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun EmptyState(
    message: String,
    icon: ImageVector,
) {
    // No focusable claimant here any more: the controlled lists park the For
    // You focus claim on the Sort pill instead, which is a real control rather
    // than an invisible focus sink over a message.
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(48.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun hasMoreHistoryItem(
    index: Int,
    size: Int,
    hasMore: Boolean,
    isLoadingMore: Boolean,
): Boolean = hasMore && !isLoadingMore && size > 0 && index >= size - 6

@Composable
private fun HistoryLandscapeCard(
    item: org.siloserver.silo.model.catalog.BrowseItem,
    focusRequester: FocusRequester?,
    onFocused: (Boolean) -> Unit,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    LaunchedEffect(isFocused) { onFocused(isFocused) }

    val played = item.userState?.played == true
    val pos = item.positionSeconds ?: 0.0
    val durSec = item.durationSeconds?.takeIf { it > 0.0 } ?: ((item.runtime ?: 0) * 60.0)
    val progress = when {
        played -> 1f
        pos > 0.0 && durSec > 0.0 -> (pos / durSec).toFloat().coerceIn(0.05f, 0.99f)
        else -> 0f
    }
    val statusWord = when {
        played -> "Finished"
        progress > 0f -> "${(progress * 100).toInt()}%"
        else -> null
    }
    val typeCode = remember(item) {
        val s = item.seasonNumber
        val e = item.episodeNumber
        when {
            s != null && e != null && e > 0 -> "S${s}:E${e}"
            else -> item.type.uppercase()
        }
    }
    val metaLine = remember(item, statusWord) {
        buildList {
            statusWord?.let { add(it) }
            item.runtime?.takeIf { it > 0 }?.let { mins ->
                add(if (mins >= 60) "${mins / 60}h ${mins % 60}m" else "${mins}m")
            }
            item.ratingImdb?.takeIf { it > 0.0 }?.let { add("★ ${String.format(java.util.Locale.US, "%.1f", it)}") }
        }.joinToString(" · ")
    }
    val cardShape = RoundedCornerShape(10.dp)
    val artUrl = item.backdropUrl ?: item.seriesBackdropUrl ?: item.posterUrl

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        // Sticker-Free 16:9 Cinema Frame (zero overlays stamped on top of video art!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(cardShape)
                .background(Color(0xFF1A1714))
                .border(
                    width = if (isFocused) 2.dp else 1.dp,
                    color = if (isFocused) Color(0xFFF6F1E7) else Color(0xFFF6F1E7).copy(alpha = 0.13f),
                    shape = cardShape,
                ),
        ) {
            ThumbhashImage(
                url = artUrl,
                thumbhash = item.backdropThumbhash ?: item.posterThumbhash,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                defaultArtwork = DefaultArtworkKind.forItemType(item.type),
                modifier = Modifier.fillMaxSize(),
            )
            if (!played && progress > 0f) {
                WatchProgressBar(
                    fraction = progress,
                    height = 3.dp,
                )
            }
        }

        // Clean 2-Line Caption Below Frame
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = typeCode,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.5.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFE5D1B0),
                maxLines = 1,
            )
            Text(
                text = item.title,
                fontSize = 11.5.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isFocused) Color(0xFFF6F1E7) else Color(0xFFF5F2EC).copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (metaLine.isNotEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (played || progress > 0f) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (played) Color(0xFF4ADE80) else Color(0xFFE5D1B0)),
                    )
                }
                Text(
                    text = metaLine,
                    fontSize = 9.5.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFF5F2EC).copy(alpha = 0.48f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
