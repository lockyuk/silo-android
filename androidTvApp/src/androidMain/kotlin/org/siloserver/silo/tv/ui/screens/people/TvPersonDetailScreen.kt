package org.siloserver.silo.tv.ui.screens.people

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.siloserver.silo.common.R as CommonR
import org.siloserver.silo.common.i18n.text
import org.siloserver.silo.common.settings.titleLogoUrl
import org.siloserver.silo.common.ui.components.ThumbhashImage
import org.siloserver.silo.model.catalog.Person
import org.siloserver.silo.model.catalog.personMetadataBadges
import org.siloserver.silo.model.request.requestBackdropUrl
import org.siloserver.silo.model.request.requestPosterUrl
import org.siloserver.silo.network.apiv2.FanartPluginLogo
import org.siloserver.silo.tv.ui.components.TvDialogDefaults
import org.siloserver.silo.tv.ui.components.TvErrorScreen
import org.siloserver.silo.tv.ui.components.TvLoadingScreen
import org.siloserver.silo.tv.ui.components.trimTransparentLogo
import org.siloserver.silo.tv.ui.components.tvDialogSurface
import org.siloserver.silo.tv.ui.focus.TvContentInitialFocusMaxAttempts
import org.siloserver.silo.tv.ui.focus.TvFrameRelocationMaxAttempts
import org.siloserver.silo.tv.ui.focus.claimFocusOrReport
import org.siloserver.silo.tv.ui.focus.rememberTvFlatReturnRestoration
import org.siloserver.silo.tv.ui.focus.requestFocusUntilObserved
import org.siloserver.silo.tv.ui.theme.DarkBackground
import org.siloserver.silo.tv.ui.theme.DarkSurface
import org.siloserver.silo.tv.ui.theme.DarkSurfaceElevated
import org.siloserver.silo.tv.ui.theme.FocusedContainer
import org.siloserver.silo.tv.ui.theme.FocusedContent
import org.siloserver.silo.tv.ui.theme.OpsBorderSubtle
import org.siloserver.silo.tv.ui.theme.OpsGreen
import org.siloserver.silo.tv.ui.theme.OpsMuted
import org.siloserver.silo.tv.ui.theme.SiloOnSurface
import org.siloserver.silo.tv.ui.theme.SiloOpsAlignedPlatformStyle
import org.siloserver.silo.tv.ui.theme.SiloOpsButtonShape
import org.siloserver.silo.tv.ui.theme.SiloOpsCardShape
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.SiloPeachBright
import org.siloserver.silo.tv.ui.theme.SiloSecondaryText
import org.siloserver.silo.tv.ui.theme.TvPerformanceProfile
import java.time.LocalDate
import java.util.Locale

private enum class WhisperIndexTab(val label: String) {
    All("All"),
    KnownFor("Known For"),
    InLibrary("In Library"),
    Movies("Movies"),
    Series("Series"),
    Request("Request"),
}

private data class ResolvedCreditLogo(
    val data: Any?,
    val cacheKey: String,
    val isKnown: Boolean,
)

/**
 * Obsidian Silk Filmography screen — Poster Stage + Visible Biography + Clearlogo Whisper Index.
 *
 * - **Backdrop**: Live-crossfading full-bleed artwork of the currently focused credit behind
 *   warm obsidian cinema scrims.
 * - **Left Column (60%)**: Circular framed actor portrait & metadata header, visible expandable
 *   Biography card, fading champagne hairline divider, and the bottom Poster Stage featuring a
 *   framed 2:3 theatrical poster beside the focused title's Clearlogo, character role, status,
 *   synopsis, and primary Open / Request CTA.
 * - **Right Column (40%)**: Clean underline tabs (`All · Known For · In Library · Movies ·
 *   Series · Request`) above a stealth-luxury Whisper Index where every row displays its
 *   theatrical Clearlogo (falling back seamlessly to typography), year, role/rating, and
 *   minimal `✓` / `+ REQ` availability indicator, highlighted with a brushed-champagne edge.
 */
@Composable
fun TvPersonDetailScreen(
    personId: Long,
    onOpenItemDetail: (contentId: String) -> Unit,
    onOpenRequestDetail: (mediaType: String, tmdbId: Int) -> Unit = { _, _ -> },
    onBack: () -> Unit,
    viewModel: TvPersonDetailViewModel = koinViewModel(
        key = "person-$personId",
        parameters = { parametersOf(personId) },
    ),
) {
    val state by viewModel.uiState.collectAsState()

    BackHandler(enabled = true) { onBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground),
    ) {
        when {
            state.isLoading && state.person == null -> TvLoadingScreen(
                modifier = Modifier.background(DarkBackground),
            )
            state.error != null && state.person == null -> TvErrorScreen(
                message = state.error!!.text(),
                onRetry = viewModel::reload,
                modifier = Modifier.background(DarkBackground),
            )
            state.person != null -> TvPersonPosterStageContent(
                person = state.person!!,
                state = state,
                onFilterSelected = viewModel::applyFilter,
                onLibraryFilterSelected = viewModel::applyLibraryFilter,
                onLoadMore = viewModel::loadMoreIfNeeded,
                onRetryItems = viewModel::retryItems,
                onRequestCreditLogo = viewModel::prefetchCreditLogo,
                onRequestExternalDetail = viewModel::prefetchExternalDetail,
                onOpenItemDetail = onOpenItemDetail,
                onOpenRequestDetail = onOpenRequestDetail,
            )
        }
    }
}

@Composable
private fun TvPersonPosterStageContent(
    person: Person,
    state: TvPersonDetailUiState,
    onFilterSelected: (TvPersonMediaFilter) -> Unit,
    onLibraryFilterSelected: (TvPersonLibraryFilter) -> Unit,
    onLoadMore: () -> Unit,
    onRetryItems: () -> Unit,
    onRequestCreditLogo: (String) -> Unit,
    onRequestExternalDetail: (String, Int) -> Unit,
    onOpenItemDetail: (contentId: String) -> Unit,
    onOpenRequestDetail: (mediaType: String, tmdbId: Int) -> Unit,
) {
    val selectedTabFocusRequester = remember { FocusRequester() }
    val firstRowFocusRequester = remember { FocusRequester() }
    val restoreRowFocusRequester = remember { FocusRequester() }
    val ctaFocusRequester = remember { FocusRequester() }
    val bioFocusRequester = remember { FocusRequester() }

    var activeTab by remember(person.id) { mutableStateOf(WhisperIndexTab.All) }
    var lastRefocusedTab by remember(person.id) { mutableStateOf(WhisperIndexTab.All) }
    var tabRowHasFocus by remember { mutableStateOf(false) }
    var listHasFocus by remember { mutableStateOf(false) }
    var initialFocusApplied by remember(person.id) { mutableStateOf(false) }
    var showFullBio by remember(person.id) { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val cleanedBio = remember(person.bio) { cleanPersonBio(person.bio) }
    val hasBio = cleanedBio != null

    val allMergedForMediaTab = remember(
        state.items,
        state.externalCredits,
        state.externalDetails,
        state.selectedFilter,
    ) {
        state.allMergedForMediaTab
    }

    val displayedCredits = remember(
        allMergedForMediaTab,
        state.selectedLibraryFilter,
        activeTab,
    ) {
        val base = allMergedForMediaTab.filter { credit ->
            when (state.selectedLibraryFilter) {
                TvPersonLibraryFilter.All -> true
                TvPersonLibraryFilter.InLibrary -> credit.inLibrary
                TvPersonLibraryFilter.External -> !credit.inLibrary
            }
        }
        if (activeTab == WhisperIndexTab.KnownFor) {
            base.sortedByDescending { creditKnownForScore(it) }
        } else {
            base
        }
    }

    val inLibraryCount = remember(allMergedForMediaTab, state.libraryCreditCount) {
        allMergedForMediaTab.count { it.inLibrary }.coerceAtLeast(state.libraryCreditCount)
    }
    val totalCount = remember(allMergedForMediaTab, state.totalItems) {
        allMergedForMediaTab.size.coerceAtLeast(state.totalItems)
    }
    val requestableCount = (totalCount - inLibraryCount).coerceAtLeast(0)

    val availableTabs = remember(
        state.availableFilters,
        inLibraryCount,
        requestableCount,
        totalCount,
    ) {
        buildList {
            add(WhisperIndexTab.All)
            if (totalCount >= 4) add(WhisperIndexTab.KnownFor)
            if (inLibraryCount > 0 && requestableCount > 0) add(WhisperIndexTab.InLibrary)
            if (TvPersonMediaFilter.Movies in state.availableFilters) add(WhisperIndexTab.Movies)
            if (TvPersonMediaFilter.Series in state.availableFilters) add(WhisperIndexTab.Series)
            if (requestableCount > 0) add(WhisperIndexTab.Request)
        }
    }

    val selectWhisperTab: (WhisperIndexTab) -> Unit = { tab ->
        activeTab = tab
        when (tab) {
            WhisperIndexTab.All, WhisperIndexTab.KnownFor -> {
                onFilterSelected(TvPersonMediaFilter.All)
                onLibraryFilterSelected(TvPersonLibraryFilter.All)
            }
            WhisperIndexTab.InLibrary -> {
                onFilterSelected(TvPersonMediaFilter.All)
                onLibraryFilterSelected(TvPersonLibraryFilter.InLibrary)
            }
            WhisperIndexTab.Movies -> {
                onFilterSelected(TvPersonMediaFilter.Movies)
                onLibraryFilterSelected(TvPersonLibraryFilter.All)
            }
            WhisperIndexTab.Series -> {
                onFilterSelected(TvPersonMediaFilter.Series)
                onLibraryFilterSelected(TvPersonLibraryFilter.All)
            }
            WhisperIndexTab.Request -> {
                onFilterSelected(TvPersonMediaFilter.All)
                onLibraryFilterSelected(TvPersonLibraryFilter.External)
            }
        }
    }

    var focusedCreditKey by remember(person.id, activeTab) {
        mutableStateOf<String?>(null)
    }
    LaunchedEffect(displayedCredits) {
        if (focusedCreditKey == null && displayedCredits.isNotEmpty()) {
            focusedCreditKey = displayedCredits.first().key
        } else if (focusedCreditKey != null && displayedCredits.none { it.key == focusedCreditKey }) {
            focusedCreditKey = displayedCredits.firstOrNull()?.key
        }
    }

    val creditKeys = remember(displayedCredits) { displayedCredits.map { it.key } }
    val restoration = rememberTvFlatReturnRestoration(
        itemIds = creditKeys,
        hasMore = state.hasMore,
        isLoadingMore = state.isLoadingItems,
        errorMessage = state.pagingError?.text(),
        surfaceKey = "person-${person.id}-${activeTab.name}",
        onLoadMore = onLoadMore,
        scrollToItem = { idx -> listState.scrollToItem((idx - 1).coerceAtLeast(0)) },
        requestFocus = restoreRowFocusRequester::requestFocus,
        onRestored = {},
        focusFirstItemWithoutTarget = false,
    )

    LaunchedEffect(displayedCredits.isNotEmpty(), state.isLoadingItems) {
        if (initialFocusApplied || restoration.isReturning) return@LaunchedEffect
        if (displayedCredits.isNotEmpty()) {
            delay(80)
            requestFocusUntilObserved(
                maxAttempts = TvContentInitialFocusMaxAttempts,
                awaitAttempt = { withFrameNanos { } },
                requestFocus = firstRowFocusRequester::requestFocus,
                isFocused = { listHasFocus },
            )
            initialFocusApplied = true
        } else if (!state.isLoadingItems && !state.isLoadingExternal) {
            delay(80)
            requestFocusUntilObserved(
                maxAttempts = TvContentInitialFocusMaxAttempts,
                awaitAttempt = { withFrameNanos { } },
                requestFocus = selectedTabFocusRequester::requestFocus,
                isFocused = { tabRowHasFocus },
            )
            initialFocusApplied = true
        }
    }

    LaunchedEffect(activeTab) {
        if (activeTab == lastRefocusedTab) return@LaunchedEffect
        lastRefocusedTab = activeTab
        listState.scrollToItem(0)
        requestFocusUntilObserved(
            maxAttempts = TvFrameRelocationMaxAttempts,
            awaitAttempt = { withFrameNanos { } },
            requestFocus = selectedTabFocusRequester::requestFocus,
            isFocused = { tabRowHasFocus },
        )
    }

    val previewCredit = remember(focusedCreditKey, displayedCredits) {
        displayedCredits.firstOrNull { it.key == focusedCreditKey }
            ?: displayedCredits.firstOrNull()
    }

    LaunchedEffect(previewCredit?.key) {
        when (previewCredit) {
            is TvFilmographyCredit.InLibrary -> onRequestCreditLogo(previewCredit.item.contentId)
            is TvFilmographyCredit.External -> onRequestExternalDetail(
                previewCredit.credit.mediaType,
                previewCredit.credit.tmdbId,
            )
            null -> Unit
        }
    }

    // Prewarm trimmed clearlogos into Coil's memory cache so spotlight & rows render crisply.
    val context = LocalContext.current
    val enqueuedLogoUrls = remember(person.id) { mutableSetOf<String>() }
    LaunchedEffect(state.creditLogos, state.externalDetails, state.externalLogos) {
        val loader = context.imageLoader
        val urls = buildList {
            addAll(state.creditLogos.values)
            addAll(state.externalDetails.values.map { it?.logoUrl })
            addAll(state.externalLogos.values.map { it?.fallbackUrl })
        }
        urls.forEach { url ->
            if (!url.isNullOrBlank() && enqueuedLogoUrls.add(url)) {
                loader.enqueue(
                    ImageRequest.Builder(context)
                        .data(url)
                        .trimTransparentLogo()
                        .build(),
                )
            }
        }
    }

    val openCreditAction: (TvFilmographyCredit) -> Unit = { credit ->
        when (credit) {
            is TvFilmographyCredit.InLibrary -> onOpenItemDetail(credit.item.contentId)
            is TvFilmographyCredit.External -> {
                val libraryId = credit.resolvedLibraryContentId
                if (libraryId != null) {
                    onOpenItemDetail(libraryId)
                } else {
                    onOpenRequestDetail(credit.credit.mediaType, credit.credit.tmdbId)
                }
            }
        }
    }

    val hasPreviewAction = previewCredit != null && (
        previewCredit is TvFilmographyCredit.InLibrary ||
            (previewCredit is TvFilmographyCredit.External && previewCredit.credit.tmdbId > 0)
        )

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Live crossfading cinema backdrop of the focused title
        FilmographyLiveBackdrop(credit = previewCredit)

        // 2. Two-column Obsidian Silk stage: Left Poster Stage + Bio (60.5%) | Right Whisper Index (39.5%)
        Row(modifier = Modifier.fillMaxSize()) {
            // ---- LEFT COLUMN: Actor Identity + Visible Bio + Poster Stage ----
            Column(
                modifier = Modifier
                    .weight(0.605f)
                    .fillMaxHeight()
                    .padding(start = 48.dp, end = 40.dp, top = 32.dp, bottom = 34.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    ActorIdentityHeader(
                        person = person,
                        department = state.department,
                        inLibraryCount = inLibraryCount,
                        requestableCount = requestableCount,
                    )

                    if (cleanedBio != null) {
                        TvVisibleBiographyCard(
                            bio = cleanedBio,
                            focusRequester = bioFocusRequester,
                            onOpenFullBio = { showFullBio = true },
                            onMoveDown = if (hasPreviewAction) {
                                { runCatching { ctaFocusRequester.requestFocus() } }
                            } else null,
                            onMoveRight = {
                                if (displayedCredits.isNotEmpty()) {
                                    runCatching { firstRowFocusRequester.requestFocus() }
                                } else {
                                    runCatching { selectedTabFocusRequester.requestFocus() }
                                }
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Subtle fading champagne hairline divider
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                0.0f to SiloPeach.copy(alpha = 0.26f),
                                0.78f to OpsBorderSubtle,
                                1.0f to Color.Transparent,
                            ),
                        ),
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Bottom-Left Poster Stage (Framed 2:3 Poster + Clearlogo + Synopsis + CTA)
                val spotlightLogo = resolveCreditLogo(previewCredit, state)
                FocusedPosterStage(
                    credit = previewCredit,
                    resolvedLogo = spotlightLogo,
                    isLoading = state.isLoadingItems && displayedCredits.isEmpty(),
                    ctaFocusRequester = ctaFocusRequester,
                    onOpenCredit = { previewCredit?.let(openCreditAction) },
                    onMoveUp = if (hasBio) {
                        { bioFocusRequester.claimFocusOrReport("person_bio", "cta_up") }
                    } else null,
                    onMoveRight = {
                        if (displayedCredits.isNotEmpty()) {
                            runCatching { firstRowFocusRequester.requestFocus() }
                        } else {
                            runCatching { selectedTabFocusRequester.requestFocus() }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Whisper-thin vertical separator
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(OpsBorderSubtle),
            )

            // ---- RIGHT COLUMN: Clean Underline Tabs + Clearlogo Whisper Index ----
            Column(
                modifier = Modifier
                    .weight(0.395f)
                    .fillMaxHeight()
                    .padding(start = 24.dp, end = 38.dp, top = 30.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Clean underline tabs (no boxed pill chrome)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .onFocusChanged { tabRowHasFocus = it.hasFocus }
                        .focusGroup(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    availableTabs.forEachIndexed { idx, tab ->
                        val isSelected = tab == activeTab
                        WhisperUnderlineTab(
                            label = tab.label,
                            selected = isSelected,
                            onClick = { selectWhisperTab(tab) },
                            onMoveDown = {
                                if (displayedCredits.isNotEmpty()) {
                                    runCatching { firstRowFocusRequester.requestFocus() }
                                }
                            },
                            onMoveLeftAtStart = if (idx == 0) {
                                {
                                    when {
                                        hasBio -> bioFocusRequester.claimFocusOrReport("person_bio", "tab_left")
                                        hasPreviewAction -> runCatching { ctaFocusRequester.requestFocus() }
                                    }
                                }
                            } else null,
                            modifier = if (isSelected) {
                                Modifier.focusRequester(selectedTabFocusRequester)
                            } else {
                                Modifier
                            },
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(OpsBorderSubtle),
                )

                // Scrollable Clearlogo Whisper Index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onFocusChanged { listHasFocus = it.hasFocus },
                ) {
                    when {
                        state.isLoadingItems && displayedCredits.isEmpty() -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(CommonR.string.person_filmography).uppercase(Locale.getDefault()) + "…",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.5.sp,
                                    letterSpacing = 1.5.sp,
                                    color = OpsMuted,
                                )
                            }
                        }

                        state.pagingError != null && displayedCredits.isEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = state.pagingError.text(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OpsMuted,
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = onRetryItems,
                                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = stringResource(CommonR.string.common_retry),
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        }

                        displayedCredits.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.TopStart,
                            ) {
                                Text(
                                    text = stringResource(CommonR.string.person_emptyGrid).uppercase(Locale.getDefault()),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.5.sp,
                                    letterSpacing = 1.4.sp,
                                    color = OpsMuted,
                                )
                            }
                        }

                        else -> {
                            key(activeTab) {
                                LazyColumn(
                                    state = listState,
                                    contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    itemsIndexed(
                                        items = displayedCredits,
                                        key = { idx, credit -> "${credit.key}_$idx" },
                                        contentType = { _, _ -> "whisper-credit-row" },
                                    ) { idx, credit ->
                                        val isRestoreTarget = restoration.requesterItemIndex == idx
                                        if (isRestoreTarget) {
                                            DisposableEffect(credit.key) {
                                                restoration.onRequesterAttached(credit.key)
                                                onDispose { restoration.onRequesterAttached(null) }
                                            }
                                        }

                                        // Hydrate logo on-demand when a row enters the viewport beyond the initial batch.
                                        LaunchedEffect(credit.key) {
                                            when (credit) {
                                                is TvFilmographyCredit.InLibrary -> {
                                                    if (!state.creditLogos.containsKey(credit.item.contentId)) {
                                                        onRequestCreditLogo(credit.item.contentId)
                                                    }
                                                }
                                                is TvFilmographyCredit.External -> {
                                                    val extKey = externalDetailKey(credit.credit.mediaType, credit.credit.tmdbId)
                                                    if (!state.externalLogos.containsKey(extKey) &&
                                                        credit.detail?.logoUrl.isNullOrBlank()
                                                    ) {
                                                        onRequestExternalDetail(credit.credit.mediaType, credit.credit.tmdbId)
                                                    }
                                                }
                                            }
                                        }

                                        val rowLogo = resolveCreditLogo(credit, state)
                                        val rowModifier = Modifier
                                            .then(if (idx == 0) Modifier.focusRequester(firstRowFocusRequester) else Modifier)
                                            .then(if (isRestoreTarget) Modifier.focusRequester(restoreRowFocusRequester) else Modifier)

                                        WhisperClearlogoRow(
                                            credit = credit,
                                            resolvedLogo = rowLogo,
                                            isFirstRow = idx == 0,
                                            onFocused = { focused ->
                                                if (focused) {
                                                    focusedCreditKey = credit.key
                                                    restoration.onItemFocused(credit.key, idx)
                                                    if (state.hasMore && idx >= displayedCredits.lastIndex - 6) {
                                                        onLoadMore()
                                                    }
                                                } else {
                                                    restoration.onItemFocusLost(credit.key)
                                                }
                                            },
                                            onMoveUpFromFirst = {
                                                runCatching { selectedTabFocusRequester.requestFocus() }
                                            },
                                            onMoveLeft = when {
                                                hasPreviewAction -> {
                                                    { runCatching { ctaFocusRequester.requestFocus() } }
                                                }
                                                hasBio -> {
                                                    { bioFocusRequester.claimFocusOrReport("person_bio", "row_left") }
                                                }
                                                else -> null
                                            },
                                            onClick = {
                                                restoration.onItemClicked(itemId = credit.key, index = idx)
                                                openCreditAction(credit)
                                            },
                                            modifier = rowModifier,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFullBio && cleanedBio != null) {
        TvPersonBioDialog(
            personName = person.name,
            bio = cleanedBio,
            onDismiss = { showFullBio = false },
        )
        DisposableEffect(Unit) {
            onDispose {
                bioFocusRequester.claimFocusOrReport(
                    target = "person_bio",
                    action = "popup_dismissed",
                )
            }
        }
    }
}

// ============================================================================
// Logo & Artwork Resolution Helpers
// ============================================================================

@Composable
private fun resolveCreditLogo(
    credit: TvFilmographyCredit?,
    state: TvPersonDetailUiState,
): ResolvedCreditLogo {
    if (credit == null) return ResolvedCreditLogo(data = null, cacheKey = "", isKnown = true)
    return when (credit) {
        is TvFilmographyCredit.InLibrary -> {
            val pluginLogo = state.creditPluginLogos[credit.item.contentId]
            val localUrl = titleLogoUrl(state.creditLogos[credit.item.contentId])
            val bytes = pluginLogo?.imageBytes?.takeIf { it.isNotEmpty() }
            val fallbackUrl = titleLogoUrl(pluginLogo?.fallbackUrl)
            val data: Any? = bytes ?: localUrl ?: fallbackUrl
            val cacheKey = when {
                bytes != null -> pluginLogo.cacheKey
                !localUrl.isNullOrBlank() -> localUrl
                !fallbackUrl.isNullOrBlank() -> fallbackUrl
                else -> ""
            }
            val known = state.creditLogos.containsKey(credit.item.contentId)
            ResolvedCreditLogo(data = data, cacheKey = cacheKey, isKnown = known)
        }
        is TvFilmographyCredit.External -> {
            val extKey = externalDetailKey(credit.credit.mediaType, credit.credit.tmdbId)
            val pluginLogo = state.externalLogos[extKey]
            val bytes = pluginLogo?.imageBytes?.takeIf { it.isNotEmpty() }
            val detailLogo = titleLogoUrl(credit.detail?.logoUrl)
            val fallbackUrl = titleLogoUrl(pluginLogo?.fallbackUrl)
            val data: Any? = bytes ?: detailLogo ?: fallbackUrl
            val cacheKey = when {
                bytes != null -> pluginLogo.cacheKey
                !detailLogo.isNullOrBlank() -> detailLogo
                !fallbackUrl.isNullOrBlank() -> fallbackUrl
                else -> ""
            }
            val known = state.externalLogos.containsKey(extKey) || state.externalDetails.containsKey(extKey)
            ResolvedCreditLogo(data = data, cacheKey = cacheKey, isKnown = known)
        }
    }
}

private fun creditPosterUrl(credit: TvFilmographyCredit): String? = when (credit) {
    is TvFilmographyCredit.InLibrary -> credit.item.posterUrl ?: credit.item.seriesPosterUrl ?: credit.item.backdropUrl
    is TvFilmographyCredit.External -> requestPosterUrl(credit.detail?.posterPath ?: credit.credit.posterPath)
}

private fun creditBackdropUrl(credit: TvFilmographyCredit?): String? = when (credit) {
    is TvFilmographyCredit.InLibrary -> credit.item.backdropUrl ?: credit.item.seriesBackdropUrl ?: credit.item.posterUrl
    is TvFilmographyCredit.External -> requestBackdropUrl(credit.detail?.backdropPath ?: credit.credit.backdropPath)
        ?: requestPosterUrl(credit.detail?.posterPath ?: credit.credit.posterPath)
    null -> null
}

private fun creditKnownForScore(credit: TvFilmographyCredit): Double {
    val libBonus = if (credit.inLibrary) 3.0 else 0.0
    val rating = when (credit) {
        is TvFilmographyCredit.InLibrary -> credit.item.ratingImdb ?: credit.item.ratingTmdb ?: 0.0
        is TvFilmographyCredit.External -> credit.detail?.voteAverage ?: credit.credit.voteAverage ?: 0.0
    }
    val popularity = when (credit) {
        is TvFilmographyCredit.InLibrary -> 8.0
        is TvFilmographyCredit.External -> credit.credit.popularity.coerceIn(0.0, 120.0) / 10.0
    }
    return libBonus + rating * 1.4 + popularity
}

// ============================================================================
// Full-Bleed Live Crossfading Backdrop
// ============================================================================

@Composable
private fun FilmographyLiveBackdrop(credit: TvFilmographyCredit?) {
    val backdropUrl = remember(credit?.key, (credit as? TvFilmographyCredit.External)?.detail?.backdropPath) {
        creditBackdropUrl(credit)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground),
    ) {
        if (TvPerformanceProfile.lowPowerMode) {
            if (!backdropUrl.isNullOrBlank()) {
                AsyncImage(
                    model = backdropUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0.38f),
                )
            }
        } else {
            Crossfade(
                targetState = backdropUrl,
                animationSpec = tween(durationMillis = 380),
                label = "filmographyLiveBackdrop",
            ) { url ->
                if (!url.isNullOrBlank()) {
                    AsyncImage(
                        model = url,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(0.44f),
                    )
                }
            }
        }

        // Left-to-right obsidian cinema scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to DarkBackground.copy(alpha = 0.92f),
                        0.48f to DarkBackground.copy(alpha = 0.72f),
                        0.64f to DarkBackground.copy(alpha = 0.90f),
                        1.0f to DarkBackground.copy(alpha = 0.98f),
                    ),
                ),
        )

        // Vertical cinema scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to DarkBackground.copy(alpha = 0.60f),
                        0.44f to DarkBackground.copy(alpha = 0.42f),
                        0.80f to DarkBackground.copy(alpha = 0.90f),
                        1.0f to DarkBackground,
                    ),
                ),
        )

        // Subtle warm champagne studio rim glow top-left
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(SiloPeach.copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(160f, 90f),
                        radius = 640f,
                    ),
                ),
        )
    }
}

// ============================================================================
// Left Column — Actor Header + Visible Biography Card + Poster Stage
// ============================================================================

@Composable
private fun ActorIdentityHeader(
    person: Person,
    department: String?,
    inLibraryCount: Int,
    requestableCount: Int,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(DarkSurfaceElevated)
                .border(1.5.dp, SiloPeach.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (!person.photoUrl.isNullOrBlank()) {
                ThumbhashImage(
                    url = person.photoUrl,
                    thumbhash = person.photoThumbhash,
                    contentDescription = person.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(
                    text = person.initials(),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SiloPeach.copy(alpha = 0.80f),
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = person.name,
                color = SiloOnSurface,
                fontWeight = FontWeight.Bold,
                fontSize = 29.sp,
                lineHeight = 32.sp,
                letterSpacing = (-0.5).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            val badges = personMetadataBadges(person, todayIso = LocalDate.now().toString())
            val metaBits = buildList {
                department?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it.uppercase(Locale.getDefault())) }
                badges.take(2).forEach { add(it.text().uppercase(Locale.getDefault())) }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (metaBits.isNotEmpty()) {
                    Text(
                        text = metaBits.joinToString(" · "),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp,
                        letterSpacing = 1.0.sp,
                        color = SiloPeach.copy(alpha = 0.76f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                if (inLibraryCount > 0) {
                    InlineAvailabilityStat(dotColor = OpsGreen, label = "$inLibraryCount READY")
                }
                if (requestableCount > 0) {
                    InlineAvailabilityStat(dotColor = SiloPeach, label = "$requestableCount REQUEST")
                }
            }
        }
    }
}

@Composable
private fun InlineAvailabilityStat(
    dotColor: Color,
    label: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            fontSize = 9.5.sp,
            letterSpacing = 0.8.sp,
            color = SiloOnSurface.copy(alpha = 0.76f),
            maxLines = 1,
        )
    }
}

@Composable
private fun TvVisibleBiographyCard(
    bio: String,
    focusRequester: FocusRequester,
    onOpenFullBio: () -> Unit,
    onMoveDown: (() -> Unit)?,
    onMoveRight: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val cardShape = RoundedCornerShape(16.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(if (isFocused) SiloPeach.copy(alpha = 0.12f) else DarkSurface.copy(alpha = 0.54f))
            .border(
                width = 1.dp,
                color = if (isFocused) SiloPeach.copy(alpha = 0.45f) else OpsBorderSubtle,
                shape = cardShape,
            )
            .focusRequester(focusRequester)
            .onPreviewKeyEvent { ev ->
                when {
                    ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionRight -> {
                        onMoveRight()
                        true
                    }
                    ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionDown && onMoveDown != null -> {
                        onMoveDown()
                        true
                    }
                    else -> false
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onOpenFullBio,
            )
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "BIOGRAPHY",
                fontFamily = FontFamily.Monospace,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp,
                color = SiloPeach,
            )
            Text(
                text = "SELECT FOR FULL BIO →",
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.0.sp,
                color = if (isFocused) SiloPeachBright else OpsMuted.copy(alpha = 0.62f),
            )
        }
        Text(
            text = bio,
            fontSize = 13.sp,
            lineHeight = 19.5.sp,
            color = if (isFocused) SiloOnSurface.copy(alpha = 0.94f) else SiloOnSurface.copy(alpha = 0.80f),
            maxLines = 5,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun FocusedPosterStage(
    credit: TvFilmographyCredit?,
    resolvedLogo: ResolvedCreditLogo,
    isLoading: Boolean,
    ctaFocusRequester: FocusRequester,
    onOpenCredit: () -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveRight: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (credit == null) {
        Box(
            modifier = modifier.height(216.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (!isLoading) {
                Text(
                    text = stringResource(CommonR.string.person_emptyGrid),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OpsMuted,
                )
            }
        }
        return
    }

    val isSeries = credit.mediaType.lowercase(Locale.US) in setOf("series", "show", "tv", "tv_show")
    val mediaLabel = if (isSeries) "Series" else "Movie"

    val runtime: Int?
    val ratingPrimary: Double?
    val synopsis: String
    val ctaLabel: String?
    val isInLibrary: Boolean

    when (credit) {
        is TvFilmographyCredit.InLibrary -> {
            val item = credit.item
            runtime = item.runtime
            ratingPrimary = item.ratingImdb ?: item.ratingTmdb
            synopsis = item.overview?.trim().orEmpty().ifEmpty { "Ready to stream in your Silo library." }
            ctaLabel = if (isSeries) "Open Series" else "Open Movie"
            isInLibrary = true
        }
        is TvFilmographyCredit.External -> {
            val detail = credit.detail
            runtime = detail?.runtime
            ratingPrimary = detail?.voteAverage?.takeIf { it > 0.0 } ?: credit.credit.voteAverage
            synopsis = detail?.overview?.trim()?.takeIf { it.isNotEmpty() }
                ?: credit.credit.overview.takeIf { it.isNotBlank() }
                ?: "Available on TMDB — select to view details, trailers, or request."
            isInLibrary = credit.inLibrary
            ctaLabel = when {
                isInLibrary -> if (isSeries) "Open Series" else "Open Movie"
                credit.credit.tmdbId > 0 -> "Request Title"
                else -> null
            }
        }
    }

    val eyebrowParts = buildList {
        credit.roleText.takeIf { it.isNotBlank() }?.let { add(it.uppercase(Locale.US)) }
        if (credit.year > 0) add(credit.year.toString()) else add("TBA")
        if (ratingPrimary != null && ratingPrimary > 0.0) {
            add("★ ${String.format(Locale.US, "%.1f", ratingPrimary)}")
        }
    }.joinToString("  ·  ")

    val runtimeText = runtime?.takeIf { it > 0 }?.let { mins ->
        val h = mins / 60
        val m = mins % 60
        if (h > 0) "${h}h ${m}m" else "${m}m"
    }

    val posterUrl = remember(credit.key, (credit as? TvFilmographyCredit.External)?.detail?.posterPath) {
        creditPosterUrl(credit)
    }
    val posterThumbhash = (credit as? TvFilmographyCredit.InLibrary)?.item?.posterThumbhash

    Row(
        modifier = modifier.height(216.dp),
        horizontalArrangement = Arrangement.spacedBy(22.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        // Framed 2:3 Theatrical Poster
        Box(
            modifier = Modifier
                .width(144.dp)
                .height(216.dp)
                .clip(SiloOpsCardShape)
                .background(DarkSurfaceElevated)
                .border(1.dp, Color(0xFFFFF5E6).copy(alpha = 0.22f), SiloOpsCardShape),
            contentAlignment = Alignment.Center,
        ) {
            if (!posterUrl.isNullOrBlank()) {
                if (credit is TvFilmographyCredit.InLibrary) {
                    ThumbhashImage(
                        url = posterUrl,
                        thumbhash = posterThumbhash,
                        contentDescription = credit.title,
                        contentScale = ContentScale.Crop,
                        decodeSizePx = 320,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    AsyncImage(
                        model = posterUrl,
                        contentDescription = credit.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            } else {
                Text(
                    text = credit.title,
                    color = SiloPeach.copy(alpha = 0.80f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        // Right of Poster: Eyebrow + 60dp Clearlogo + Availability + 2-Line Synopsis + Primary CTA
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.Bottom,
        ) {
            Text(
                text = eyebrowParts,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                fontSize = 10.sp,
                letterSpacing = 1.2.sp,
                color = SiloPeach,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(6.dp))

            FilmographyClearlogo(
                title = credit.title,
                creditKey = credit.key,
                resolvedLogo = resolvedLogo,
                slotHeight = 60.dp,
                maxWidth = 380.dp,
                fallbackFontSize = if (credit.title.length > 30) 24.sp else 30.sp,
                fallbackFontWeight = FontWeight.ExtraBold,
                fallbackColor = SiloOnSurface,
                logoAlpha = 1f,
                maxFallbackLines = 2,
            )

            Spacer(modifier = Modifier.height(7.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (isInLibrary) OpsGreen else SiloPeach),
                )
                val infoLine = buildList {
                    add(if (isInLibrary) "In Your Library" else "Available to Request")
                    add(mediaLabel)
                    if (runtimeText != null) add(runtimeText)
                }.joinToString("  ·  ")
                Text(
                    text = infoLine,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = SiloSecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(7.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
                contentAlignment = Alignment.TopStart,
            ) {
                Text(
                    text = synopsis,
                    color = SiloOnSurface.copy(alpha = 0.78f),
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (ctaLabel != null) {
                val interactionSource = remember { MutableInteractionSource() }
                val isFocused by interactionSource.collectIsFocusedAsState()
                val restBg = if (isInLibrary) SiloPeachBright else SiloPeach
                val restInk = FocusedContent

                Surface(
                    onClick = onOpenCredit,
                    interactionSource = interactionSource,
                    shape = ClickableSurfaceDefaults.shape(SiloOpsButtonShape),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = restBg,
                        contentColor = restInk,
                        focusedContainerColor = FocusedContainer,
                        focusedContentColor = FocusedContent,
                        pressedContainerColor = FocusedContainer,
                        pressedContentColor = FocusedContent,
                    ),
                    scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
                    border = ClickableSurfaceDefaults.border(
                        border = Border(border = BorderStroke(1.dp, restBg.copy(alpha = 0.65f)), shape = SiloOpsButtonShape),
                        focusedBorder = Border(border = BorderStroke(1.5.dp, SiloPeachBright), shape = SiloOpsButtonShape),
                    ),
                    glow = ClickableSurfaceDefaults.glow(focusedGlow = Glow.None),
                    modifier = Modifier
                        .height(38.dp)
                        .focusRequester(ctaFocusRequester)
                        .onPreviewKeyEvent { ev ->
                            when {
                                ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionRight -> {
                                    onMoveRight()
                                    true
                                }
                                ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp && onMoveUp != null -> {
                                    onMoveUp()
                                    true
                                }
                                else -> false
                            }
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (isInLibrary) Icons.Filled.PlayArrow else Icons.Rounded.Add,
                            contentDescription = null,
                            tint = if (isFocused) FocusedContent else restInk,
                            modifier = Modifier.size(17.dp),
                        )
                        Text(
                            text = ctaLabel,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isFocused) FocusedContent else restInk,
                            maxLines = 1,
                            style = TextStyle(platformStyle = SiloOpsAlignedPlatformStyle),
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// Reusable Clearlogo Renderer (Spotlight + Whisper Index Rows)
// ============================================================================

@Composable
private fun FilmographyClearlogo(
    title: String,
    creditKey: String,
    resolvedLogo: ResolvedCreditLogo,
    slotHeight: Dp,
    maxWidth: Dp,
    fallbackFontSize: TextUnit,
    fallbackFontWeight: FontWeight,
    fallbackColor: Color,
    logoAlpha: Float,
    maxFallbackLines: Int,
) {
    val logoData = resolvedLogo.data
    val logoKey = resolvedLogo.cacheKey
    var logoReady by remember(creditKey, logoKey) { mutableStateOf(false) }
    var logoFailed by remember(creditKey, logoKey) { mutableStateOf(false) }
    var fallbackGraceElapsed by remember(creditKey) { mutableStateOf(false) }

    LaunchedEffect(creditKey, resolvedLogo.isKnown, logoKey) {
        fallbackGraceElapsed = false
        if (resolvedLogo.isKnown && logoData == null) {
            fallbackGraceElapsed = true
        } else {
            delay(200)
            fallbackGraceElapsed = true
        }
    }

    val showTextFallback = logoFailed ||
        (resolvedLogo.isKnown && logoData == null) ||
        (!logoReady && fallbackGraceElapsed)

    Box(
        modifier = Modifier
            .widthIn(max = maxWidth)
            .fillMaxWidth()
            .height(slotHeight),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (showTextFallback) {
            Text(
                text = title,
                color = fallbackColor,
                fontWeight = fallbackFontWeight,
                fontSize = fallbackFontSize,
                lineHeight = (fallbackFontSize.value + 3f).sp,
                letterSpacing = (-0.3).sp,
                maxLines = maxFallbackLines,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (logoData != null && !logoFailed) {
            val logoContext = LocalContext.current
            val logoRequest = remember(logoKey) {
                ImageRequest.Builder(logoContext)
                    .data(logoData)
                    .apply {
                        if (logoData is ByteArray && logoKey.isNotBlank()) {
                            memoryCacheKey(logoKey)
                        }
                    }
                    .trimTransparentLogo()
                    .build()
            }
            AsyncImage(
                model = logoRequest,
                contentDescription = title,
                contentScale = ContentScale.Fit,
                alignment = Alignment.CenterStart,
                onSuccess = { logoReady = true },
                onError = { logoFailed = true },
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (logoReady) logoAlpha else 0f),
            )
        }
    }
}

// ============================================================================
// Right Column — Clean Underline Tabs + Stealth Clearlogo Whisper Index
// ============================================================================

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun WhisperUnderlineTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onMoveDown: () -> Unit,
    onMoveLeftAtStart: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val textColor = when {
        isFocused -> SiloPeachBright
        selected -> SiloOnSurface
        else -> OpsMuted.copy(alpha = 0.56f)
    }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(6.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = textColor,
            focusedContainerColor = SiloPeach.copy(alpha = 0.14f),
            focusedContentColor = SiloPeachBright,
            pressedContainerColor = SiloPeach.copy(alpha = 0.18f),
            pressedContentColor = SiloPeachBright,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(border = BorderStroke(0.dp, Color.Transparent), shape = RoundedCornerShape(6.dp)),
            focusedBorder = Border(border = BorderStroke(0.dp, Color.Transparent), shape = RoundedCornerShape(6.dp)),
        ),
        glow = ClickableSurfaceDefaults.glow(focusedGlow = Glow.None),
        modifier = modifier.onPreviewKeyEvent { ev ->
            when {
                ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionDown -> {
                    onMoveDown()
                    true
                }
                ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionLeft && onMoveLeftAtStart != null -> {
                    onMoveLeftAtStart()
                    true
                }
                else -> false
            }
        },
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = if (selected || isFocused) FontWeight.SemiBold else FontWeight.Medium,
                color = textColor,
                maxLines = 1,
                style = TextStyle(platformStyle = SiloOpsAlignedPlatformStyle),
            )
            Box(
                modifier = Modifier
                    .width(if (selected || isFocused) 24.dp else 0.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isFocused) SiloPeachBright else SiloPeach),
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun WhisperClearlogoRow(
    credit: TvFilmographyCredit,
    resolvedLogo: ResolvedCreditLogo,
    isFirstRow: Boolean,
    onFocused: (Boolean) -> Unit,
    onMoveUpFromFirst: () -> Unit,
    onMoveLeft: (() -> Unit)?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    LaunchedEffect(isFocused) { onFocused(isFocused) }

    val rowShape = RoundedCornerShape(14.dp)
    val yearLabel = if (credit.year > 0) credit.year.toString() else "TBA"
    val rating = when (credit) {
        is TvFilmographyCredit.InLibrary -> credit.item.ratingImdb ?: credit.item.ratingTmdb
        is TvFilmographyCredit.External -> credit.detail?.voteAverage ?: credit.credit.voteAverage
    }
    val subLine = remember(credit.roleText, rating, credit.mediaType) {
        buildList {
            if (credit.roleText.isNotBlank()) {
                add(credit.roleText)
            } else {
                add(if (credit.mediaType.lowercase(Locale.US) in setOf("series", "show", "tv")) "Series" else "Movie")
            }
            if (rating != null && rating > 0.0) {
                add("★ ${String.format(Locale.US, "%.1f", rating)}")
            }
        }.joinToString(" · ")
    }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(rowShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = SiloOnSurface,
            focusedContainerColor = SiloPeach.copy(alpha = 0.12f),
            focusedContentColor = SiloOnSurface,
            pressedContainerColor = SiloPeach.copy(alpha = 0.18f),
            pressedContentColor = SiloOnSurface,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(border = BorderStroke(1.dp, Color.Transparent), shape = rowShape),
            focusedBorder = Border(border = BorderStroke(1.dp, SiloPeach.copy(alpha = 0.42f)), shape = rowShape),
        ),
        glow = ClickableSurfaceDefaults.glow(focusedGlow = Glow.None),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .whisperChampagneLeftEdge(visible = isFocused)
            .onPreviewKeyEvent { ev ->
                when {
                    isFirstRow && ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp -> {
                        onMoveUpFromFirst()
                        true
                    }
                    ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionLeft && onMoveLeft != null -> {
                        onMoveLeft()
                        true
                    }
                    else -> false
                }
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = yearLabel,
                fontFamily = FontFamily.Monospace,
                fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
                fontSize = 11.sp,
                color = if (isFocused) SiloPeach else OpsMuted.copy(alpha = 0.56f),
                maxLines = 1,
                modifier = Modifier.width(36.dp),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                FilmographyClearlogo(
                    title = credit.title,
                    creditKey = credit.key,
                    resolvedLogo = resolvedLogo,
                    slotHeight = if (isFocused) 28.dp else 24.dp,
                    maxWidth = 230.dp,
                    fallbackFontSize = 14.sp,
                    fallbackFontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
                    fallbackColor = if (isFocused) SiloOnSurface else SiloOnSurface.copy(alpha = 0.78f),
                    logoAlpha = if (isFocused) 1f else 0.74f,
                    maxFallbackLines = 1,
                )
                if (subLine.isNotBlank()) {
                    Text(
                        text = subLine,
                        fontSize = 11.sp,
                        color = if (isFocused) SiloSecondaryText else OpsMuted.copy(alpha = 0.56f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Box(
                modifier = Modifier.width(42.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                if (credit.inLibrary) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = OpsGreen,
                        modifier = Modifier.size(15.dp),
                    )
                } else {
                    Text(
                        text = "+ REQ",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.7.sp,
                        color = SiloPeach,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun Modifier.whisperChampagneLeftEdge(visible: Boolean): Modifier = drawWithContent {
    drawContent()
    if (!visible) return@drawWithContent
    val barW = 3.dp.toPx()
    val vInset = 10.dp.toPx().coerceAtMost(size.height * 0.24f)
    val barH = (size.height - vInset * 2f).coerceAtLeast(8.dp.toPx())
    drawRoundRect(
        color = SiloPeach,
        topLeft = Offset(0f, vInset),
        size = Size(barW, barH),
        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
    )
}

// ============================================================================
// Obsidian Silk Scrollable Biography Modal
// ============================================================================

@Composable
private fun TvPersonBioDialog(
    personName: String,
    bio: String,
    onDismiss: () -> Unit,
) {
    val focus = remember { FocusRequester() }
    var bioModalHasFocus by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val scrollScope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        delay(50)
        requestFocusUntilObserved(
            maxAttempts = TvContentInitialFocusMaxAttempts,
            awaitAttempt = { withFrameNanos { } },
            requestFocus = focus::requestFocus,
            isFocused = { bioModalHasFocus },
        )
    }
    Popup(
        alignment = Alignment.Center,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, dismissOnBackPress = true),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(TvDialogDefaults.Scrim),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.56f)
                    .fillMaxHeight(0.74f)
                    .tvDialogSurface()
                    .onPreviewKeyEvent { ev ->
                        when {
                            ev.type == KeyEventType.KeyUp &&
                                (ev.key == Key.Back || ev.key == Key.Escape ||
                                    ev.key == Key.DirectionCenter || ev.key == Key.Enter) -> {
                                onDismiss()
                                true
                            }
                            ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionDown -> {
                                scrollScope.launch {
                                    scrollState.animateScrollTo(
                                        (scrollState.value + 180).coerceAtMost(scrollState.maxValue),
                                    )
                                }
                                true
                            }
                            ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp -> {
                                scrollScope.launch {
                                    scrollState.animateScrollTo((scrollState.value - 180).coerceAtLeast(0))
                                }
                                true
                            }
                            else -> false
                        }
                    }
                    .padding(horizontal = 32.dp, vertical = 26.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "BIOGRAPHY  ·  ${personName.uppercase(Locale.getDefault())}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.4.sp,
                    color = SiloPeach,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(OpsBorderSubtle),
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(scrollState)
                        .focusRequester(focus)
                        .onFocusChanged { bioModalHasFocus = it.hasFocus }
                        .focusable(),
                ) {
                    Text(
                        text = bio,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 15.5.sp,
                            lineHeight = 23.sp,
                        ),
                        color = SiloOnSurface.copy(alpha = 0.88f),
                    )
                }
                Text(
                    text = "UP / DOWN TO SCROLL  ·  SELECT OR BACK TO CLOSE",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.5.sp,
                    letterSpacing = 1.1.sp,
                    color = OpsMuted.copy(alpha = 0.70f),
                )
            }
        }
    }
}

private fun Person.initials(): String {
    val letters = name
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .mapNotNull { it.firstOrNull() }
        .joinToString("")
        .uppercase()
    return letters.ifEmpty { "?" }
}

private fun cleanPersonBio(raw: String?): String? {
    var text = raw?.trim().orEmpty()
    val attributionIndex = text.indexOf(
        "Description above from the Wikipedia",
        ignoreCase = true,
    )
    if (attributionIndex > 0) {
        text = text.substring(0, attributionIndex).trim()
    }
    if (text.endsWith("…") || text.endsWith("...")) {
        text = text.trimEnd { it == '.' || it == '…' || it.isWhitespace() }
        if (text.isNotEmpty() && text.last().isLetterOrDigit()) {
            text += "."
        }
    }
    return text.takeIf { it.isNotBlank() }
}
