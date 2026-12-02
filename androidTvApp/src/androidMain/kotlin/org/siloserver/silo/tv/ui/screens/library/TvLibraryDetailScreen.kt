package org.siloserver.silo.tv.ui.screens.library

import org.siloserver.silo.viewmodel.DetailSeeds
import org.siloserver.silo.common.i18n.LocaleFormat
import org.siloserver.silo.common.i18n.text
import org.siloserver.silo.model.catalog.BrowseItem
import org.siloserver.silo.model.catalog.CatalogBoxSet
import org.siloserver.silo.model.catalog.boxSetFilmCount
import org.siloserver.silo.model.catalog.cardCaption
import org.siloserver.silo.model.catalog.watchedFraction
import org.siloserver.silo.model.section.ResolvedSection
import org.siloserver.silo.model.section.SectionCollectionCard
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import org.siloserver.silo.tv.ui.focus.rememberTvFlatReturnRestoration
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.annotation.StringRes
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.siloserver.silo.common.R as CommonR
import org.siloserver.silo.common.i18n.stringResourceWithNames
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.siloserver.silo.tv.ui.focus.requestFocusUntilObserved
import org.siloserver.silo.tv.ui.focus.TvObservedFocusResult
import org.siloserver.silo.tv.ui.focus.TvContentInitialFocusMaxAttempts
import androidx.tv.material3.Card
import androidx.tv.material3.Button
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import org.siloserver.silo.common.ui.components.ThumbhashImage
import org.siloserver.silo.model.catalog.AudiobookGroup
import org.siloserver.silo.tv.ui.components.TvAlphabetRail
import org.siloserver.silo.tv.ui.components.TvCardWidth
import org.siloserver.silo.tv.ui.components.TvCatalogEmptyState
import org.siloserver.silo.tv.ui.components.TvCollectionCard
import org.siloserver.silo.tv.ui.components.TvErrorScreen
import org.siloserver.silo.tv.ui.components.TvFilterChip
import org.siloserver.silo.tv.ui.components.TvMediaCard
import org.siloserver.silo.tv.ui.components.TvSkylineSectionFeed
import org.siloserver.silo.tv.ui.components.isTvProgressRow
import org.siloserver.silo.tv.ui.shell.TvTopMenuLayout
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.Spacing
import org.siloserver.silo.tv.ui.theme.TvSkyline
import org.siloserver.silo.tv.ui.theme.SubtleSurface
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.siloserver.silo.tv.ui.theme.rememberTvGridBringIntoViewSpec
import org.siloserver.silo.tv.ui.theme.siloCardDefaults
import org.siloserver.silo.tv.ui.theme.tvPresetGridColumns
import org.siloserver.silo.tv.ui.components.TvSectionHeader
import androidx.compose.foundation.layout.offset
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.siloserver.silo.common.ui.OnViewerAccessChanged
import org.siloserver.silo.network.AccessChangeSignals

/**
 * Android TV library detail surface, with tvOS as the master.
 *
 * The top-bar cascade owns library switching and section selection. This body
 * only renders the committed sub-destination: Recommended uses the same
 * Skyline feed as Home, Collections renders grouped collection cards, and
 * Browse renders the catalog grid plus the right-edge A-Z rail. There is no
 * in-page library title, switcher pill, or tab slider.
 */
@Composable
fun TvLibraryDetailScreen(
    libraryId: Int,
    libraryTitle: String,
    libraryType: String,
    mediaScope: String? = null,
    onItemClick: (contentId: String) -> Unit,
    onCollectionClick: (collectionId: String, title: String, isUserCollection: Boolean) -> Unit,
    onBoxSetClick: (CatalogBoxSet) -> Unit = {},
    /** Opens a Recommended row's full page from its "Explore all" card. */
    onExploreSection: ((ResolvedSection) -> Unit)? = null,
    onInitialContentFocus: () -> Unit = {},
    // When the screen is opened from the Skyline cascade with a committed
    // section pill, this drives the initial tab (Recommended / Library /
    // Collections). Null leaves the ViewModel's default (Recommended) and any
    // user-driven tab changes alone.
    initialSection: TvLibraryTab? = null,
    // Monotonic nonce bumped by the host on every cascade commit, so the
    // section-apply effect below re-runs when the SAME pill is committed
    // again rather than being keyed on the section value alone.
    sectionRequestNonce: Int = 0,
    onContentUpFallbackChanged: ((((Boolean) -> Boolean)?) -> Unit)? = null,
    // Plays the first pick of a shuffle started from the Library tab.
    onShuffleStarted: (org.siloserver.silo.model.shuffle.Shuffle) -> Unit = {},
    onPlayItem: ((contentId: String, type: String?, resumePositionSeconds: Double?) -> Unit)? = null,
    viewModel: TvLibraryDetailViewModel = koinViewModel(
        key = "library-$libraryId-${mediaScope.orEmpty()}",
        parameters = { parametersOf(libraryId, libraryTitle, libraryType, mediaScope) },
    ),
) {
    val state by viewModel.uiState.collectAsState()
    val shuffleLauncher = org.siloserver.silo.common.ui.rememberShuffleLauncher(
        org.koin.compose.koinInject(),
        onShuffleStarted,
    )
    // Movie, TV, and mixed libraries shuffle when the server offers it. A
    // Movies- or Series-scoped view of a mixed library does not: a shuffle
    // request carries no media type, so it would draw from both.
    val onShuffleLibrary = if (
        mediaScope == null &&
        org.siloserver.silo.model.shuffle.isShuffleLibraryType(libraryType) &&
        shuffleLauncher.supports(org.siloserver.silo.model.shuffle.ShuffleScopeKind.LIBRARY)
    ) {
        { shuffleLauncher.start(org.siloserver.silo.model.shuffle.ShuffleScopeKind.LIBRARY, libraryId.toString()) }
    } else {
        null
    }
    OnViewerAccessChanged(koinInject<AccessChangeSignals>(), viewModel.accessChanges) { viewModel.refreshAfterAccessChange() }

    // Apply the committed cascade section on entry / whenever the commit
    // changes it. Keyed on sectionRequestNonce (bumped on every commit) AND the
    // section value, so a non-commit recomposition leaves manual in-screen tab
    // moves untouched. This fires again on every re-entry — backing out of item
    // detail returns to a surviving ViewModel — so onTabSelected treats the
    // already-active section as a no-op and keeps the viewer's sort/filters.
    LaunchedEffect(sectionRequestNonce, initialSection) {
        initialSection?.let(viewModel::onTabSelected)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        when (state.selectedTab) {
            TvLibraryTab.Recommended -> RecommendedTab(
                surfaceKey = "library-$libraryId-${mediaScope.orEmpty()}",
                state = state,
                onItemClick = onItemClick,
                onPlayItem = onPlayItem,
                onRetry = viewModel::retryRecommended,
                onInitialContentFocus = onInitialContentFocus,
                focusRequest = sectionRequestNonce,
                onContentUpFallbackChanged = onContentUpFallbackChanged,
                onExploreSection = onExploreSection,
                onCollectionClick = { card ->
                    onCollectionClick(card.id, card.title, card.isUserCollection)
                },
            )
            // Browse is the tvOS `TVLibraryGridView` embed: Sort/Filter
            // control row over the grid, with the A–Z rail always on.
            TvLibraryTab.Browse -> LibraryTab(
                state = state,
                onItemClick = onItemClick,
                onJumpToLetter = viewModel::onJumpToAlphabetLetter,
                onBrowseItemFocused = viewModel::onBrowseItemFocused,
                onGenreChanged = viewModel::onGenreChanged,
                onLoadMore = viewModel::loadMoreBrowse,
                onRetry = viewModel::retryBrowse,
                onInitialContentFocus = onInitialContentFocus,
                showAlphabetRail = true,
                showBrowseControls = true,
                onSortKeySelected = viewModel::onSortKeySelected,
                onFacetSelectionApplied = viewModel::onFacetSelectionApplied,
                onPreserveFiltersChanged = viewModel::onPreserveFiltersChanged,
                onShowPosterLabelsChanged = viewModel::onShowPosterLabelsChanged,
                onContentUpFallbackChanged = onContentUpFallbackChanged,
                onShuffle = onShuffleLibrary,
            )
            TvLibraryTab.Genres -> LibraryTab(
                state = state,
                onItemClick = onItemClick,
                onJumpToLetter = viewModel::onJumpToAlphabetLetter,
                onBrowseItemFocused = viewModel::onBrowseItemFocused,
                onGenreChanged = viewModel::onGenreChanged,
                onLoadMore = viewModel::loadMoreBrowse,
                onRetry = viewModel::retryBrowse,
                onInitialContentFocus = onInitialContentFocus,
                showGenreChips = true,
            )
            TvLibraryTab.Alphabet -> LibraryTab(
                state = state,
                onItemClick = onItemClick,
                onJumpToLetter = viewModel::onJumpToAlphabetLetter,
                onBrowseItemFocused = viewModel::onBrowseItemFocused,
                onGenreChanged = viewModel::onGenreChanged,
                onLoadMore = viewModel::loadMoreBrowse,
                onRetry = viewModel::retryBrowse,
                onInitialContentFocus = onInitialContentFocus,
                showAlphabetRail = true,
                onContentUpFallbackChanged = onContentUpFallbackChanged,
            )
            TvLibraryTab.RecentlyAdded,
            TvLibraryTab.Premieres,
            TvLibraryTab.TopRated -> LibraryTab(
                state = state,
                onItemClick = onItemClick,
                onJumpToLetter = viewModel::onJumpToAlphabetLetter,
                onBrowseItemFocused = viewModel::onBrowseItemFocused,
                onGenreChanged = viewModel::onGenreChanged,
                onLoadMore = viewModel::loadMoreBrowse,
                onRetry = viewModel::retryBrowse,
                onInitialContentFocus = onInitialContentFocus,
                showAlphabetRail = true,
                showBrowseControls = true,
                onSortKeySelected = viewModel::onSortKeySelected,
                onFacetSelectionApplied = viewModel::onFacetSelectionApplied,
                onPreserveFiltersChanged = viewModel::onPreserveFiltersChanged,
                onShowPosterLabelsChanged = viewModel::onShowPosterLabelsChanged,
                onContentUpFallbackChanged = onContentUpFallbackChanged,
                onShuffle = onShuffleLibrary,
            )
            TvLibraryTab.Authors -> {
                if (state.selectedAudiobookGroup == null) {
                    AudiobookGroupsTab(
                        state = state,
                        emptyMessage = CommonR.string.library_noAudiobookAuthors,
                        onGroupClick = viewModel::onAudiobookGroupSelected,
                        onLoadMore = viewModel::loadMoreAudiobookGroups,
                        onRetry = viewModel::retryAudiobookGroups,
                        onInitialContentFocus = onInitialContentFocus,
                    )
                } else {
                    LibraryTab(
                        state = state,
                        onItemClick = onItemClick,
                        onJumpToLetter = viewModel::onJumpToAlphabetLetter,
                        onBrowseItemFocused = viewModel::onBrowseItemFocused,
                        onGenreChanged = viewModel::onGenreChanged,
                        onLoadMore = viewModel::loadMoreBrowse,
                        onRetry = viewModel::retryBrowse,
                        onInitialContentFocus = onInitialContentFocus,
                        onClearAudiobookGroup = viewModel::onAudiobookGroupCleared,
                    )
                }
            }
            TvLibraryTab.Series -> {
                if (state.selectedAudiobookGroup == null) {
                    AudiobookGroupsTab(
                        state = state,
                        emptyMessage = CommonR.string.library_noAudiobookSeries,
                        onGroupClick = viewModel::onAudiobookGroupSelected,
                        onLoadMore = viewModel::loadMoreAudiobookGroups,
                        onRetry = viewModel::retryAudiobookGroups,
                        onInitialContentFocus = onInitialContentFocus,
                    )
                } else {
                    LibraryTab(
                        state = state,
                        onItemClick = onItemClick,
                        onJumpToLetter = viewModel::onJumpToAlphabetLetter,
                        onBrowseItemFocused = viewModel::onBrowseItemFocused,
                        onGenreChanged = viewModel::onGenreChanged,
                        onLoadMore = viewModel::loadMoreBrowse,
                        onRetry = viewModel::retryBrowse,
                        onInitialContentFocus = onInitialContentFocus,
                        onClearAudiobookGroup = viewModel::onAudiobookGroupCleared,
                    )
                }
            }
            TvLibraryTab.Collections -> CollectionsTab(
                state = state,
                onCollectionClick = onCollectionClick,
                onBoxSetClick = onBoxSetClick,
                onRetry = viewModel::retryCollections,
                onInitialContentFocus = onInitialContentFocus,
            )
        }
    }
}

// ============================================================================
// Tab content
// ============================================================================

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun RecommendedTab(
    /** Distinguishes this feed's saveable slots from other surfaces'. */
    surfaceKey: String,
    state: TvLibraryDetailViewModel.UiState,
    onItemClick: (String) -> Unit,
    onPlayItem: ((contentId: String, type: String?, resumePositionSeconds: Double?) -> Unit)? = null,
    onRetry: () -> Unit,
    onInitialContentFocus: () -> Unit,
    focusRequest: Int,
    onContentUpFallbackChanged: ((((Boolean) -> Boolean)?) -> Unit)?,
    onExploreSection: ((ResolvedSection) -> Unit)?,
    onCollectionClick: (SectionCollectionCard) -> Unit,
) {
    val rows = remember(state.sections) {
        state.sections.filter { (!it.featured || it.isCollectionRow) && it.hasCards }
    }

    when {
        state.recommendedLoading && state.sections.isEmpty() -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                InlineLoadingState()
            }
        }
        state.recommendedError != null && state.sections.isEmpty() -> {
            TvErrorScreen(
                message = state.recommendedError.text(),
                onRetry = onRetry,
                modifier = Modifier.padding(
                    start = TvSkyline.safeAreaX,
                    top = TvTopMenuLayout.contentTopInset,
                    end = Spacing.safeArea,
                ),
            )
        }
        rows.isEmpty() -> {
            TvCatalogEmptyState(
                message = stringResourceWithNames(CommonR.string.library_namedIsEmpty, state.title),
                modifier = Modifier.fillMaxSize(),
            )
        }
        else -> {
            Box {
                TvSkylineSectionFeed(
                    surfaceKey = surfaceKey,
                    sections = rows,
                    onItemClick = onItemClick,
                    showcaseFirstRow = true,
                    onShowcasePlay = { item ->
                        onPlayItem?.invoke(item.contentId, item.type, item.positionSeconds)
                            ?: onItemClick(item.contentId)
                    },
                    showProgressForSection = { section -> section.isTvProgressRow() },
                    focusRequest = focusRequest,
                    onInitialContentFocus = onInitialContentFocus,
                    onContentUpFallbackChanged = onContentUpFallbackChanged,
                    onExploreAllForSection = onExploreSection,
                    onCollectionClick = onCollectionClick,
                    // As the Collections grid: a Movies- or Series-scoped page
                    // would show the whole collection's count.
                    showCollectionCounts = state.mediaScope == null,
                    showBackdropImage = true,
                )
                state.recommendedError?.let { message ->
                    Row(
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                            .background(org.siloserver.silo.tv.ui.theme.OpsSurface)
                            .padding(horizontal = Spacing.safeArea, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(message.text(), modifier = Modifier.weight(1f))
                        Button(onClick = onRetry) { Text(stringResource(CommonR.string.common_retry)) }
                    }
                }
            }
        }
    }
}

/** Which browse overlay panel is open over the grid (tvOS `TVBrowsePanel`). */
private enum class TvBrowsePanel { Sort, Filter, Display }

/**
 * The LazyGrid position of the [itemIndex]th card.
 *
 * Headers occupy full-span slots ahead of the cards, so the grid's own index
 * runs ahead of the item index by however many are showing.
 */
internal fun libraryLazyGridIndex(itemIndex: Int, headerCount: Int): Int =
    itemIndex.coerceAtLeast(0) + headerCount.coerceAtLeast(0)

@Composable
private fun LibraryTab(
    state: TvLibraryDetailViewModel.UiState,
    onItemClick: (String) -> Unit,
    onJumpToLetter: (String?) -> Unit,
    onBrowseItemFocused: (Int) -> Unit,
    onGenreChanged: (String?) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onInitialContentFocus: () -> Unit,
    showAlphabetRail: Boolean = false,
    showGenreChips: Boolean = false,
    showBrowseControls: Boolean = false,
    onSortKeySelected: (TvLibrarySortOption) -> Unit = {},
    onFacetSelectionApplied: (TvCatalogFacetSelection) -> Unit = {},
    onPreserveFiltersChanged: ((Boolean) -> Unit)? = null,
    onShowPosterLabelsChanged: ((Boolean) -> Unit)? = null,
    /** Shell hook for overriding D-pad Up while the A–Z rail holds focus. */
    onContentUpFallbackChanged: ((((Boolean) -> Boolean)?) -> Unit)? = null,
    onClearAudiobookGroup: (() -> Unit)? = null,
    onShuffle: (() -> Unit)? = null,
) {
    val restoredGridItemFocusRequester = remember { FocusRequester() }
    val alphabetJumpFocusRequester = remember { FocusRequester() }
    val gridState = rememberLazyGridState()
    var openPanel by remember { mutableStateOf<TvBrowsePanel?>(null) }
    var pendingJumpItemIndex by remember { mutableStateOf<Int?>(null) }
    var lastFocusedGridIndex by remember { mutableStateOf(-1) }
    val gridHeaderCount = listOf(
        showBrowseControls,
        showGenreChips,
        state.selectedAudiobookGroup != null && onClearAudiobookGroup != null,
    ).count { it }

    // Scroll straight to the first item of the selected letter and hand D-pad
    // focus to that card without filtering out the rest of the catalog.
    LaunchedEffect(state.alphabetJumpTarget?.nonce) {
        val target = state.alphabetJumpTarget ?: return@LaunchedEffect
        val itemIndex = target.itemIndex
        if (itemIndex !in state.browseItems.indices) return@LaunchedEffect
        pendingJumpItemIndex = itemIndex
        gridState.scrollToItem(
            libraryLazyGridIndex(itemIndex = itemIndex, headerCount = gridHeaderCount),
        )
        withFrameNanos { }
        requestFocusUntilObserved(
            maxAttempts = TvContentInitialFocusMaxAttempts,
            awaitAttempt = { withFrameNanos { } },
            requestFocus = alphabetJumpFocusRequester::requestFocus,
            isFocused = { lastFocusedGridIndex == itemIndex },
        )
        pendingJumpItemIndex = null
    }

    val browseItemIds = remember(state.browseItems) { state.browseItems.map { it.contentId } }
    val restoration = rememberTvFlatReturnRestoration(
        itemIds = browseItemIds,
        hasMore = state.browseHasMore,
        isLoadingMore = state.browseLoadingMore,
        errorMessage = state.browseError?.text(),
        surfaceKey = state.selectedTab.name,
        onLoadMore = onLoadMore,
        // Headers occupy full-span slots ahead of the cards, so the grid's own
        // index runs ahead of the item index by however many are showing.
        scrollToItem = { itemIndex ->
            gridState.scrollToItem(
                libraryLazyGridIndex(itemIndex = itemIndex, headerCount = gridHeaderCount),
            )
        },
        requestFocus = restoredGridItemFocusRequester::requestFocus,
        onRestored = onInitialContentFocus,
    )

    if (state.browseError != null) {
        // The error replaces the Sort/Filter row, and Retry resends the same
        // query. A saved filter the server rejects would otherwise keep
        // Browse failing across restarts, so offer to clear it here; that
        // also overwrites the saved state.
        val canClearFilters = showBrowseControls && state.browseFilter.facetSelection.canReset
        TvErrorScreen(
            message = state.browseError.text(),
            onRetry = onRetry,
            secondaryActionLabel = stringResource(CommonR.string.library_clearFilters).takeIf { canClearFilters },
            onSecondaryAction = { onFacetSelectionApplied(TvCatalogFacetSelection()) }.takeIf { canClearFilters },
            modifier = Modifier.padding(
                start = TvSkyline.safeAreaX,
                top = TvTopMenuLayout.contentTopInset,
                end = Spacing.safeArea,
            ),
        )
        return
    }

    // Grid + right-edge alphabet rail (tvOS `TVLibraryGridView`): the rail
    // sits to the right of the grid and jumps the browse name-prefix filter.
    Row(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f)) {
            LibraryGrid(
                state = state,
                onItemClick = { contentId ->
                    restoration.onItemClicked(
                        itemId = contentId,
                        index = state.browseItems.indexOfFirst { it.contentId == contentId },
                    )
                    onItemClick(contentId)
                },
                onLoadMore = onLoadMore,
                gridState = gridState,
                restoredItemFocusRequester = restoredGridItemFocusRequester,
                restoredItemIndex = restoration.requesterItemIndex,
                alphabetJumpFocusRequester = alphabetJumpFocusRequester,
                alphabetJumpItemIndex = pendingJumpItemIndex,
                onRestoreRequesterAttached = restoration::onRequesterAttached,
                onItemFocused = { index, focused ->
                    if (focused) {
                        lastFocusedGridIndex = index
                        onBrowseItemFocused(index)
                    }
                    state.browseItems.getOrNull(index)?.let { item ->
                        if (focused) {
                            restoration.onItemFocused(item.contentId, index)
                        } else {
                            restoration.onItemFocusLost(item.contentId)
                        }
                    }
                },
                showGenreChips = showGenreChips,
                onGenreChanged = onGenreChanged,
                onClearAudiobookGroup = onClearAudiobookGroup,
                showBrowseControls = showBrowseControls,
                focusedItemProvider = { state.browseItems.getOrNull(lastFocusedGridIndex) ?: state.browseItems.firstOrNull() },
                onOpenSortPanel = { openPanel = TvBrowsePanel.Sort },
                onOpenFilterPanel = { openPanel = TvBrowsePanel.Filter },
                onOpenDisplayPanel = onShowPosterLabelsChanged?.let { { openPanel = TvBrowsePanel.Display } },
                onClearFilters = { onFacetSelectionApplied(TvCatalogFacetSelection()) },
                onToggleUnwatched = {
                    val cur = state.browseFilter.facetSelection
                    val nextStatus = if (cur.watchStatus == TvWatchStatusFilter.Unwatched) null else TvWatchStatusFilter.Unwatched
                    onFacetSelectionApplied(cur.copy(watchStatus = nextStatus))
                },
                onShuffle = onShuffle,
            )
        }
        // The A–Z jump rail only makes sense for title-sorted browsing (the
        // tvOS `showsAlphabetRail` contract); any other sort hides it so the
        // right edge stays plain up/down grid navigation.
        if (showAlphabetRail && state.browseFilter.sort == TvLibrarySortOption.Title.wireValue) {
            TvAlphabetRail(
                selected = state.activeAlphabetLetter,
                onSelect = onJumpToLetter,
                onUpFallbackChanged = onContentUpFallbackChanged,
                modifier = Modifier.padding(end = Spacing.md),
            )
        }
    }

    when (openPanel) {
        TvBrowsePanel.Sort -> TvBrowseSortPanel(
            options = TvLibrarySortOption.availableFor(
                libraryType = state.libraryType,
                mediaScope = state.mediaScope,
                shownRatingSources = rememberShownRatingSources(),
                current = state.browseFilter.sort,
            ),
            currentSort = state.browseFilter.sort,
            order = state.browseFilter.order,
            onSelect = { option ->
                onSortKeySelected(option)
                openPanel = null
            },
            onClose = { openPanel = null },
        )
        TvBrowsePanel.Filter -> TvBrowseFilterPanel(
            libraryType = state.libraryType,
            facetOptions = state.facetOptions,
            initial = state.browseFilter.facetSelection,
            onApply = onFacetSelectionApplied,
            onClose = { openPanel = null },
            preserve = onPreserveFiltersChanged?.let { TvBrowsePreserveToggle(state.preserveFilters, it) },
        )
        TvBrowsePanel.Display -> TvBrowseDisplayPanel(
            libraryTitle = state.title,
            showPosterLabels = state.showPosterLabels,
            onShowPosterLabelsChanged = { show -> onShowPosterLabelsChanged?.invoke(show) },
            preserveFilters = if (onPreserveFiltersChanged != null) state.preserveFilters else null,
            onPreserveFiltersChanged = onPreserveFiltersChanged,
            onClose = { openPanel = null },
        )
        null -> Unit
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
private fun LibraryGrid(
    state: TvLibraryDetailViewModel.UiState,
    onItemClick: (String) -> Unit,
    onLoadMore: () -> Unit,
    gridState: LazyGridState,
    restoredItemFocusRequester: FocusRequester,
    restoredItemIndex: Int?,
    alphabetJumpFocusRequester: FocusRequester,
    alphabetJumpItemIndex: Int?,
    onRestoreRequesterAttached: (String?) -> Unit,
    /**
     * Both edges. Gain alone makes the caller's record of what holds focus
     * sticky, and the restoration reads that record as CURRENT focus.
     */
    onItemFocused: (index: Int, focused: Boolean) -> Unit,
    showGenreChips: Boolean,
    onGenreChanged: (String?) -> Unit,
    onClearAudiobookGroup: (() -> Unit)?,
    showBrowseControls: Boolean = false,
    focusedItemProvider: () -> BrowseItem? = { null },
    onOpenSortPanel: () -> Unit = {},
    onOpenFilterPanel: () -> Unit = {},
    onOpenDisplayPanel: (() -> Unit)? = null,
    onClearFilters: () -> Unit = {},
    onToggleUnwatched: () -> Unit = {},
    onShuffle: (() -> Unit)? = null,
) {
    var attachedRestoreItemId by remember { mutableStateOf<String?>(null) }
    val nearEnd by remember(
        gridState,
        state.browseHasMore,
        state.browseItems.size,
        state.browseLoading,
        state.browseLoadingMore,
    ) {
        derivedStateOf {
            if (!state.browseHasMore || state.browseLoading || state.browseLoadingMore) {
                false
            } else {
                val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()
                state.browseItems.isNotEmpty() &&
                    lastVisible != null &&
                    lastVisible.index >= state.browseItems.size -
                        (LibraryGridLoadMoreRowsThreshold * LibraryBrowseGridColumns)
            }
        }
    }

    LaunchedEffect(nearEnd) {
        if (nearEnd) onLoadMore()
    }

    // Jump to the top of the result set whenever the A–Z prefix changes, so an
    // alphabet-rail letter-jump actually lands at the start of that prefix's
    // results instead of keeping a deep scroll position from the old set.
    LaunchedEffect(state.browseFilter.namePrefix) {
        gridState.scrollToItem(0)
    }


    val browseTopInset = if (showBrowseControls) LibraryBrowseContentTopInset else TvTopMenuLayout.contentTopInset
    val gridColumns = tvPresetGridColumns(LibraryBrowseGridColumns)
    var controlsFocused by remember { mutableStateOf(false) }
    var focusedBrowseCardIndex by remember { androidx.compose.runtime.mutableIntStateOf(-1) }
    val keepHeaderAnchored = showBrowseControls &&
        (controlsFocused || focusedBrowseCardIndex in 0 until gridColumns)
    // Keep the browse header + toolbar + live telemetry bar cleanly anchored at
    // offset 0 while focus sits on either the controls row or the first row of
    // posters; otherwise LazyVerticalGrid's focus bring-into-view pins row 0 to
    // browseTopInset and pushes the title bar halfway off the top edge.
    LaunchedEffect(keepHeaderAnchored) {
        while (keepHeaderAnchored &&
            (gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 0)
        ) {
            kotlinx.coroutines.delay(80)
            if (!keepHeaderAnchored) break
            runCatching { gridState.animateScrollToItem(0) }
        }
    }
    CompositionLocalProvider(
        LocalBringIntoViewSpec provides rememberTvGridBringIntoViewSpec(browseTopInset),
    ) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(gridColumns),
            modifier = Modifier
                .fillMaxSize()
                // Entry lands on the return-target card while its requester is
                // attached (the grid state restores the scroll, so the card the
                // viewer opened is composed on the way back). Without this the
                // shell's return-resume claim entered at the first focusable —
                // the Sort button — and the restoration then visibly walked
                // focus down to the card.
                .focusProperties {
                    enter = {
                        if (attachedRestoreItemId != null) restoredItemFocusRequester else FocusRequester.Default
                    }
                },
            horizontalArrangement = Arrangement.spacedBy(LibraryGridColumnSpacing),
            verticalArrangement = Arrangement.spacedBy(LibraryGridRowSpacing),
            contentPadding = PaddingValues(
                start = TvSkyline.safeAreaX,
                top = browseTopInset,
                end = Spacing.md,
                bottom = Spacing.xxxl,
            ),
        ) {
            if (showBrowseControls) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "browse-controls") {
                    val sortOption = TvLibrarySortOption.fromWire(
                        state.browseFilter.sort,
                        org.siloserver.silo.catalog.sort.CatalogSortRelevance.forLibrary(state.libraryType, state.mediaScope),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.weight(1f, fill = false),
                            ) {
                                org.siloserver.silo.tv.ui.components.TvPageBreadcrumb(
                                    text = buildString {
                                        append("LIBRARY  ·  ")
                                        append(state.title.uppercase())
                                        state.browseFilter.namePrefix?.let { prefix ->
                                            append("  ·  ")
                                            append(prefix.uppercase())
                                        }
                                    },
                                )
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        text = state.title,
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontSize = 28.sp,
                                            lineHeight = 32.sp,
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = org.siloserver.silo.tv.ui.theme.SiloOnSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (state.browseItems.isNotEmpty()) {
                                        Text(
                                            text = "${state.browseItems.size} LOADED",
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                            fontSize = 10.sp,
                                            letterSpacing = 1.2.sp,
                                            color = org.siloserver.silo.tv.ui.theme.OpsMuted.copy(alpha = 0.70f),
                                            modifier = Modifier.padding(bottom = 4.dp),
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                            TvBrowseControlRow(
                                sortLabel = sortOption.label,
                                sortDirection = sortOption.directionLabel(state.browseFilter.order),
                                filterCount = state.browseFilter.facetSelection.activeFacetCount,
                                onSort = onOpenSortPanel,
                                onFilter = onOpenFilterPanel,
                                onClearFilters = onClearFilters,
                                modifier = Modifier.onFocusChanged { controlsFocused = it.hasFocus },
                                onShuffle = onShuffle,
                                unwatchedOnly = state.browseFilter.facetSelection.watchStatus == TvWatchStatusFilter.Unwatched,
                                onToggleUnwatched = onToggleUnwatched,
                                displayActive = !state.showPosterLabels,
                                onDisplay = onOpenDisplayPanel,
                            )
                        }
                        val telemetryItem = focusedItemProvider()
                        if (telemetryItem != null) {
                            TvBrowseTelemetryStrip(item = telemetryItem)
                        }
                    }
                }
            }

            if (showGenreChips) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "genres") {
                    GenreChipCloud(
                        genres = state.genres,
                        selectedGenre = state.browseFilter.genre,
                        loading = state.filtersLoading,
                        onGenreChanged = onGenreChanged,
                    )
                }
            }

            if (state.selectedAudiobookGroup != null && onClearAudiobookGroup != null) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "audiobook-group-header") {
                    AudiobookGroupDrillInHeader(
                        tab = state.selectedTab,
                        group = state.selectedAudiobookGroup,
                        onClear = onClearAudiobookGroup,
                    )
                }
            }

            if (state.browseLoading && state.browseItems.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "loading") {
                    InlineLoadingState()
                }
            } else if (state.browseItems.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "empty") {
                    TvCatalogEmptyState(
                        message = if (state.browseLibraryHasItems == false) {
                            stringResource(CommonR.string.library_isEmptySentence)
                        } else {
                            stringResource(CommonR.string.library_noTitlesMatchFilters)
                        },
                    )
                }
            } else {
                itemsIndexed(
                    state.browseItems,
                    key = { _, item -> item.contentId },
                    contentType = { _, item -> item.type },
                ) { index, item ->
                    val (actions, userState) = org.siloserver.silo.tv.ui.components.rememberTvBrowseItemCardActions(item)
                    if (index == restoredItemIndex) {
                        // Report which identity the restore requester is
                        // actually bound to, once composition has applied.
                        // "The slot is visible" does not prove that: a card can
                        // be laid out while the modifier still carries the
                        // previous binding, so a restoration gated on layout
                        // alone can request focus at the wrong card.
                        DisposableEffect(item.contentId) {
                            attachedRestoreItemId = item.contentId
                            onRestoreRequesterAttached(item.contentId)
                            onDispose {
                                // Only when this card is still the owner. When
                                // the requester moves, the new card attaches
                                // before the old one disposes, so an
                                // unconditional clear wipes the live attachment
                                // and the restoration is reported NotReady
                                // against a requester that is in fact bound.
                                if (attachedRestoreItemId == item.contentId) {
                                    attachedRestoreItemId = null
                                    onRestoreRequesterAttached(null)
                                }
                            }
                        }
                    }
                    val itemOverlay = remember(item) {
                        org.siloserver.silo.overlays.OverlayDataExtractor.fromBrowseItem(item)
                    }
                    val onCardClick = remember(item.contentId, item, onItemClick) {
                        {
                            DetailSeeds.offer(item)
                            onItemClick(item.contentId)
                        }
                    }
                    TvMediaCard(
                        title = item.title,
                        posterUrl = item.posterUrl,
                        posterThumbhash = item.posterThumbhash,
                        year = item.year.takeIf { it > 0 },
                        userState = userState,
                        mediaType = item.type,
                        width = TvCardWidth,
                        fillWidth = true,
                        onClick = onCardClick,
                        focusRequester = when {
                            index == alphabetJumpItemIndex -> alphabetJumpFocusRequester
                            index == restoredItemIndex -> restoredItemFocusRequester
                            else -> null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focusState ->
                                if (focusState.hasFocus) {
                                    focusedBrowseCardIndex = index
                                } else if (focusedBrowseCardIndex == index) {
                                    focusedBrowseCardIndex = -1
                                }
                                onItemFocused(index, focusState.hasFocus)
                            },
                        overlay = itemOverlay,
                        actions = actions,
                        showLabels = state.showPosterLabels,
                    )
                }
            }

            if (state.browseLoadingMore) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "loading-more") {
                    InlineLoadingState(verticalPadding = 24.dp)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AudiobookGroupsTab(
    state: TvLibraryDetailViewModel.UiState,
    /** What the grid says when there are no groups, e.g. no audiobook authors. */
    @StringRes emptyMessage: Int,
    onGroupClick: (AudiobookGroup) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onInitialContentFocus: () -> Unit,
) {
    val gridState: LazyGridState = rememberLazyGridState()
    val firstGroupFocusRequester = remember { FocusRequester() }
    var groupGridHasFocus by remember { mutableStateOf(false) }
    var initialFocusRequested by remember { mutableStateOf(false) }

    val nearEnd by remember(
        gridState,
        state.audiobookGroupsHasMore,
        state.audiobookGroups.size,
        state.audiobookGroupsLoading,
        state.audiobookGroupsLoadingMore,
    ) {
        derivedStateOf {
            if (!state.audiobookGroupsHasMore || state.audiobookGroupsLoading || state.audiobookGroupsLoadingMore) {
                false
            } else {
                val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()
                state.audiobookGroups.isNotEmpty() &&
                    lastVisible != null &&
                    lastVisible.index >= state.audiobookGroups.size -
                        (LibraryGridLoadMoreRowsThreshold * LibraryGridColumns)
            }
        }
    }

    LaunchedEffect(nearEnd) {
        if (nearEnd) onLoadMore()
    }

    LaunchedEffect(state.selectedTab, state.audiobookGroups.isNotEmpty()) {
        if (initialFocusRequested || state.audiobookGroups.isEmpty()) return@LaunchedEffect
        kotlinx.coroutines.delay(120)
        // onInitialContentFocus() hands content focus over to the shell. Firing
        // it after an unobserved claim tells the shell focus landed when it may
        // not have, which is how a screen ends up with no focus owner at all —
        // so it now fires only on observed acquisition.
        val landed = requestFocusUntilObserved(
            maxAttempts = TvContentInitialFocusMaxAttempts,
            awaitAttempt = { withFrameNanos { } },
            requestFocus = firstGroupFocusRequester::requestFocus,
            isFocused = { groupGridHasFocus },
        )
        if (landed == TvObservedFocusResult.Focused) onInitialContentFocus()
        initialFocusRequested = true
    }

    CompositionLocalProvider(
        LocalBringIntoViewSpec provides rememberTvGridBringIntoViewSpec(TvTopMenuLayout.contentTopInset),
    ) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(tvPresetGridColumns(LibraryGridColumns)),
            modifier = Modifier
                .fillMaxSize()
                .onFocusChanged { groupGridHasFocus = it.hasFocus },
            horizontalArrangement = Arrangement.spacedBy(LibraryGridColumnSpacing),
            verticalArrangement = Arrangement.spacedBy(LibraryGridRowSpacing),
            contentPadding = PaddingValues(
                start = TvSkyline.safeAreaX,
                top = TvTopMenuLayout.contentTopInset,
                end = Spacing.safeArea,
                bottom = Spacing.xxxl,
            ),
        ) {
            when {
                state.audiobookGroupsLoading && state.audiobookGroups.isEmpty() -> {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "loading") {
                        InlineLoadingState()
                    }
                }
                state.audiobookGroupsError != null -> {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "error") {
                        TvErrorScreen(message = state.audiobookGroupsError.text(), onRetry = onRetry)
                    }
                }
                state.audiobookGroups.isEmpty() -> {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "empty") {
                        TvCatalogEmptyState(message = stringResource(emptyMessage))
                    }
                }
                else -> {
                    itemsIndexed(
                        state.audiobookGroups,
                        key = { _, group -> group.name },
                        contentType = { _, _ -> "audiobook-group" },
                    ) { index, group ->
                        TvAudiobookGroupCard(
                            group = group,
                            onClick = { onGroupClick(group) },
                            focusRequester = firstGroupFocusRequester.takeIf { index == 0 },
                        )
                    }
                }
            }

            if (state.audiobookGroupsLoadingMore) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "loading-more") {
                    InlineLoadingState(verticalPadding = 24.dp)
                }
            }
        }
    }
}

@Composable
private fun AudiobookGroupDrillInHeader(
    tab: TvLibraryTab,
    group: AudiobookGroup,
    onClear: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TvFilterChip(
            text = stringResource(
                if (tab == TvLibraryTab.Series) CommonR.string.library_allSeries else CommonR.string.library_allAuthors,
            ),
            selected = false,
            onClick = onClear,
        )
        Column {
            Text(
                text = group.name,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White.copy(alpha = 0.94f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            audiobookGroupSubtitle(group)?.let { subtitle ->
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.62f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvAudiobookGroupCard(
    group: AudiobookGroup,
    onClick: () -> Unit,
    focusRequester: FocusRequester? = null,
) {

    val shape = RoundedCornerShape(8.dp)
    val cardFocus = siloCardDefaults(shape = shape)
    Column(modifier = Modifier.fillMaxWidth()) {
        Card(
            onClick = onClick,
            shape = CardDefaults.shape(shape = shape),
            scale = cardFocus.scale,
            border = cardFocus.border,
            glow = cardFocus.glow,
            modifier = Modifier
                .let { if (focusRequester != null) it.focusRequester(focusRequester) else it }
                .fillMaxWidth()
                .aspectRatio(1f),
        ) {
            val posterUrl = group.posterUrls.firstOrNull { it.isNotBlank() }
            if (posterUrl != null) {
                ThumbhashImage(
                    url = posterUrl,
                    thumbhash = null,
                    contentDescription = group.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SubtleSurface),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Headphones,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.8f),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = group.name,
            style = MaterialTheme.typography.titleSmall,
            color = Color.White.copy(alpha = 0.92f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
        audiobookGroupSubtitle(group)?.let { subtitle ->
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.68f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GenreChipCloud(
    genres: List<String>,
    selectedGenre: String?,
    loading: Boolean,
    onGenreChanged: (String?) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Text(
            text = stringResource(if (loading) CommonR.string.library_loadingGenres else CommonR.string.library_genres),
            style = MaterialTheme.typography.titleMedium,
            color = Color.White.copy(alpha = 0.74f),
        )
        // One scrollable line, not a 3-row wall — the FlowRow cloud consumed
        // half the viewport and read as clutter (QA 2026-07-08).
        val uniqueGenres = remember(genres) { genres.distinct() }
        androidx.compose.foundation.lazy.LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            item(key = "genre-all") {
                TvFilterChip(
                    text = stringResource(CommonR.string.filters_all),
                    selected = selectedGenre == null,
                    onClick = { onGenreChanged(null) },
                )
            }
            // Server genre lists can contain duplicates — a repeated string
            // would collide as a Lazy key and crash (CodeRabbit PR#44).
            items(
                uniqueGenres,
                key = { it },
                contentType = { "genre-chip" },
            ) { genre ->
                TvFilterChip(
                    text = genre,
                    selected = selectedGenre == genre,
                    onClick = { onGenreChanged(genre) },
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
private fun CollectionsTab(
    state: TvLibraryDetailViewModel.UiState,
    onCollectionClick: (String, String, Boolean) -> Unit,
    onBoxSetClick: (CatalogBoxSet) -> Unit,
    onRetry: () -> Unit,
    onInitialContentFocus: () -> Unit,
) {
    val entryFocusRequester = remember { FocusRequester() }
    var collectionGridHasFocus by remember { mutableStateOf(false) }
    var initialFocusRequested by remember { mutableStateOf(false) }
    val gridState = rememberLazyGridState()

    // The card focus should come back to. Saveable: opening a collection is an
    // outer route that takes the shell (and this tab) out of composition, so a
    // plain remember forgot the card and re-entry landed on the first one.
    var lastFocusedCollectionId by rememberSaveable { mutableStateOf<String?>(null) }

    // Entry target: the remembered card when it still exists, else the first
    // collection (or TMDB box set) of the first non-empty group.
    val allCollectionIds = remember(state.collectionSections, state.boxSets) {
        buildList {
            state.collectionSections.forEach { section ->
                section.collections.forEach { add(it.id) }
            }
            state.boxSets.forEach { add("boxset:${it.id}") }
        }
    }
    val firstCollectionId = allCollectionIds.firstOrNull()
    val entryCollectionId = lastFocusedCollectionId?.takeIf { it in allCollectionIds } ?: firstCollectionId
    val hasAnyCollections = state.collections.isNotEmpty() || state.boxSets.isNotEmpty()

    // Flat grid index of each collection (group headers occupy a slot each), so
    // a remembered card deep in the grid can be scrolled into composition
    // before its requester is asked to take focus.
    val gridIndexById = remember(state.collectionSections, state.boxSets) {
        buildMap {
            var index = 0
            state.collectionSections.forEach { section ->
                if (section.collections.isEmpty()) return@forEach
                if (section.name.isNotEmpty()) index++
                section.collections.forEach { put(it.id, index++) }
            }
            if (state.boxSets.isNotEmpty()) {
                index++ // Box sets group header
                state.boxSets.forEach { put("boxset:${it.id}", index++) }
            }
        }
    }

    LaunchedEffect(entryCollectionId) {
        if (initialFocusRequested || entryCollectionId == null) return@LaunchedEffect
        // Only when nothing has focus yet: the shell's return-resume claim may
        // already have entered the grid via focusProperties.enter below.
        if (collectionGridHasFocus) {
            initialFocusRequested = true
            return@LaunchedEffect
        }
        kotlinx.coroutines.delay(120)
        if (collectionGridHasFocus) {
            initialFocusRequested = true
            return@LaunchedEffect
        }
        gridIndexById[entryCollectionId]?.let { index ->
            if (gridState.layoutInfo.visibleItemsInfo.none { it.index == index }) {
                gridState.scrollToItem(index)
                withFrameNanos { }
            }
        }
        val landed = requestFocusUntilObserved(
            maxAttempts = TvContentInitialFocusMaxAttempts,
            awaitAttempt = { withFrameNanos { } },
            requestFocus = entryFocusRequester::requestFocus,
            isFocused = { collectionGridHasFocus },
        )
        if (landed == TvObservedFocusResult.Focused) onInitialContentFocus()
        initialFocusRequested = true
    }

    val focusedBarData = remember(lastFocusedCollectionId, state.collectionSections, state.boxSets) {
        val id = lastFocusedCollectionId ?: entryCollectionId
        val matchedBoxSet = id?.removePrefix("boxset:")?.takeIf { id.startsWith("boxset:") }?.let { bid ->
            state.boxSets.firstOrNull { it.id == bid }
        }
        if (matchedBoxSet != null) {
            val span = listOfNotNull(matchedBoxSet.firstYear, matchedBoxSet.lastYear)
                .distinct()
                .joinToString("–")
            val meta = buildList {
                add("BOX SET")
                if (matchedBoxSet.movieCount > 0) {
                    add(if (matchedBoxSet.movieCount == 1) "1 FILM" else "${matchedBoxSet.movieCount} FILMS")
                }
                if (span.isNotEmpty()) add(span)
            }.joinToString(" · ")
            val right = if (matchedBoxSet.movieCount > 0) {
                "${matchedBoxSet.playedCount} OF ${matchedBoxSet.movieCount} WATCHED"
            } else {
                ""
            }
            CollectionsFocusBarUi(
                title = matchedBoxSet.title,
                meta = meta,
                overview = matchedBoxSet.overview.orEmpty(),
                trailing = right,
            )
        } else {
            val matchedCol = state.collectionSections.firstNotNullOfOrNull { sec ->
                sec.collections.firstOrNull { it.id == id }
            }
            matchedCol?.let { col ->
                val meta = buildList {
                    add(if (col.kind == "user_collections") "CURATED COLLECTION" else "COLLECTION")
                    col.itemCount?.takeIf { it > 0 }?.let { cnt ->
                        add(if (cnt == 1) "1 TITLE" else "$cnt TITLES")
                    }
                }.joinToString(" · ")
                CollectionsFocusBarUi(
                    title = col.name,
                    meta = meta,
                    overview = "",
                    trailing = "",
                )
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    CompositionLocalProvider(
        LocalBringIntoViewSpec provides rememberTvGridBringIntoViewSpec(TvTopMenuLayout.contentTopInset),
    ) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(tvPresetGridColumns(LibraryGridColumns)),
            modifier = Modifier
                .fillMaxSize()
                .onFocusChanged { collectionGridHasFocus = it.hasFocus }
                // Any entry into the grid (the shell's content claim on a
                // return, D-pad down from the bar) lands on the remembered
                // card rather than the first one. With no collection to land on
                // — loading, empty, or the initial-load error — nothing holds
                // that requester, so entry has to fall back to an ordinary
                // focus search or the error state's Retry button is unreachable
                // (Codex).
                .focusProperties {
                    enter = {
                        if (entryCollectionId != null) entryFocusRequester else FocusRequester.Default
                    }
                },
            horizontalArrangement = Arrangement.spacedBy(LibraryGridColumnSpacing),
            verticalArrangement = Arrangement.spacedBy(LibraryGridRowSpacing),
            contentPadding = PaddingValues(
                start = TvSkyline.safeAreaX,
                top = TvTopMenuLayout.contentTopInset,
                end = Spacing.safeArea,
                bottom = if (focusedBarData != null) 56.dp else Spacing.xxxl,
            ),
        ) {
            when {
                state.collectionsLoading && !hasAnyCollections -> {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "loading") {
                        InlineLoadingState()
                    }
                }
                state.collectionsError != null && !hasAnyCollections -> {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "error") {
                        TvErrorScreen(message = state.collectionsError.text(), onRetry = onRetry)
                    }
                }
                !hasAnyCollections -> {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "empty") {
                        TvCatalogEmptyState(message = stringResource(CommonR.string.library_noCollectionsInLibrary))
                    }
                }
                // Grouped collections (tvOS `TVLibraryCollectionsView`): the
                // shared row-style section header, then a grid of 2:3 poster
                // cards. A section with an empty name (flat / ungrouped bucket)
                // renders no header.
                else -> {
                    state.collectionSections.forEachIndexed { sectionIndex, section ->
                        if (section.collections.isEmpty()) return@forEachIndexed
                        if (section.name.isNotEmpty()) {
                            item(
                                span = { GridItemSpan(maxLineSpan) },
                                key = "group-header:$sectionIndex:${section.name}",
                            ) {
                                CollectionsGroupHeader(name = section.name)
                            }
                        }
                        itemsIndexed(
                            section.collections,
                            key = { _, collection -> "$sectionIndex:${collection.id}" },
                            contentType = { _, collection -> "collection" },
                        ) { _, collection ->
                            TvCollectionCard(
                                collection = collection,
                                onClick = {
                                    lastFocusedCollectionId = collection.id
                                    onCollectionClick(
                                        collection.id,
                                        collection.name,
                                        section.kind == "user_collections",
                                    )
                                },
                                focusRequester = entryFocusRequester
                                    .takeIf { collection.id == entryCollectionId },
                                modifier = Modifier.onFocusChanged {
                                    if (it.isFocused) lastFocusedCollectionId = collection.id
                                },
                            )
                        }
                    }
                    if (state.boxSets.isNotEmpty()) {
                        item(
                            span = { GridItemSpan(maxLineSpan) },
                            key = "group-header:boxsets",
                        ) {
                            CollectionsGroupHeader(name = stringResource(CommonR.string.search_boxSets))
                        }
                        itemsIndexed(
                            state.boxSets,
                            key = { _, boxSet -> "boxset:${boxSet.id}" },
                            contentType = { _, _ -> "boxset" },
                        ) { _, boxSet ->
                            val boxSetKey = "boxset:${boxSet.id}"
                            val filmCountText = boxSetFilmCount(boxSet.movieCount).text()
                            val spanCaption = boxSet.cardCaption().text()
                            val cleanCaption = listOf(filmCountText, spanCaption)
                                .filter { it.isNotBlank() }
                                .joinToString(" · ")
                            TvMediaCard(
                                title = boxSet.title,
                                posterUrl = boxSet.posterUrl,
                                posterThumbhash = boxSet.posterThumbhash,
                                onClick = {
                                    lastFocusedCollectionId = boxSetKey
                                    onBoxSetClick(boxSet)
                                },
                                progress = boxSet.watchedFraction,
                                mediaType = "movie",
                                fillWidth = true,
                                focusRequester = entryFocusRequester
                                    .takeIf { boxSetKey == entryCollectionId },
                                cardModifier = Modifier.onFocusChanged {
                                    if (it.isFocused) lastFocusedCollectionId = boxSetKey
                                },
                                // Sticker-free cinema poster: film count lives neatly in caption & bottom Live Info Bar
                                cornerLabel = null,
                                caption = cleanCaption,
                                sleeves = org.siloserver.silo.tv.ui.theme.BoxSetSleeves,
                                showLabels = state.showPosterLabels,
                            )
                        }
                    }
                }
            }
        }
    }

    if (focusedBarData != null && hasAnyCollections) {
        CollectionsLiveInfoBar(
            data = focusedBarData,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
    }
}

private data class CollectionsFocusBarUi(
    val title: String,
    val meta: String,
    val overview: String,
    val trailing: String,
)

@Composable
private fun CollectionsLiveInfoBar(
    data: CollectionsFocusBarUi,
    modifier: Modifier = Modifier,
) {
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
                .padding(horizontal = TvSkyline.safeAreaX),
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
                text = data.title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF6F1E7),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (data.meta.isNotEmpty()) {
                Text(
                    text = data.meta,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    fontSize = 9.5.sp,
                    letterSpacing = 0.8.sp,
                    color = Color(0xFFF5F2EC).copy(alpha = 0.68f),
                    maxLines = 1,
                )
            }
            if (data.overview.isNotBlank()) {
                Text(
                    text = data.overview,
                    fontSize = 11.sp,
                    color = Color(0xFFF5F2EC).copy(alpha = 0.48f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
            if (data.trailing.isNotEmpty()) {
                Text(
                    text = data.trailing,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = Color(0xFFE5D1B0),
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Group header for the grouped collections grid — the same header the Home /
 * Recommended rows use, so the page reads like the rest of the app. The grid's
 * row gap ([LibraryGridRowSpacing]) sits both above and below a header slot,
 * which reads loose between a header and its own cards; nudging the header
 * down (draw offset only, no layout change) tucks it against its group and
 * widens the gap to the previous group's captions instead.
 */
@Composable
private fun CollectionsGroupHeader(name: String) {
    TvSectionHeader(
        title = name,
        modifier = Modifier.offset(y = CollectionsGroupHeaderNudge),
    )
}

private val CollectionsGroupHeaderNudge = 10.dp

@Composable
private fun audiobookGroupSubtitle(group: AudiobookGroup): String? {
    val parts = mutableListOf<String>()
    if (group.itemCount > 0) {
        parts += pluralStringResource(CommonR.plurals.library_audiobookGroup_books, group.itemCount, group.itemCount, LocaleFormat.integer(group.itemCount))
    }
    group.totalDurationSeconds
        ?.takeIf { it > 0 }
        ?.let { parts += formatAudiobookGroupDuration(it) }
    if (group.inProgressCount > 0) {
        parts += pluralStringResource(
            CommonR.plurals.library_audiobookGroup_inProgress,
            group.inProgressCount,
            group.inProgressCount,
            LocaleFormat.integer(group.inProgressCount),
        )
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" • ")
}

@Composable
private fun formatAudiobookGroupDuration(seconds: Long): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    return when {
        hours > 0 && minutes > 0 ->
            stringResource(CommonR.string.catalog_runtimeHoursMinutes, LocaleFormat.integer(hours), LocaleFormat.integer(minutes))
        hours > 0 -> stringResource(CommonR.string.catalog_runtimeHours, LocaleFormat.integer(hours))
        minutes > 0 -> stringResource(CommonR.string.catalog_runtimeMinutesShort, LocaleFormat.integer(minutes))
        else -> stringResource(CommonR.string.catalog_runtimeUnderMinute)
    }
}

// ============================================================================
// Helpers
// ============================================================================

@Composable
private fun InlineLoadingState(verticalPadding: androidx.compose.ui.unit.Dp = 48.dp) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = verticalPadding),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(color = SiloPeach)
    }
}

// Catalog grid metrics, 1:1 with tvOS `TVCatalogGrid`: 6 columns (tvOS keeps
// all 6 beside the A–Z rail — the rail collapses to an edge peek), 40pt→20dp
// column spacing, 60pt→30dp row spacing.
private const val LibraryGridColumns = 6
private const val LibraryBrowseGridColumns = 6
private val LibraryGridColumnSpacing = 12.dp
private val LibraryGridRowSpacing = 14.dp
private const val LibraryGridLoadMoreRowsThreshold = 8

// Top clearance under the flat Top Silo Ops Navigation Bar.
private val LibraryBrowseContentTopInset = TvTopMenuLayout.contentTopInset
