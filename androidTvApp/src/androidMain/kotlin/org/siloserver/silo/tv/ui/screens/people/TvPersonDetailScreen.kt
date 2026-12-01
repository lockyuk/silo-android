package org.siloserver.silo.tv.ui.screens.people

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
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
import org.siloserver.silo.common.i18n.LocaleFormat
import org.siloserver.silo.common.i18n.text
import org.siloserver.silo.common.settings.titleLogoUrl
import org.siloserver.silo.common.ui.components.ThumbhashImage
import org.siloserver.silo.model.catalog.BrowseItem
import org.siloserver.silo.model.catalog.Person
import org.siloserver.silo.model.catalog.personMetadataBadges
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
import org.siloserver.silo.tv.ui.theme.DarkSurfaceElevated
import org.siloserver.silo.tv.ui.theme.OpsBorderIdle
import org.siloserver.silo.tv.ui.theme.OpsSurfaceTranslucent
import org.siloserver.silo.tv.ui.theme.SiloOnPeach
import org.siloserver.silo.tv.ui.theme.SiloOpsCompactButtonShape
import org.siloserver.silo.tv.ui.theme.SiloOpsPanelShape
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.siloOpsCornerNotch
import java.time.LocalDate
import java.util.Locale

private val FilmographyBg = Color(0xFF0B0D12)
private val FilmographyGlassPanel = Color(0xFF0E1117).copy(alpha = 0.94f)
private val FilmographyGlassBorder = Color.White.copy(alpha = 0.10f)
private val FilmographyMutedMono = Color(0xFF9AA7BB)
private val FilmographyDimMono = Color(0xFF8D99AB)
private val FilmographyBodyText = Color(0xFFD3DBEA)
private val FilmographyMetaText = Color(0xFFC9D3E3)
private val FilmographyDivider = Color.White.copy(alpha = 0.12f)
private val FilmographyActiveInk = Color(0xFF0B0D12)

private sealed class FilmographyEntry(val key: String) {
    data class YearHeader(val label: String, val position: Int) : FilmographyEntry("yr_${label}_$position")
    data class CreditRow(
        val credit: TvFilmographyCredit,
        val creditIndex: Int,
        val isFirstCredit: Boolean,
    ) : FilmographyEntry("${credit.key}_$creditIndex")
}

/**
 * Android TV Filmography / Person Detail surface — split-layout design matching
 * `silo-final`:
 *
 * - **Left column:** `FILMOGRAPHY` mono eyebrow, square portrait beside person
 *   name + birth/birthplace metadata + library counts, subtle divider, **live
 *   preview of the currently focused credit** (kicker, clearlogo/title, rating &
 *   genres, synopsis, library/request status pip), and expandable biography below.
 * - **Right column:** Floating smoked-glass rounded panel containing segmented
 *   media-type pill tabs (`All` / `Movies` / `Series` / …) above a scrollable
 *   year-grouped credit list mixing in-library (`✓`) and external TMDB credits
 *   (clickable into the Request / Dummy detail page).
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
            .background(FilmographyBg),
    ) {
        when {
            state.isLoading && state.person == null -> TvLoadingScreen(
                modifier = Modifier.background(FilmographyBg),
            )
            state.error != null && state.person == null -> TvErrorScreen(
                message = state.error!!.text(),
                onRetry = viewModel::reload,
                modifier = Modifier.background(FilmographyBg),
            )
            state.person != null -> TvPersonDetailSplitContent(
                person = state.person!!,
                state = state,
                onFilterSelected = viewModel::applyFilter,
                onLibraryFilterSelected = viewModel::applyLibraryFilter,
                onRoleFilterSelected = viewModel::applyRoleFilter,
                onLoadMore = viewModel::loadMoreIfNeeded,
                onRetryItems = viewModel::retryItems,
                onRequestCreditLogo = viewModel::prefetchCreditLogo,
                onRequestExternalDetail = viewModel::prefetchExternalDetail,
                onOpenItemDetail = onOpenItemDetail,
                onOpenRequestDetail = onOpenRequestDetail,
                onBack = onBack,
            )
        }
    }
}

@Composable
private fun TvPersonDetailSplitContent(
    person: Person,
    state: TvPersonDetailUiState,
    onFilterSelected: (TvPersonMediaFilter) -> Unit,
    onLibraryFilterSelected: (TvPersonLibraryFilter) -> Unit,
    onRoleFilterSelected: (TvPersonRoleFilter) -> Unit,
    onLoadMore: () -> Unit,
    onRetryItems: () -> Unit,
    onRequestCreditLogo: (String) -> Unit,
    onRequestExternalDetail: (String, Int) -> Unit,
    onOpenItemDetail: (contentId: String) -> Unit,
    onOpenRequestDetail: (mediaType: String, tmdbId: Int) -> Unit,
    onBack: () -> Unit,
) {
    val selectedFilterFocusRequester = remember { FocusRequester() }
    val firstCreditFocusRequester = remember { FocusRequester() }
    val ctaFocusRequester = remember { FocusRequester() }
    val bioFocusRequester = remember { FocusRequester() }
    val restoreItemFocusRequester = remember { FocusRequester() }

    var filterRowHasFocus by remember { mutableStateOf(false) }
    var listHasFocus by remember { mutableStateOf(false) }
    var lastRefocusedFilter by remember { mutableStateOf(state.selectedFilter) }
    var initialFocusApplied by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val hasBio = remember(person.bio) { cleanPersonBio(person.bio) != null }

    val allMergedForMediaTab = remember(
        state.items,
        state.externalCredits,
        state.externalDetails,
        state.selectedFilter,
    ) {
        state.allMergedForMediaTab
    }
    val mergedCredits = remember(
        allMergedForMediaTab,
        state.selectedLibraryFilter,
        state.selectedRoleFilter,
    ) {
        allMergedForMediaTab.filter { credit ->
            val libMatch = when (state.selectedLibraryFilter) {
                TvPersonLibraryFilter.All -> true
                TvPersonLibraryFilter.InLibrary -> credit.inLibrary
                TvPersonLibraryFilter.External -> !credit.inLibrary
            }
            val roleMatch = when (state.selectedRoleFilter) {
                TvPersonRoleFilter.All -> true
                TvPersonRoleFilter.Acting -> credit.isActing
                TvPersonRoleFilter.Crew -> credit.isCrew
            }
            libMatch && roleMatch
        }
    }

    // Live focused credit key drives the left-side preview panel & ambient backdrop.
    var focusedCreditKey by remember(person.id, state.selectedFilter) {
        mutableStateOf<String?>(null)
    }
    LaunchedEffect(mergedCredits) {
        if (focusedCreditKey == null && mergedCredits.isNotEmpty()) {
            focusedCreditKey = mergedCredits.first().key
        } else if (focusedCreditKey != null && mergedCredits.none { it.key == focusedCreditKey }) {
            focusedCreditKey = mergedCredits.firstOrNull()?.key
        }
    }

    // Build year-grouped entries with unique keys even if years are sparse or non-monotonic.
    val entries = remember(mergedCredits) {
        buildList {
            var lastYear: Int? = null
            mergedCredits.forEachIndexed { idx, credit ->
                val y = credit.year
                if (y != lastYear) {
                    add(FilmographyEntry.YearHeader(if (y > 0) y.toString() else "UPCOMING / TBA", idx))
                    lastYear = y
                }
                add(FilmographyEntry.CreditRow(credit = credit, creditIndex = idx, isFirstCredit = idx == 0))
            }
        }
    }
    val itemToEntryIndex = remember(entries) {
        buildMap {
            entries.forEachIndexed { entryIdx, entry ->
                if (entry is FilmographyEntry.CreditRow) {
                    put(entry.creditIndex, entryIdx)
                }
            }
        }
    }

    val creditKeys = remember(mergedCredits) { mergedCredits.map { it.key } }
    val restoration = rememberTvFlatReturnRestoration(
        itemIds = creditKeys,
        hasMore = state.hasMore,
        isLoadingMore = state.isLoadingItems,
        errorMessage = state.pagingError?.text(),
        surfaceKey = "person-${person.id}-${state.selectedFilter.name}",
        onLoadMore = onLoadMore,
        scrollToItem = { itemIndex ->
            val targetEntry = itemToEntryIndex[itemIndex] ?: 0
            listState.scrollToItem((targetEntry - 1).coerceAtLeast(0))
        },
        requestFocus = restoreItemFocusRequester::requestFocus,
        onRestored = {},
        focusFirstItemWithoutTarget = false,
    )

    LaunchedEffect(mergedCredits.isNotEmpty(), state.isLoadingItems, state.availableFilters.isNotEmpty()) {
        if (initialFocusApplied || restoration.isReturning) return@LaunchedEffect
        if (mergedCredits.isNotEmpty()) {
            delay(80)
            requestFocusUntilObserved(
                maxAttempts = TvContentInitialFocusMaxAttempts,
                awaitAttempt = { withFrameNanos { } },
                requestFocus = firstCreditFocusRequester::requestFocus,
                isFocused = { listHasFocus },
            )
            initialFocusApplied = true
        } else if (!state.isLoadingItems && !state.isLoadingExternal && state.availableFilters.isNotEmpty()) {
            delay(80)
            requestFocusUntilObserved(
                maxAttempts = TvContentInitialFocusMaxAttempts,
                awaitAttempt = { withFrameNanos { } },
                requestFocus = selectedFilterFocusRequester::requestFocus,
                isFocused = { filterRowHasFocus },
            )
            initialFocusApplied = true
        }
    }

    LaunchedEffect(state.selectedFilter) {
        if (state.selectedFilter == lastRefocusedFilter) return@LaunchedEffect
        lastRefocusedFilter = state.selectedFilter
        listState.scrollToItem(0)
        requestFocusUntilObserved(
            maxAttempts = TvFrameRelocationMaxAttempts,
            awaitAttempt = { withFrameNanos { } },
            requestFocus = selectedFilterFocusRequester::requestFocus,
            isFocused = { filterRowHasFocus },
        )
    }

    val previewCredit = mergedCredits.firstOrNull { it.key == focusedCreditKey }
        ?: mergedCredits.firstOrNull()
    val previewExtKey = (previewCredit as? TvFilmographyCredit.External)?.let {
        externalDetailKey(it.credit.mediaType, it.credit.tmdbId)
    }
    val previewFanartLogo: FanartPluginLogo? = when (previewCredit) {
        is TvFilmographyCredit.InLibrary -> state.creditPluginLogos[previewCredit.item.contentId]
        is TvFilmographyCredit.External -> previewExtKey?.let { state.externalLogos[it] }
        null -> null
    }
    val previewLogoKnown = when (previewCredit) {
        is TvFilmographyCredit.InLibrary -> state.creditLogos.containsKey(previewCredit.item.contentId)
        is TvFilmographyCredit.External -> {
            val extKey = externalDetailKey(previewCredit.credit.mediaType, previewCredit.credit.tmdbId)
            state.externalLogos.containsKey(extKey) || state.externalDetails.containsKey(extKey)
        }
        null -> false
    }
    val previewLogoUrl = when (previewCredit) {
        is TvFilmographyCredit.InLibrary -> state.creditLogos[previewCredit.item.contentId]
        is TvFilmographyCredit.External -> previewCredit.detail?.logoUrl?.takeIf { it.isNotBlank() }
            ?: previewFanartLogo?.fallbackUrl
        null -> null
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

    val displayedTotal = allMergedForMediaTab.size.coerceAtLeast(state.totalItems)
    val inLibraryCount = allMergedForMediaTab.count { it.inLibrary }.coerceAtLeast(state.libraryCreditCount)
    val externalCount = (displayedTotal - inLibraryCount).coerceAtLeast(0)
    val showLibraryFilter = remember(allMergedForMediaTab) {
        allMergedForMediaTab.any { it.inLibrary } && allMergedForMediaTab.any { !it.inLibrary }
    }
    val showRoleFilter = remember(allMergedForMediaTab) {
        allMergedForMediaTab.any { it.isActing } && allMergedForMediaTab.any { it.isCrew }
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
        // 1. Subtle ambient backdrop of the focused credit + obsidian-peach scrim
        FilmographyAmbientBackdrop(credit = previewCredit)

        // 2. Full-width top breadcrumb + status pill + Back pill, above two-column split
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = org.siloserver.silo.tv.ui.screens.detail.TvDetailHorizontalInset,
                    end = 40.dp,
                    top = org.siloserver.silo.tv.ui.components.TvPageBreadcrumbTopInset,
                    bottom = 24.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                org.siloserver.silo.tv.ui.components.TvPageBreadcrumb(
                    text = "${stringResource(CommonR.string.person_filmography)}  ·  ${person.name.uppercase(Locale.getDefault())}",
                )
                if (externalCount > 0) {
                    val liveTagShape = org.siloserver.silo.tv.ui.theme.SiloOpsCompactButtonShape
                    Box(
                        modifier = Modifier
                            .clip(liveTagShape)
                            .background(Color(0xE00E141D))
                            .border(1.dp, SiloPeach.copy(alpha = 0.50f), liveTagShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "LIVE TMDB",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp,
                            color = SiloPeach,
                            maxLines = 1,
                            style = androidx.compose.ui.text.TextStyle(platformStyle = org.siloserver.silo.tv.ui.theme.SiloOpsAlignedPlatformStyle),
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                org.siloserver.silo.tv.ui.components.TvHeroActionPill(
                    label = "← Back",
                    variant = org.siloserver.silo.tv.ui.components.TvPillVariant.Hollow,
                    heightOverride = 24.dp,
                    horizontalPaddingOverride = 10.dp,
                    onClick = onBack,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(28.dp),
                verticalAlignment = Alignment.Top,
            ) {
                // ---- LEFT COLUMN: Person identity + live credit preview + bio ----
                Column(
                    modifier = Modifier
                        .weight(0.46f)
                        .fillMaxHeight(),
                ) {

                PersonIdentityBlock(
                    person = person,
                    department = state.department,
                    totalCredits = displayedTotal,
                    inLibraryCount = inLibraryCount,
                    externalCount = externalCount,
                    hasMore = state.hasMore,
                )

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(FilmographyDivider),
                )

                Spacer(modifier = Modifier.height(14.dp))

                FocusedCreditPreviewBlock(
                    credit = previewCredit,
                    logoUrl = previewLogoUrl,
                    fanartLogo = previewFanartLogo,
                    logoKnown = previewLogoKnown,
                    isLoading = state.isLoadingItems && mergedCredits.isEmpty(),
                    ctaFocusRequester = ctaFocusRequester,
                    onOpenCredit = { previewCredit?.let(openCreditAction) },
                    onMoveRightFromCta = {
                        if (mergedCredits.isNotEmpty()) {
                            runCatching { firstCreditFocusRequester.requestFocus() }
                        } else {
                            runCatching { selectedFilterFocusRequester.requestFocus() }
                        }
                    },
                    onMoveDownFromCta = if (hasBio) {
                        { bioFocusRequester.claimFocusOrReport("person_bio", "cta_down") }
                    } else null,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.weight(1f, fill = true))
                Spacer(modifier = Modifier.height(10.dp))

                val bio = remember(person.bio) { cleanPersonBio(person.bio) }
                if (bio != null) {
                    TvExpandablePersonBio(
                        bio = bio,
                        focusRequester = bioFocusRequester,
                        onMoveUp = if (hasPreviewAction) {
                            { runCatching { ctaFocusRequester.requestFocus() } }
                        } else null,
                        onMoveRight = {
                            if (mergedCredits.isNotEmpty()) {
                                runCatching { firstCreditFocusRequester.requestFocus() }
                            } else {
                                runCatching { selectedFilterFocusRequester.requestFocus() }
                            }
                        },
                    )
                }
            }

            // ---- RIGHT COLUMN: Zero-shadow Silo Ops obsidian panel (.fpanel) ----
            val panelShape = org.siloserver.silo.tv.ui.theme.SiloOpsPanelShape
            Column(
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxHeight()
                    .clip(panelShape)
                    .background(FilmographyGlassPanel)
                    .border(width = 1.dp, color = FilmographyGlassBorder, shape = panelShape),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp)
                        .onFocusChanged { filterRowHasFocus = it.hasFocus }
                        .focusGroup(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .clip(org.siloserver.silo.tv.ui.theme.SiloOpsCompactButtonShape)
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, Color.White.copy(alpha = 0.10f), org.siloserver.silo.tv.ui.theme.SiloOpsCompactButtonShape)
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        state.availableFilters.forEachIndexed { index, filter ->
                            val isSelected = filter == state.selectedFilter
                            val attachRequester = isSelected ||
                                (index == 0 && state.selectedFilter !in state.availableFilters)
                            FilmographySegmentedTab(
                                label = stringResource(filter.title),
                                selected = isSelected,
                                onClick = { onFilterSelected(filter) },
                                onMoveDown = {
                                    if (mergedCredits.isNotEmpty()) {
                                        runCatching { firstCreditFocusRequester.requestFocus() }
                                    }
                                },
                                onMoveLeftAtStart = if (index == 0) {
                                    {
                                        when {
                                            hasPreviewAction -> runCatching { ctaFocusRequester.requestFocus() }
                                            hasBio -> bioFocusRequester.claimFocusOrReport("person_bio", "filter_left")
                                        }
                                    }
                                } else null,
                                modifier = if (attachRequester) {
                                    Modifier.focusRequester(selectedFilterFocusRequester)
                                } else {
                                    Modifier
                                },
                            )
                        }
                    }

                    if (showLibraryFilter) {
                        Row(
                            modifier = Modifier
                                .clip(org.siloserver.silo.tv.ui.theme.SiloOpsCompactButtonShape)
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(1.dp, Color.White.copy(alpha = 0.10f), org.siloserver.silo.tv.ui.theme.SiloOpsCompactButtonShape)
                                .padding(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            listOf(
                                TvPersonLibraryFilter.All to "All (${inLibraryCount + externalCount})",
                                TvPersonLibraryFilter.InLibrary to "In Lib ($inLibraryCount)",
                                TvPersonLibraryFilter.External to "External ($externalCount)",
                            ).forEach { (libFilter, lbl) ->
                                FilmographySegmentedTab(
                                    label = lbl,
                                    selected = state.selectedLibraryFilter == libFilter,
                                    compact = true,
                                    onClick = { onLibraryFilterSelected(libFilter) },
                                    onMoveDown = {
                                        if (mergedCredits.isNotEmpty()) {
                                            runCatching { firstCreditFocusRequester.requestFocus() }
                                        }
                                    },
                                    onMoveLeftAtStart = null,
                                )
                            }
                        }
                    }

                    if (showRoleFilter) {
                        Row(
                            modifier = Modifier
                                .clip(org.siloserver.silo.tv.ui.theme.SiloOpsCompactButtonShape)
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(1.dp, Color.White.copy(alpha = 0.10f), org.siloserver.silo.tv.ui.theme.SiloOpsCompactButtonShape)
                                .padding(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            listOf(
                                TvPersonRoleFilter.All to "All Roles",
                                TvPersonRoleFilter.Acting to "Acting",
                                TvPersonRoleFilter.Crew to "Crew",
                            ).forEach { (roleFilter, lbl) ->
                                FilmographySegmentedTab(
                                    label = lbl,
                                    selected = state.selectedRoleFilter == roleFilter,
                                    compact = true,
                                    onClick = { onRoleFilterSelected(roleFilter) },
                                    onMoveDown = {
                                        if (mergedCredits.isNotEmpty()) {
                                            runCatching { firstCreditFocusRequester.requestFocus() }
                                        }
                                    },
                                    onMoveLeftAtStart = null,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (!showLibraryFilter && !showRoleFilter) {
                        tvPersonFilmographyCountLabel(
                            total = displayedTotal,
                            loaded = mergedCredits.size,
                            hasMore = state.hasMore,
                        )?.let { countLabel ->
                            Text(
                                text = countLabel.uppercase(Locale.getDefault()),
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Medium,
                                fontSize = 10.sp,
                                letterSpacing = 1.1.sp,
                                color = FilmographyDimMono,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.07f)),
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onFocusChanged { listHasFocus = it.hasFocus },
                ) {
                    when {
                        state.isLoadingItems && mergedCredits.isEmpty() -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(CommonR.string.person_filmography).uppercase(Locale.getDefault()) + "…",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    letterSpacing = 1.4.sp,
                                    color = FilmographyDimMono,
                                )
                            }
                        }

                        state.pagingError != null && mergedCredits.isEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = state.pagingError.text(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = FilmographyMutedMono,
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = onRetryItems,
                                    contentPadding = PaddingValues(horizontal = 28.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = stringResource(CommonR.string.common_retry),
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        }

                        entries.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.TopStart,
                            ) {
                                Text(
                                    text = stringResource(CommonR.string.person_emptyGrid).uppercase(Locale.getDefault()),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    letterSpacing = 1.4.sp,
                                    color = FilmographyDimMono,
                                )
                            }
                        }

                        else -> {
                            key(state.selectedFilter, state.selectedLibraryFilter, state.selectedRoleFilter) {
                                LazyColumn(
                                    state = listState,
                                    contentPadding = PaddingValues(top = 6.dp, bottom = 20.dp),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    items(
                                        items = entries,
                                        key = { it.key },
                                        contentType = { entry ->
                                            when (entry) {
                                                is FilmographyEntry.YearHeader -> "year-header"
                                                is FilmographyEntry.CreditRow -> "credit-row"
                                            }
                                        },
                                    ) { entry ->
                                        when (entry) {
                                            is FilmographyEntry.YearHeader -> {
                                                FilmographyYearDivider(yearLabel = entry.label)
                                            }
                                            is FilmographyEntry.CreditRow -> {
                                                val isRestoreTarget =
                                                    restoration.requesterItemIndex == entry.creditIndex
                                                if (isRestoreTarget) {
                                                    DisposableEffect(entry.credit.key) {
                                                        restoration.onRequesterAttached(entry.credit.key)
                                                        onDispose { restoration.onRequesterAttached(null) }
                                                    }
                                                }
                                                val rowModifier = Modifier
                                                    .then(
                                                        if (entry.isFirstCredit) {
                                                            Modifier.focusRequester(firstCreditFocusRequester)
                                                        } else {
                                                            Modifier
                                                        },
                                                    )
                                                    .then(
                                                        if (isRestoreTarget) {
                                                            Modifier.focusRequester(restoreItemFocusRequester)
                                                        } else {
                                                            Modifier
                                                        },
                                                    )

                                                val onRowFocused = remember(entry.credit.key, entry.creditIndex, state.hasMore, mergedCredits.lastIndex) {
                                                    { focused: Boolean ->
                                                        if (focused) {
                                                            focusedCreditKey = entry.credit.key
                                                            restoration.onItemFocused(entry.credit.key, entry.creditIndex)
                                                            if (state.hasMore && entry.creditIndex >= mergedCredits.lastIndex - 8) {
                                                                onLoadMore()
                                                            }
                                                        } else {
                                                            restoration.onItemFocusLost(entry.credit.key)
                                                        }
                                                    }
                                                }
                                                val onRowClick = remember(entry.credit, entry.creditIndex, openCreditAction) {
                                                    {
                                                        restoration.onItemClicked(
                                                            itemId = entry.credit.key,
                                                            index = entry.creditIndex,
                                                        )
                                                        openCreditAction(entry.credit)
                                                    }
                                                }

                                                FilmographyCreditRow(
                                                    credit = entry.credit,
                                                    showMediaTypeTag = state.selectedFilter == TvPersonMediaFilter.All,
                                                    isFirstCredit = entry.isFirstCredit,
                                                    onFocused = onRowFocused,
                                                    onMoveUpFromFirst = {
                                                        runCatching { selectedFilterFocusRequester.requestFocus() }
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
                                                    onClick = onRowClick,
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
        }
        }
    }
}

// ============================================================================
// Ambient Backdrop + Gradient Scrim (.fbd + .fscrim)
// ============================================================================

@Composable
private fun FilmographyAmbientBackdrop(credit: TvFilmographyCredit?) {
    // Gradient-only background while browsing filmography (backdrop appears once an item is selected/opened)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FilmographyBg),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            SiloPeach.copy(alpha = 0.20f),
                            SiloPeach.copy(alpha = 0.06f),
                            Color.Transparent,
                        ),
                        center = Offset(140f, 40f),
                        radius = 820f,
                    ),
                ),
        )
    }
}

// ============================================================================
// Left Column — Identity + Focused Credit Preview + Bio
// ============================================================================

@Composable
private fun PersonIdentityBlock(
    person: Person,
    department: String? = null,
    totalCredits: Int,
    inLibraryCount: Int,
    externalCount: Int = 0,
    hasMore: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        PersonSquarePortrait(person = person)

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 2.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = person.name,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 26.sp,
                lineHeight = 29.sp,
                letterSpacing = (-0.4).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            val badges = personMetadataBadges(person, todayIso = LocalDate.now().toString())
            val metaBits = buildList {
                department?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it.uppercase(Locale.getDefault())) }
                badges.forEach { add(it.text().uppercase(Locale.getDefault())) }
            }
            if (metaBits.isNotEmpty()) {
                Text(
                    text = metaBits.joinToString(" · "),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    letterSpacing = 1.1.sp,
                    color = FilmographyMutedMono,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            tvPersonFilmographyCountLabel(
                total = totalCredits,
                loaded = totalCredits,
                hasMore = hasMore,
            )?.let { countText ->
                val summary = when {
                    externalCount > 0 && inLibraryCount > 0 ->
                        "${countText.uppercase(Locale.getDefault())} · $inLibraryCount IN LIBRARY · $externalCount EXTERNAL"
                    inLibraryCount > 0 ->
                        "${countText.uppercase(Locale.getDefault())} · IN YOUR LIBRARY"
                    else ->
                        countText.uppercase(Locale.getDefault())
                }
                Text(
                    text = summary,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.sp,
                    letterSpacing = 1.1.sp,
                    color = SiloPeach.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PersonSquarePortrait(person: Person) {
    val shape = RoundedCornerShape(10.5.dp)
    Box(
        modifier = Modifier
            .size(78.dp)
            .clip(shape)
            .background(DarkSurfaceElevated)
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape),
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
                fontSize = 30.sp,
                fontWeight = FontWeight.SemiBold,
                color = FilmographyMutedMono,
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun FocusedCreditPreviewBlock(
    credit: TvFilmographyCredit?,
    logoUrl: String?,
    fanartLogo: FanartPluginLogo? = null,
    logoKnown: Boolean,
    isLoading: Boolean,
    ctaFocusRequester: FocusRequester,
    onOpenCredit: () -> Unit,
    onMoveRightFromCta: () -> Unit,
    onMoveDownFromCta: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    if (credit == null) {
        if (!isLoading) {
            Text(
                text = stringResource(CommonR.string.person_emptyGrid),
                style = MaterialTheme.typography.bodyMedium,
                color = FilmographyDimMono,
                modifier = modifier,
            )
        }
        return
    }

    val mediaLabel = remember(credit.mediaType) {
        when (credit.mediaType.lowercase(Locale.US)) {
            "movie" -> "MOVIE"
            "series", "show", "tv" -> "SERIES"
            "audiobook" -> "AUDIOBOOK"
            "music", "album" -> "MUSIC"
            else -> credit.mediaType.uppercase(Locale.US)
        }
    }
    val contentRating: String?
    val runtime: Int?
    val ratingPrimary: Double?
    val rtCritic: Int?
    val genres: List<String>
    val synopsis: String
    val ctaLabel: String?
    val isInLibrary: Boolean

    when (credit) {
        is TvFilmographyCredit.InLibrary -> {
            val item = credit.item
            contentRating = item.contentRating
            runtime = item.runtime
            ratingPrimary = item.ratingImdb ?: item.ratingTmdb
            rtCritic = item.ratingRtCritic
            genres = item.genres
            synopsis = item.overview?.trim().orEmpty().ifEmpty { "Available in your Silo library." }
            ctaLabel = if (mediaLabel == "SERIES") "Open Series Page" else "Open Movie Page"
            isInLibrary = true
        }
        is TvFilmographyCredit.External -> {
            val detail = credit.detail
            contentRating = detail?.contentRating?.takeIf { it.isNotBlank() }
            runtime = detail?.runtime
            ratingPrimary = detail?.voteAverage?.takeIf { it > 0.0 } ?: credit.credit.voteAverage
            rtCritic = detail?.ratings?.firstOrNull { it.source == "rt_critic" }?.score?.toInt()
            genres = detail?.genres.orEmpty()
            synopsis = detail?.overview?.trim()?.takeIf { it.isNotEmpty() }
                ?: credit.credit.overview.takeIf { it.isNotBlank() }
                ?: "External TMDB credit — select to view details, trailers, or request."
            isInLibrary = credit.inLibrary
            ctaLabel = when {
                isInLibrary -> if (mediaLabel == "SERIES") "Open Series Page" else "Open Movie Page"
                credit.credit.tmdbId > 0 -> "Open Details / Request"
                else -> null
            }
        }
    }

    val kickerParts = buildList {
        add(mediaLabel)
        add(if (isInLibrary) "IN LIBRARY" else "NOT IN LIBRARY")
        contentRating?.takeIf { it.isNotBlank() }?.let { add(it.uppercase(Locale.US)) }
        if (credit.year > 0) add(credit.year.toString()) else add("TBA")
        runtime?.takeIf { it > 0 }?.let { mins ->
            val h = mins / 60
            val m = mins % 60
            add(if (h > 0) "${h}H ${m}M" else "${m}M")
        }
        credit.roleText.takeIf { it.isNotBlank() }?.let { add(it) }
    }

    val titleSize = when {
        credit.title.length > 42 -> 21.sp
        credit.title.length > 26 -> 25.sp
        else -> 29.sp
    }

    val metaParts = buildList {
        if (ratingPrimary != null && ratingPrimary > 0.0) {
            add("★ ${String.format(Locale.US, "%.1f", ratingPrimary)}")
        }
        rtCritic?.takeIf { it > 0 }?.let { add("$it% RT") }
        if (genres.isNotEmpty()) {
            add(genres.take(2).joinToString(", ").uppercase(Locale.US))
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // 1. Fixed 16dp Kicker line (never shifts elements below)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = kickerParts.joinToString(" · "),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                fontSize = 10.sp,
                lineHeight = 14.sp,
                letterSpacing = 1.1.sp,
                color = FilmographyMutedMono,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // 2. Fixed 96dp × 420dp Clearlogo / Title slot (buttons below never move)
        val shownLogoUrl = titleLogoUrl(logoUrl)
        val fanartBytes = fanartLogo?.imageBytes
        val resolvedLogoData: Any? = when {
            fanartBytes != null && fanartBytes.isNotEmpty() -> fanartBytes
            !shownLogoUrl.isNullOrBlank() -> shownLogoUrl
            else -> null
        }
        val logoDataKey: String = when {
            fanartBytes != null && fanartBytes.isNotEmpty() && fanartLogo != null -> fanartLogo.cacheKey
            !shownLogoUrl.isNullOrBlank() -> shownLogoUrl
            else -> ""
        }
        var logoReady by remember(credit.key, logoDataKey) { mutableStateOf(false) }
        var logoFailed by remember(credit.key, logoDataKey) { mutableStateOf(false) }
        var fallbackGraceElapsed by remember(credit.key) { mutableStateOf(false) }
        LaunchedEffect(credit.key, logoKnown, logoDataKey) {
            fallbackGraceElapsed = false
            if (logoKnown && resolvedLogoData == null) {
                fallbackGraceElapsed = true
            } else {
                delay(240)
                fallbackGraceElapsed = true
            }
        }
        val showTextFallback = when {
            logoFailed -> true
            logoKnown && resolvedLogoData == null -> true
            !logoReady && fallbackGraceElapsed -> true
            else -> false
        }
        Box(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .height(96.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (showTextFallback) {
                Text(
                    text = credit.title,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = titleSize,
                    lineHeight = (titleSize.value + 4f).sp,
                    letterSpacing = (-0.5).sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (resolvedLogoData != null && !logoFailed) {
                val logoContext = LocalContext.current
                val logoRequest = remember(logoDataKey) {
                    ImageRequest.Builder(logoContext)
                        .data(resolvedLogoData)
                        .apply {
                            if (resolvedLogoData is ByteArray && fanartLogo != null) {
                                memoryCacheKey(fanartLogo.cacheKey)
                            }
                        }
                        .trimTransparentLogo()
                        .build()
                }
                AsyncImage(
                    model = logoRequest,
                    contentDescription = credit.title,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterStart,
                    onSuccess = { logoReady = true },
                    onError = { logoFailed = true },
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(if (logoReady) 1f else 0f),
                )
            }
        }

        // 3. Fixed 18dp Rating / Genres line
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (metaParts.isNotEmpty()) {
                Text(
                    text = metaParts.joinToString("  ·  "),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    letterSpacing = 0.9.sp,
                    color = FilmographyMetaText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // 4. Fixed 60dp 3-line Synopsis slot
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            contentAlignment = Alignment.TopStart,
        ) {
            Text(
                text = synopsis,
                color = FilmographyBodyText,
                fontSize = 13.5.sp,
                lineHeight = 19.5.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // 5. Fixed 36dp Interactive CTA slot (never jumps as credits change)
        Box(
            modifier = Modifier
                .padding(top = 4.dp)
                .fillMaxWidth()
                .height(36.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (ctaLabel != null) {
                val pillShape = org.siloserver.silo.tv.ui.theme.SiloOpsButtonShape
                Surface(
                    onClick = onOpenCredit,
                    shape = ClickableSurfaceDefaults.shape(pillShape),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = SiloPeach,
                        contentColor = FilmographyActiveInk,
                        focusedContainerColor = SiloPeach,
                        focusedContentColor = FilmographyActiveInk,
                        pressedContainerColor = SiloPeach,
                        pressedContentColor = FilmographyActiveInk,
                    ),
                    scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
                    border = ClickableSurfaceDefaults.border(
                        border = Border(border = BorderStroke(1.dp, SiloPeach), shape = pillShape),
                        focusedBorder = Border(border = BorderStroke(1.5.dp, org.siloserver.silo.tv.ui.theme.SiloPeachBright), shape = pillShape),
                    ),
                    modifier = Modifier
                        .height(34.dp)
                        .focusRequester(ctaFocusRequester)
                        .onPreviewKeyEvent { ev ->
                            when {
                                ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionRight -> {
                                    onMoveRightFromCta()
                                    true
                                }
                                ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionDown && onMoveDownFromCta != null -> {
                                    onMoveDownFromCta()
                                    true
                                }
                                else -> false
                            }
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Icon(
                            imageVector = if (isInLibrary) Icons.Filled.PlayArrow else Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = ctaLabel,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// Right Column — Segmented Pill Tabs + Year Dividers + Edge-to-Edge Rows
// ============================================================================

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun FilmographySegmentedTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onMoveDown: () -> Unit,
    onMoveLeftAtStart: (() -> Unit)?,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val tabShape = org.siloserver.silo.tv.ui.theme.SiloOpsCompactButtonShape

    val bg = when {
        isFocused || selected -> SiloPeach
        else -> Color.Transparent
    }
    val fg = when {
        isFocused || selected -> FilmographyActiveInk
        else -> FilmographyMetaText
    }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(tabShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = bg,
            contentColor = fg,
            focusedContainerColor = SiloPeach,
            focusedContentColor = FilmographyActiveInk,
            pressedContainerColor = SiloPeach,
            pressedContentColor = FilmographyActiveInk,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(border = BorderStroke(0.dp, Color.Transparent), shape = tabShape),
            focusedBorder = Border(border = BorderStroke(1.dp, org.siloserver.silo.tv.ui.theme.SiloPeachBright), shape = tabShape),
        ),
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
        Text(
            text = label,
            fontSize = if (compact) 11.sp else 12.sp,
            fontWeight = FontWeight.SemiBold,
            style = androidx.compose.ui.text.TextStyle(platformStyle = org.siloserver.silo.tv.ui.theme.SiloOpsAlignedPlatformStyle),
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(
                horizontal = if (compact) 10.dp else 12.dp,
                vertical = if (compact) 5.dp else 6.dp,
            ),
        )
    }
}

@Composable
private fun FilmographyYearDivider(yearLabel: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = yearLabel,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
            fontSize = 11.5.sp,
            letterSpacing = 1.6.sp,
            color = FilmographyDimMono,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.12f)),
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun FilmographyCreditRow(
    credit: TvFilmographyCredit,
    showMediaTypeTag: Boolean,
    isFirstCredit: Boolean,
    onFocused: (Boolean) -> Unit,
    onMoveUpFromFirst: () -> Unit,
    onMoveLeft: (() -> Unit)?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    LaunchedEffect(isFocused) { onFocused(isFocused) }

    val trailingLabel = remember(credit, showMediaTypeTag) {
        buildList {
            if (showMediaTypeTag) {
                add(
                    when (credit.mediaType.lowercase(Locale.US)) {
                        "movie" -> "MOVIE"
                        "series", "show", "tv" -> "TV"
                        else -> credit.mediaType.uppercase(Locale.US)
                    },
                )
            }
            when (credit) {
                is TvFilmographyCredit.InLibrary -> {
                    val rating = credit.item.ratingImdb ?: credit.item.ratingTmdb
                    if (rating != null && rating > 0.0) {
                        add("★ ${String.format(Locale.US, "%.1f", rating)}")
                    } else if (!showMediaTypeTag && credit.item.genres.isNotEmpty()) {
                        add(credit.item.genres.first().uppercase(Locale.US))
                    }
                }
                is TvFilmographyCredit.External -> {
                    val rating = credit.detail?.voteAverage ?: credit.credit.voteAverage
                    if (rating != null && rating > 0.0) {
                        add("★ ${String.format(Locale.US, "%.1f", rating)}")
                    }
                }
            }
        }.joinToString(" · ")
    }

    val titleColor = when {
        isFocused -> FilmographyActiveInk
        credit.inLibrary -> Color.White
        else -> Color.White.copy(alpha = 0.88f)
    }
    val roleSubColor = if (isFocused) FilmographyActiveInk.copy(alpha = 0.72f) else Color(0xFF8D9AB0)
    val subColor = if (isFocused) FilmographyActiveInk.copy(alpha = 0.72f) else FilmographyDimMono
    val badgeColor = when {
        isFocused -> FilmographyActiveInk
        credit.inLibrary -> SiloPeach
        else -> SiloPeach.copy(alpha = 0.90f)
    }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(RectangleShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = Color.White,
            focusedContainerColor = SiloPeach,
            focusedContentColor = FilmographyActiveInk,
            pressedContainerColor = SiloPeach,
            pressedContentColor = FilmographyActiveInk,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(border = BorderStroke(0.dp, Color.Transparent), shape = RectangleShape),
            focusedBorder = Border(border = BorderStroke(0.dp, Color.Transparent), shape = RectangleShape),
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (credit.roleText.isNotBlank()) 46.dp else 40.dp)
            .onPreviewKeyEvent { ev ->
                when {
                    isFirstCredit && ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp -> {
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
                .padding(horizontal = 22.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = credit.title,
                    color = titleColor,
                    fontWeight = if (credit.inLibrary || isFocused) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (credit.roleText.isNotBlank()) {
                    Text(
                        text = credit.roleText,
                        color = roleSubColor,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (trailingLabel.isNotEmpty()) {
                Text(
                    text = trailingLabel,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.sp,
                    letterSpacing = 1.0.sp,
                    color = subColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier.width(48.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                if (credit.inLibrary) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(16.dp),
                    )
                } else {
                    val pillBorder = if (isFocused) FilmographyActiveInk.copy(alpha = 0.35f) else SiloPeach.copy(alpha = 0.50f)
                    Box(
                        modifier = Modifier
                            .clip(TmdbPillShape)
                            .border(1.dp, pillBorder, TmdbPillShape)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "TMDB",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 8.5.sp,
                            letterSpacing = 0.8.sp,
                            color = badgeColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// Expandable Bio + Modal Dialog
// ============================================================================

@Composable
private fun TvExpandablePersonBio(
    bio: String,
    focusRequester: FocusRequester,
    onMoveUp: (() -> Unit)? = null,
    onMoveRight: () -> Unit,
) {
    var showFullBio by remember(bio) { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = SiloOpsPanelShape

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isFocused) OpsSurfaceTranslucent else Color.Transparent)
            .border(
                width = if (isFocused) 1.5.dp else 0.dp,
                color = if (isFocused) SiloPeach else Color.Transparent,
                shape = shape,
            )
            .siloOpsCornerNotch(visible = isFocused, color = SiloPeach, notchSize = 7.dp)
            .focusRequester(focusRequester)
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
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) { showFullBio = true }
            .padding(horizontal = if (isFocused) 10.dp else 0.dp, vertical = 6.dp),
    ) {
        Text(
            text = bio,
            fontSize = 12.5.sp,
            lineHeight = 17.5.sp,
            color = if (isFocused) Color.White.copy(alpha = 0.92f) else FilmographyDimMono,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
        )
    }

    if (showFullBio) {
        TvPersonBioDialog(
            bio = bio,
            onDismiss = { showFullBio = false },
        )
        DisposableEffect(Unit) {
            onDispose {
                focusRequester.claimFocusOrReport(
                    target = "person_bio",
                    action = "popup_dismissed",
                )
            }
        }
    }
}

@Composable
private fun TvPersonBioDialog(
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
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.56f)
                    .fillMaxHeight(0.76f)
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
                    },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .focusRequester(focus)
                        .onFocusChanged { bioModalHasFocus = it.hasFocus }
                        .focusable()
                        .padding(horizontal = 32.dp, vertical = 28.dp),
                ) {
                    Text(
                        text = bio,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 16.sp,
                            lineHeight = 23.sp,
                        ),
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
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

@Composable
private fun tvPersonFilmographyCountLabel(total: Int, loaded: Int, hasMore: Boolean): String? = when {
    total > 0 -> pluralStringResource(CommonR.plurals.library_titleCount, total, total, LocaleFormat.groupedCount(total))
    loaded <= 0 -> null
    hasMore -> pluralStringResource(CommonR.plurals.library_titleCountMore, loaded, loaded, LocaleFormat.groupedCount(loaded))
    else -> pluralStringResource(CommonR.plurals.library_titleCount, loaded, loaded, LocaleFormat.groupedCount(loaded))
}

private val TmdbPillShape = SiloOpsCompactButtonShape
