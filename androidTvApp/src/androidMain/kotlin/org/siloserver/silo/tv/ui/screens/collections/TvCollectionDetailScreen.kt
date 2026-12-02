package org.siloserver.silo.tv.ui.screens.collections

import org.siloserver.silo.common.i18n.text
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.ui.focus.FocusRequester
import org.siloserver.silo.tv.ui.focus.rememberTvFlatReturnRestoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.siloserver.silo.model.catalog.BrowseItem
import org.siloserver.silo.tv.ui.components.TvCatalogEmptyState
import org.siloserver.silo.tv.ui.components.TvCatalogGrid
import org.siloserver.silo.tv.ui.components.TvErrorScreen
import org.siloserver.silo.tv.ui.components.TvLoadingScreen
import org.siloserver.silo.tv.ui.components.TvPageBreadcrumb
import org.siloserver.silo.tv.ui.components.TvPageBreadcrumbTopInset
import org.siloserver.silo.tv.ui.theme.Spacing
import org.siloserver.silo.tv.ui.theme.TvSkyline
import org.siloserver.silo.tv.ui.theme.tvPresetGridColumns
import org.siloserver.silo.common.R as CommonR
import java.util.Locale

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvCollectionDetailScreen(
    collectionId: String,
    title: String,
    onItemClick: (contentId: String) -> Unit,
    onBack: () -> Unit,
    // Plays the first pick of a shuffle started from the header.
    onShuffleStarted: (org.siloserver.silo.model.shuffle.Shuffle) -> Unit = {},
    viewModel: TvCollectionDetailViewModel = koinViewModel(
        key = "collection-$collectionId",
        parameters = { parametersOf(collectionId, title) },
    ),
) {
    val state by viewModel.uiState.collectAsState()
    val gridState = rememberLazyGridState()
    val shuffleLauncher = org.siloserver.silo.common.ui.rememberShuffleLauncher(
        org.koin.compose.koinInject(),
        onShuffleStarted,
    )

    BackHandler(enabled = true) { onBack() }

    val restoreItemFocusRequester = remember { FocusRequester() }
    // Returns land on the card the viewer opened, not the top of the
    // collection. This also covers first entry, where no target is recorded and
    // the resolution is the first item — the same place the plain initial focus
    // put it.
    //
    // Not quite the same lifecycle, though: the old adapter re-armed whenever
    // the first item's identity changed, whereas this runs once. Harmless here,
    // because loading only appends pages so the first item does not move, but a
    // surface that replaces its contents in place would need the difference
    // thought about rather than assumed.
    val itemIds = remember(state.items) { state.items.map { it.contentId } }
    val restoration = rememberTvFlatReturnRestoration(
        itemIds = itemIds,
        hasMore = state.hasMore,
        isLoadingMore = state.isLoadingMore,
        errorMessage = state.error?.text(),
        surfaceKey = collectionId,
        onLoadMore = viewModel::loadMore,
        scrollToItem = { itemIndex -> gridState.scrollToItem(itemIndex) },
        requestFocus = restoreItemFocusRequester::requestFocus,
        onRestored = {},
    )

    var focusedItem by remember(collectionId) { mutableStateOf<BrowseItem?>(null) }
    LaunchedEffect(state.items) {
        if (focusedItem == null || state.items.none { it.contentId == focusedItem?.contentId }) {
            focusedItem = state.items.firstOrNull()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = TvSkyline.safeAreaX,
                        end = Spacing.safeArea,
                        top = TvPageBreadcrumbTopInset,
                        bottom = 8.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                val countSuffix = if (state.items.isNotEmpty()) {
                    "  ·  ${state.items.size} ${if (state.items.size == 1) "TITLE" else "TITLES"}"
                } else {
                    ""
                }
                TvPageBreadcrumb(text = "COLLECTIONS$countSuffix")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = state.name.ifBlank { title },
                        style = MaterialTheme.typography.displaySmall,
                        color = Color(0xFFF6F1E7),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (
                        state.items.isNotEmpty() &&
                        shuffleLauncher.supports(org.siloserver.silo.model.shuffle.ShuffleScopeKind.USER_COLLECTION)
                    ) {
                        org.siloserver.silo.tv.ui.screens.library.TvShufflePill(
                            onClick = {
                                shuffleLauncher.start(
                                    org.siloserver.silo.model.shuffle.ShuffleScopeKind.USER_COLLECTION,
                                    collectionId,
                                )
                            },
                        )
                    }
                }
            }

            when {
                state.isLoading && state.items.isEmpty() -> TvLoadingScreen()
                state.error != null -> TvErrorScreen(
                    message = state.error!!.text(),
                    onRetry = viewModel::retry,
                )
                else -> TvCatalogGrid(
                    items = state.items,
                    isLoading = state.isLoadingMore,
                    hasMore = state.hasMore,
                    onItemClick = { contentId ->
                        restoration.onItemClicked(
                            itemId = contentId,
                            index = state.items.indexOfFirst { it.contentId == contentId },
                        )
                        onItemClick(contentId)
                    },
                    onLoadMore = viewModel::loadMore,
                    // Same fixed 6-column metrics as the library collection page
                    // (and Browse). The adaptive default packed only 4 columns on a
                    // 1080p TV, so user-collection posters read far larger than
                    // server-collection ones opened from the same Collections tab.
                    fixedColumnCount = tvPresetGridColumns(6),
                    contentPadding = PaddingValues(
                        start = TvSkyline.safeAreaX,
                        top = Spacing.sm,
                        end = Spacing.safeArea,
                        bottom = 56.dp,
                    ),
                    horizontalSpacing = 18.dp,
                    verticalSpacing = 24.dp,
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
                    emptyState = {
                        TvCatalogEmptyState(message = stringResource(CommonR.string.collections_emptyGrid))
                    },
                )
            }
        }

        focusedItem?.takeIf { state.items.isNotEmpty() }?.let { item ->
            CollectionDetailLiveInfoBar(
                item = item,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun CollectionDetailLiveInfoBar(
    item: BrowseItem,
    modifier: Modifier = Modifier,
) {
    val meta = remember(item) {
        buildList {
            if (item.year > 0) add(item.year.toString())
            item.contentRating?.takeIf { it.isNotBlank() }?.let { add(it.uppercase(Locale.US)) }
            item.runtime?.takeIf { it > 0 }?.let { mins ->
                add(if (mins >= 60) "${mins / 60}H ${mins % 60}M" else "${mins}M")
            }
        }.joinToString(" · ")
    }
    val ratingText = remember(item) {
        buildList {
            item.ratingImdb?.takeIf { it > 0.0 }?.let { add("★ ${String.format(Locale.US, "%.1f", it)} IMDB") }
            item.ratingRtCritic?.takeIf { it > 0 }?.let { add("$it% RT") }
        }.joinToString(" · ")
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
            if (ratingText.isNotEmpty()) {
                Text(
                    text = ratingText,
                    fontFamily = FontFamily.Monospace,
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
