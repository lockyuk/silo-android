package org.siloserver.silo.tv.ui.screens.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.siloserver.silo.common.R as CommonR
import org.siloserver.silo.common.i18n.text
import org.siloserver.silo.model.catalog.BrowseItem
import org.siloserver.silo.tv.ui.components.TvAlphabetRail
import org.siloserver.silo.tv.ui.components.TvCatalogEmptyState
import org.siloserver.silo.tv.ui.components.TvCatalogGrid
import org.siloserver.silo.tv.ui.components.TvErrorScreen
import org.siloserver.silo.tv.ui.components.TvLoadingScreen
import org.siloserver.silo.tv.ui.components.TvPageBreadcrumb
import org.siloserver.silo.tv.ui.components.TvPageBreadcrumbTopInset
import org.siloserver.silo.tv.ui.focus.rememberTvFlatReturnRestoration
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.Spacing
import org.siloserver.silo.tv.ui.theme.TvSkyline
import org.siloserver.silo.tv.ui.theme.tvPresetGridColumns
import org.siloserver.silo.viewmodel.SectionBrowseArgs
import org.siloserver.silo.viewmodel.SectionBrowseViewModel

private enum class SectionBrowseSortMode(val label: String) {
    Default("Default"),
    Newest("Newest"),
    TopRated("Top Rated"),
    TitleAsc("Title A–Z"),
}

/**
 * A Home or library row's full page, opened from the row's "Explore all"
 * card: radial accent backdrop, canonical breadcrumb, sort/4K-HDR/back controls,
 * focused-item telemetry bar, 6-column poster grid, and A–Z rail.
 */
@Composable
fun TvSectionBrowseScreen(
    args: SectionBrowseArgs,
    onItemClick: (BrowseItem) -> Unit,
    onBack: () -> Unit,
    viewModel: SectionBrowseViewModel = koinViewModel(
        key = sectionBrowseKey(args),
        parameters = { parametersOf(args) },
    ),
) {
    val state by viewModel.uiState.collectAsState()
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()

    var sortMode by remember { mutableStateOf(SectionBrowseSortMode.Default) }
    var uhdOnly by remember { mutableStateOf(false) }
    var selectedLetter by remember { mutableStateOf<String?>(null) }
    var focusedIndex by remember { mutableIntStateOf(0) }

    val displayedItems = remember(state.items, sortMode, uhdOnly) {
        val filtered = if (!uhdOnly) {
            state.items
        } else {
            state.items.filter { item ->
                val res = item.overlaySummary?.resolution.orEmpty()
                val hdr = item.overlaySummary?.hdr.orEmpty()
                res.contains("4K", ignoreCase = true) ||
                    res.contains("2160", ignoreCase = true) ||
                    hdr.isNotBlank()
            }
        }
        when (sortMode) {
            SectionBrowseSortMode.Default -> filtered
            SectionBrowseSortMode.Newest -> filtered.sortedByDescending { it.year }
            SectionBrowseSortMode.TopRated -> filtered.sortedByDescending { it.ratingImdb ?: it.ratingTmdb ?: 0.0 }
            SectionBrowseSortMode.TitleAsc -> filtered.sortedBy { it.title.lowercase() }
        }
    }

    BackHandler(onBack = onBack)

    val restoreItemFocusRequester = remember { FocusRequester() }
    val restoration = rememberTvFlatReturnRestoration(
        itemIds = displayedItems.map { it.contentId },
        hasMore = state.hasMore,
        isLoadingMore = state.isLoadingMore,
        isReplacingContent = state.isLoading,
        errorMessage = (state.error ?: state.loadMoreError)?.text(),
        surfaceKey = sectionBrowseKey(args),
        onLoadMore = viewModel::loadMore,
        scrollToItem = { itemIndex -> gridState.scrollToItem(itemIndex + 1) },
        requestFocus = restoreItemFocusRequester::requestFocus,
        onRestored = {},
    )

    val focusedItem = displayedItems.getOrNull(focusedIndex) ?: displayedItems.firstOrNull()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(org.siloserver.silo.tv.ui.theme.DarkBackground)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(SiloPeach.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.18f, size.height * 0.14f),
                        radius = size.width * 0.55f,
                    ),
                )
            },
    ) {
        when {
            state.unavailable -> PageMessage(
                title = args.title,
                message = stringResource(CommonR.string.rowPage_unavailableBody),
            )
            state.isLoading && state.items.isEmpty() -> TvLoadingScreen()
            state.error != null -> TvErrorScreen(message = state.error!!.text(), onRetry = viewModel::retry)
            else -> Row(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f)) {
                    TvCatalogGrid(
                        items = displayedItems,
                        isLoading = state.isLoadingMore,
                        hasMore = state.hasMore,
                        onItemClick = { contentId ->
                            val index = displayedItems.indexOfFirst { it.contentId == contentId }
                            if (index >= 0) {
                                restoration.onItemClicked(itemId = contentId, index = index)
                                onItemClick(displayedItems[index])
                            }
                        },
                        onLoadMore = viewModel::loadMore,
                        fixedColumnCount = tvPresetGridColumns(6),
                        contentPadding = PaddingValues(
                            start = TvSkyline.safeAreaX,
                            top = TvPageBreadcrumbTopInset,
                            end = Spacing.md,
                            bottom = Spacing.xxxl,
                        ),
                        horizontalSpacing = 12.dp,
                        verticalSpacing = 14.dp,
                        gridState = gridState,
                        restoreItemIndex = restoration.requesterItemIndex,
                        restoreItemFocusRequester = restoreItemFocusRequester,
                        onRestoreRequesterAttached = restoration::onRequesterAttached,
                        onItemFocusedAtIndex = { item, index, focused ->
                            if (focused) {
                                focusedIndex = index
                                restoration.onItemFocused(item.contentId, index)
                            } else {
                                restoration.onItemFocusLost(item.contentId)
                            }
                        },
                        header = {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                TvPageBreadcrumb(text = "SECTION  ·  EXPLORE ALL")
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.Bottom,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f, fill = false),
                                    ) {
                                        Text(
                                            text = args.title,
                                            style = MaterialTheme.typography.displaySmall.copy(
                                                fontSize = 28.sp,
                                                lineHeight = 32.sp,
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${displayedItems.size} TITLES",
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 10.sp,
                                            letterSpacing = 1.2.sp,
                                            color = SiloPeach.copy(alpha = 0.78f),
                                            modifier = Modifier.padding(bottom = 4.dp),
                                            maxLines = 1,
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        BrowseControlPill(
                                            onClick = {
                                                val all = SectionBrowseSortMode.entries
                                                sortMode = all[(sortMode.ordinal + 1) % all.size]
                                            },
                                            active = sortMode != SectionBrowseSortMode.Default,
                                        ) { fg ->
                                            Text(
                                                text = "Sort: ${sortMode.label}",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = fg,
                                                maxLines = 1,
                                            )
                                        }
                                        BrowseControlPill(
                                            onClick = { uhdOnly = !uhdOnly },
                                            active = uhdOnly,
                                        ) { fg ->
                                            Text(
                                                text = if (uhdOnly) "✓ 4K / HDR" else "4K / HDR",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = fg,
                                                maxLines = 1,
                                            )
                                        }
                                        BrowseControlPill(onClick = onBack) { fg ->
                                            Text(
                                                text = "← Back",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = fg,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                                if (focusedItem != null) {
                                    TvBrowseTelemetryStrip(item = focusedItem)
                                }
                            }
                        },
                        emptyState = { TvCatalogEmptyState(message = stringResource(CommonR.string.rowPage_noTitles)) },
                    )
                }
                TvAlphabetRail(
                    selected = selectedLetter,
                    onSelect = { letter ->
                        selectedLetter = letter
                        if (sortMode != SectionBrowseSortMode.TitleAsc) {
                            sortMode = SectionBrowseSortMode.TitleAsc
                        }
                        val targetIdx = if (letter == null) {
                            0
                        } else if (letter == "#") {
                            displayedItems.indexOfFirst { it.title.firstOrNull()?.isDigit() == true }.coerceAtLeast(0)
                        } else {
                            displayedItems.indexOfFirst {
                                it.title.startsWith(letter, ignoreCase = true)
                            }.coerceAtLeast(0)
                        }
                        scope.launch { gridState.scrollToItem(targetIdx + 1) }
                    },
                    modifier = Modifier.padding(end = Spacing.md),
                )
            }
        }
    }
}

private fun sectionBrowseKey(args: SectionBrowseArgs) =
    "section-${args.libraryId ?: "home"}-${args.sectionId}-${args.mediaScope.orEmpty()}"

@Composable
private fun PageTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.displaySmall,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Title over a centered message, for a page with nothing to focus. */
@Composable
private fun PageMessage(title: String, message: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = Spacing.safeArea, top = Spacing.xxl, end = Spacing.safeArea),
    ) {
        PageTitle(title)
        TvCatalogEmptyState(message = message)
    }
}
