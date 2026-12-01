package org.siloserver.silo.tv.ui.screens.library

import org.siloserver.silo.common.i18n.uppercaseForUi
import org.siloserver.silo.common.i18n.errorText
import org.siloserver.silo.common.i18n.text
import org.siloserver.silo.common.i18n.UiText
import org.siloserver.silo.common.i18n.localizedResources
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.OutlinedTextField
import kotlinx.coroutines.delay
import org.koin.compose.koinInject
import org.siloserver.silo.repository.CatalogRepository
import org.siloserver.silo.network.ApiResult
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.siloserver.silo.common.R as CommonR
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.siloserver.silo.tv.ui.focus.requestFocusUntilObserved
import org.siloserver.silo.tv.ui.focus.claimFocusOrReport
import org.siloserver.silo.tv.ui.focus.TvContentInitialFocusMaxAttempts
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import org.siloserver.silo.model.catalog.CatalogFiltersResponse
import org.siloserver.silo.tv.ui.components.tvOutlinedTextFieldColors
import org.siloserver.silo.tv.ui.components.tvShowImeOnSelect
import org.siloserver.silo.tv.ui.components.tvSkylinePanelChrome
import org.siloserver.silo.tv.ui.theme.DarkSurface
import org.siloserver.silo.tv.ui.theme.DarkSurfaceElevated
import org.siloserver.silo.tv.ui.theme.FocusedContainer
import org.siloserver.silo.tv.ui.theme.FocusedContent
import org.siloserver.silo.tv.ui.theme.GlassBorderTop
import org.siloserver.silo.tv.ui.theme.OpsBorderIdle
import org.siloserver.silo.tv.ui.theme.OpsBorderSubtle
import org.siloserver.silo.tv.ui.theme.OpsGreen
import org.siloserver.silo.tv.ui.theme.OpsMuted
import org.siloserver.silo.tv.ui.theme.OpsSurfaceTranslucent
import org.siloserver.silo.tv.ui.theme.SiloOnSurface
import org.siloserver.silo.tv.ui.theme.SiloOpsAlignedPlatformStyle
import org.siloserver.silo.tv.ui.theme.SiloOpsCompactButtonShape
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.SiloPeachBright
import org.siloserver.silo.model.catalog.watchedFraction
import org.siloserver.silo.common.i18n.LocaleFormat
import org.siloserver.silo.common.i18n.currentNumberLocale

/**
 * Sort + Filter controls for the library Browse grid, 1:1 with tvOS
 * `TVBrowseControlRow` / `TVBrowseSortPanel` / `TVBrowseFilterPanel`
 * (`TVBrowseFilterUI.swift`): capsule pills above the grid; the sort panel
 * lists the media type's sort keys (re-picking the active key flips
 * direction); the filter panel is a two-level facet list → value list with
 * multi-select, match all/any, and reset.
 */

/** tvOS `continuumSecondaryText` (#99EDEDED). */
private val BrowseSecondaryText = Color(0x99EDEDED)

// ============================================================================
// Control row
// ============================================================================

@Composable
fun TvBrowseControlRow(
    sortLabel: String,
    sortDirection: String,
    filterCount: Int,
    onSort: () -> Unit,
    onFilter: () -> Unit,
    onClearFilters: () -> Unit = {},
    modifier: Modifier = Modifier,
    /**
     * Lets a caller point its page-entry focus claim at the Sort pill when the
     * grid below has no card to give it to (an empty or fully-filtered list).
     */
    sortPillFocusRequester: FocusRequester? = null,
    /** Starts a shuffle of what the grid browses; null where nothing can shuffle. */
    onShuffle: (() -> Unit)? = null,
    unwatchedOnly: Boolean = false,
    onToggleUnwatched: (() -> Unit)? = null,
    displayActive: Boolean = false,
    onDisplay: (() -> Unit)? = null,
) {
    // Clearing removes the Clear pill from composition; focus must hop to the
    // Filter pill first or it would snap away to the nearest surviving scope.
    val filterPillFocusRequester = remember { FocusRequester() }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BrowseControlPill(
            onClick = onSort,
            modifier = if (sortPillFocusRequester != null) {
                Modifier.focusRequester(sortPillFocusRequester)
            } else {
                Modifier
            },
        ) { foreground ->
            Icon(
                imageVector = Icons.Filled.SwapVert,
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(CommonR.string.library_sortPill, sortLabel),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, lineHeight = 18.sp),
                color = foreground,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
            Text(
                text = sortDirection,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, lineHeight = 18.sp),
                color = if (foreground == FocusedContent) {
                    FocusedContent.copy(alpha = 0.68f)
                } else {
                    BrowseSecondaryText
                },
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }

        BrowseControlPill(
            onClick = onFilter,
            active = filterCount > 0,
            modifier = Modifier.focusRequester(filterPillFocusRequester),
        ) { foreground ->
            Icon(
                imageVector = Icons.Filled.FilterList,
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(CommonR.string.library_filterPill),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, lineHeight = 18.sp),
                color = foreground,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
            if (filterCount > 0) {
                Box(
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.25f), SiloOpsCompactButtonShape)
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = LocaleFormat.integer(filterCount, currentNumberLocale()),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        color = foreground,
                    )
                }
            }
        }

        if (filterCount > 0) {
            BrowseControlPill(
                onClick = {
                    // Clearing filters removes this pill from composition, so
                    // focus is moved off it first. A click handler has no
                    // suspend point, so the claim is single-shot and reported.
                    filterPillFocusRequester.claimFocusOrReport(
                        target = "library_filter_pill",
                        action = "clear_filters",
                    )
                    onClearFilters()
                },
            ) { foreground ->
                Icon(
                    imageVector = Icons.Outlined.Cancel,
                    contentDescription = null,
                    tint = foreground,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(CommonR.string.library_clearFilters),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, lineHeight = 18.sp),
                    color = foreground,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }

        if (onToggleUnwatched != null) {
            BrowseControlPill(
                onClick = onToggleUnwatched,
                active = unwatchedOnly,
            ) { foreground ->
                Text(
                    text = if (unwatchedOnly) "✓ Unwatched Only" else "Unwatched",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, lineHeight = 18.sp),
                    color = foreground,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }

        if (onDisplay != null) {
            BrowseControlPill(
                onClick = onDisplay,
                active = displayActive,
            ) { foreground ->
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = null,
                    tint = foreground,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Display",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, lineHeight = 18.sp),
                    color = foreground,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }

        if (onShuffle != null) TvShufflePill(onClick = onShuffle)
    }
}

/** A Shuffle action drawn like the browse control pills beside it. */
@Composable
fun TvShufflePill(onClick: () -> Unit, modifier: Modifier = Modifier) {
    BrowseControlPill(onClick = onClick, modifier = modifier) { foreground ->
        Icon(
            imageVector = Icons.Filled.Shuffle,
            contentDescription = null,
            tint = foreground,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = stringResource(CommonR.string.library_shufflePill),
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, lineHeight = 18.sp),
            color = foreground,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun BrowseControlPill(
    onClick: () -> Unit,
    active: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable (foreground: Color) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val chipShape = SiloOpsCompactButtonShape
    val container = when {
        isFocused -> FocusedContainer
        active -> SiloPeach.copy(alpha = 0.16f)
        else -> OpsSurfaceTranslucent
    }
    val foreground = when {
        isFocused -> FocusedContent
        active -> SiloPeach
        else -> SiloOnSurface.copy(alpha = 0.92f)
    }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(chipShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = container,
            contentColor = foreground,
            focusedContainerColor = FocusedContainer,
            focusedContentColor = FocusedContent,
            pressedContainerColor = FocusedContainer,
            pressedContentColor = FocusedContent,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(
                    width = 1.dp,
                    color = if (active) SiloPeach.copy(alpha = 0.45f) else OpsBorderIdle,
                ),
                shape = chipShape,
            ),
            focusedBorder = Border(
                border = BorderStroke(1.25.dp, SiloPeachBright),
                shape = chipShape,
            ),
        ),
        modifier = modifier,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
        ) {
            content(foreground)
        }
    }
}

// ============================================================================
// Display options panel (per-library)
// ============================================================================

@Composable
fun TvBrowseDisplayPanel(
    libraryTitle: String,
    showPosterLabels: Boolean,
    onShowPosterLabelsChanged: (Boolean) -> Unit,
    preserveFilters: Boolean? = null,
    onPreserveFiltersChanged: ((Boolean) -> Unit)? = null,
    onClose: () -> Unit,
) {
    val firstFocusRequester = remember { FocusRequester() }
    var panelHasFocus by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(50)
        requestFocusUntilObserved(
            maxAttempts = TvContentInitialFocusMaxAttempts,
            awaitAttempt = { withFrameNanos { } },
            requestFocus = firstFocusRequester::requestFocus,
            isFocused = { panelHasFocus },
        )
    }

    BrowsePanelScrim(onClose = onClose) {
        Column(
            modifier = Modifier
                .padding(vertical = 48.dp)
                .onFocusChanged { panelHasFocus = it.hasFocus }
                .width(340.dp)
                .tvSkylinePanelChrome()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BrowsePanelMonoHeader(
                text = "DISPLAY OPTIONS  ·  THIS LIBRARY",
                modifier = Modifier.padding(start = 6.dp, top = 2.dp),
            )
            Text(
                text = libraryTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 6.dp, bottom = 4.dp),
            )

            BrowsePanelRow(
                onClick = { onShowPosterLabelsChanged(!showPosterLabels) },
                focusRequester = firstFocusRequester,
            ) { foreground ->
                Text(
                    text = "Show text below posters",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                    color = foreground,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .background(
                            if (showPosterLabels) {
                                if (foreground == FocusedContent) Color.Black.copy(alpha = 0.20f) else SiloPeach.copy(alpha = 0.22f)
                            } else {
                                Color.White.copy(alpha = 0.08f)
                            },
                            SiloOpsCompactButtonShape,
                        )
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = if (showPosterLabels) "ON" else "OFF",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = when {
                            foreground == FocusedContent -> FocusedContent
                            showPosterLabels -> SiloPeach
                            else -> BrowseSecondaryText
                        },
                    )
                }
            }

            if (preserveFilters != null && onPreserveFiltersChanged != null) {
                BrowsePanelRow(
                    onClick = { onPreserveFiltersChanged(!preserveFilters) },
                ) { foreground ->
                    Text(
                        text = "Remember sort & filters",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                        color = foreground,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .background(
                                if (preserveFilters) {
                                    if (foreground == FocusedContent) Color.Black.copy(alpha = 0.20f) else SiloPeach.copy(alpha = 0.22f)
                                } else {
                                    Color.White.copy(alpha = 0.08f)
                                },
                                SiloOpsCompactButtonShape,
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = if (preserveFilters) "ON" else "OFF",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = when {
                                foreground == FocusedContent -> FocusedContent
                                preserveFilters -> SiloPeach
                                else -> BrowseSecondaryText
                            },
                        )
                    }
                }
            }

            Text(
                text = "Saved for $libraryTitle on this profile",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = BrowseSecondaryText,
                modifier = Modifier.padding(start = 6.dp, top = 4.dp),
            )
        }
    }
}

// ============================================================================
// Sort panel
// ============================================================================

/** The rating sources the server shows; a sort panel lists a rating sort only while its source is shown. */
@Composable
fun rememberShownRatingSources(): Set<String> {
    val store: org.siloserver.silo.model.feature.RatingSourcesStore = org.koin.compose.koinInject()
    return store.shown.collectAsState().value
}

@Composable
fun TvBrowseSortPanel(
    options: List<TvLibrarySortOption>,
    currentSort: String,
    order: String,
    onSelect: (TvLibrarySortOption) -> Unit,
    onClose: () -> Unit,
) {
    val currentFocusRequester = remember { FocusRequester() }
    var sortPanelHasFocus by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(50)
        requestFocusUntilObserved(
            maxAttempts = TvContentInitialFocusMaxAttempts,
            awaitAttempt = { withFrameNanos { } },
            requestFocus = currentFocusRequester::requestFocus,
            isFocused = { sortPanelHasFocus },
        )
    }

    BrowsePanelScrim(onClose = onClose) {
        // A series library lists up to 17 sorts, more than a TV screen holds: the
        // panel stops short of the screen edges and scrolls with focus.
        Column(
            modifier = Modifier
                .padding(vertical = 48.dp)
                .onFocusChanged { sortPanelHasFocus = it.hasFocus }
                .width(260.dp)
                .tvSkylinePanelChrome()
                .verticalScroll(rememberScrollState())
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            BrowsePanelMonoHeader(
                text = stringResource(CommonR.string.library_sortBy).uppercaseForUi(),
                modifier = Modifier.padding(start = 10.dp, top = 4.dp, bottom = 6.dp),
            )
            options.forEach { option ->
                // Keyed: the RT sorts can arrive while the panel is open, and a
                // positional row would keep focus while becoming another sort.
                key(option.wireValue) {
                    val isCurrent = option.wireValue == currentSort
                    BrowsePanelRow(
                        onClick = { onSelect(option) },
                        focusRequester = currentFocusRequester.takeIf {
                            isCurrent || (options.none { o -> o.wireValue == currentSort } && option == options.first())
                        },
                    ) { foreground ->
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = if (isCurrent) foreground else Color.Transparent,
                            modifier = Modifier.size(15.dp),
                        )
                        // The name gives up width first, so the active row's
                        // direction and arrow always fit.
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 17.sp),
                            color = foreground,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        // Source-order entries have no asc/desc to show or flip.
                        if (isCurrent && option.hasDirection) {
                            Text(
                                text = option.directionLabel(order),
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 18.sp),
                                color = if (foreground == Color.Black) {
                                    Color.Black.copy(alpha = 0.55f)
                                } else {
                                    BrowseSecondaryText
                                },
                                maxLines = 1,
                            )
                            Icon(
                                imageVector = if (order == "asc") Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                                contentDescription = null,
                                tint = foreground,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// Filter panel (list → values)
// ============================================================================

/** The library Browse "Preserve sort & filters" value and its change handler. */
data class TvBrowsePreserveToggle(
    val enabled: Boolean,
    val onChange: (Boolean) -> Unit,
)

@Composable
fun TvBrowseFilterPanel(
    libraryType: String,
    facetOptions: CatalogFiltersResponse?,
    initial: TvCatalogFacetSelection,
    onApply: (TvCatalogFacetSelection) -> Unit,
    onClose: () -> Unit,
    /** Shows the "Preserve sort & filters" row; null hides it (non-library grids). */
    preserve: TvBrowsePreserveToggle? = null,
) {
    var draft by remember { mutableStateOf(initial) }
    // null = top-level facet list; non-null = that facet's value list.
    var openFacet by remember { mutableStateOf<TvCatalogFacet?>(null) }

    val resources = localizedResources()
    val availableFacets = remember(libraryType, facetOptions) {
        TvCatalogFacet.availableFor(libraryType)
            .filter { it.optionPairs(facetOptions, resources).isNotEmpty() }
    }

    val commitAndClose = {
        onApply(draft)
        onClose()
    }
    // Back walks values → filters, then commits and closes (tvOS handleExit).
    val handleBack = {
        if (openFacet != null) openFacet = null else commitAndClose()
    }

    val screenFocusRequester = remember { FocusRequester() }
    var facetPanelHasFocus by remember { mutableStateOf(false) }
    LaunchedEffect(openFacet) {
        kotlinx.coroutines.delay(50)
        requestFocusUntilObserved(
            maxAttempts = TvContentInitialFocusMaxAttempts,
            awaitAttempt = { withFrameNanos { } },
            requestFocus = screenFocusRequester::requestFocus,
            isFocused = { facetPanelHasFocus },
        )
    }

    // Popup's dismissOnBackPress uses the supported system callback on Android
    // 16. onDismissRequest still runs this two-stage values -> filters -> close
    // handler, while the key handler below remains an Escape/legacy fallback.
    BrowsePanelScrim(onClose = handleBack) {
        Column(
            modifier = Modifier
                .onFocusChanged { facetPanelHasFocus = it.hasFocus }
                .width(360.dp)
                .height(400.dp)
                .tvSkylinePanelChrome()
                .onPreviewKeyEvent { ev ->
                    when {
                        ev.type == KeyEventType.KeyUp && (ev.key == Key.Back || ev.key == Key.Escape) -> {
                            handleBack()
                            true
                        }
                        // Left from a value list backs out to the facet list.
                        ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionLeft && openFacet != null -> {
                            openFacet = null
                            true
                        }
                        else -> false
                    }
                }
                .padding(16.dp),
        ) {
            // Header
            BrowsePanelMonoHeader(
                text = stringResource(
                    if (openFacet == null) CommonR.string.filters_eyebrowList else CommonR.string.filters_eyebrowValues,
                ).uppercaseForUi(),
            )
            Text(
                text = stringResource(openFacet?.titleRes ?: CommonR.string.filters_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 19.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 3.dp),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.12f)),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                when (val facet = openFacet) {
                    null -> FilterListScreen(
                        availableFacets = availableFacets,
                        facetOptions = facetOptions,
                        draft = draft,
                        firstRowFocusRequester = screenFocusRequester,
                        onOpenFacet = { openFacet = it },
                        onDraftChanged = { draft = it },
                        preserve = preserve,
                        onDone = commitAndClose,
                    )
                    else -> FacetValuesScreen(
                        facet = facet,
                        facetOptions = facetOptions,
                        draft = draft,
                        backRowFocusRequester = screenFocusRequester,
                        onBack = { openFacet = null },
                        onDraftChanged = { draft = it },
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterListScreen(
    availableFacets: List<TvCatalogFacet>,
    facetOptions: CatalogFiltersResponse?,
    draft: TvCatalogFacetSelection,
    firstRowFocusRequester: FocusRequester,
    onOpenFacet: (TvCatalogFacet) -> Unit,
    onDraftChanged: (TvCatalogFacetSelection) -> Unit,
    preserve: TvBrowsePreserveToggle?,
    onDone: () -> Unit,
) {
    if (availableFacets.isEmpty()) {
        Text(
            text = stringResource(CommonR.string.filters_none),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 17.sp),
            color = BrowseSecondaryText,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
    availableFacets.forEachIndexed { index, facet ->
        BrowsePanelRow(
            onClick = { onOpenFacet(facet) },
            focusRequester = firstRowFocusRequester.takeIf { index == 0 },
        ) { foreground ->
            Text(
                text = stringResource(facet.titleRes),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 17.sp),
                color = foreground,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = facetSummary(facet, draft, facetOptions),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 18.sp),
                color = foreground.copy(alpha = 0.68f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 140.dp),
            )
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = foreground.copy(alpha = 0.55f),
                modifier = Modifier.size(15.dp),
            )
        }
    }

    BrowsePanelMonoHeader(
        text = stringResource(CommonR.string.filters_match).uppercaseForUi(),
        modifier = Modifier.padding(start = 12.dp, top = 14.dp, bottom = 4.dp),
    )
    MatchRow(
        title = stringResource(CommonR.string.filters_matchAll),
        isSelected = draft.matchAll,
        onClick = { onDraftChanged(draft.copy(matchAll = true)) },
    )
    MatchRow(
        title = stringResource(CommonR.string.filters_matchAny),
        isSelected = !draft.matchAll,
        onClick = { onDraftChanged(draft.copy(matchAll = false)) },
    )

    BrowsePanelMonoHeader(
        text = stringResource(CommonR.string.filters_options).uppercaseForUi(),
        modifier = Modifier.padding(start = 12.dp, top = 14.dp, bottom = 4.dp),
    )
    if (preserve != null) {
        // The toggle takes effect at once rather than on Done (tvOS `preserveRow`).
        BrowsePanelRow(
            onClick = { preserve.onChange(!preserve.enabled) },
        ) { foreground ->
            Icon(
                imageVector = if (preserve.enabled) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = stringResource(CommonR.string.filters_preserve),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 17.sp),
                color = foreground,
                maxLines = 1,
            )
        }
    }
    BrowsePanelRow(
        onClick = {
            if (draft.canReset) onDraftChanged(TvCatalogFacetSelection())
        },
        contentAlpha = if (draft.canReset) 1f else 0.45f,
    ) { foreground ->
        Icon(
            imageVector = Icons.Filled.Refresh,
            contentDescription = null,
            tint = foreground,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = stringResource(CommonR.string.filters_reset),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 17.sp),
            color = foreground,
            maxLines = 1,
        )
    }
    BrowsePanelRow(onClick = onDone) { foreground ->
        Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = null,
            tint = foreground,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = stringResource(CommonR.string.filters_done),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = foreground,
            maxLines = 1,
        )
    }
}

@Composable
private fun FacetValuesScreen(
    facet: TvCatalogFacet,
    facetOptions: CatalogFiltersResponse?,
    draft: TvCatalogFacetSelection,
    backRowFocusRequester: FocusRequester,
    onBack: () -> Unit,
    onDraftChanged: (TvCatalogFacetSelection) -> Unit,
) {
    BrowsePanelRow(onClick = onBack, focusRequester = backRowFocusRequester) { foreground ->
        Icon(
            imageVector = Icons.Filled.ChevronLeft,
            contentDescription = null,
            tint = foreground,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = stringResource(CommonR.string.filters_allFilters),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 17.sp),
            color = foreground,
            maxLines = 1,
        )
    }

    if (draft.selectedValues(facet).isNotEmpty()) {
        BrowsePanelRow(onClick = { onDraftChanged(draft.cleared(facet)) }) { foreground ->
            Icon(
                imageVector = Icons.Outlined.Cancel,
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = stringResource(CommonR.string.filters_clearFacet, stringResource(facet.titleRes)),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 17.sp),
                color = foreground,
                maxLines = 1,
            )
        }
    }

    val remoteField = when (facet) { TvCatalogFacet.Author -> "author"; TvCatalogFacet.Narrator -> "narrator"; TvCatalogFacet.SeriesName -> "series"; else -> null }
    val scope = facetOptions?.facetScope
    val repository: CatalogRepository = koinInject()
    var query by remember(facet, scope) { mutableStateOf("") }
    var remoteValues by remember(facet, scope) { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var note by remember(facet, scope) { mutableStateOf<FacetSearchNote?>(null) }
    LaunchedEffect(query, facet, scope) {
        if (remoteField != null && scope != null) {
            remoteValues = emptyList()
            note = FacetSearchNote.Searching
            delay(250)
            when (val result = repository.searchFacet(scope, remoteField, query.trim())) {
                is ApiResult.Success -> {
                    remoteValues = result.data.matches.map { it to it }
                    note = if (result.data.hasMore) FacetSearchNote.MoreMatches else null
                }
                else -> note = FacetSearchNote.Failed(result.errorText(CommonR.string.filters_searchFailed))
            }
        }
    }
    if (remoteField != null) {
        // tvShowImeOnSelect: a plain text field keeps vertical D-pad for caret
        // moves, so focus could never reach the matches below it.
        OutlinedTextField(value = query, onValueChange = { query = it }, singleLine = true,
            textStyle = androidx.compose.material3.LocalTextStyle.current.copy(textDirection = TextDirection.Content, textAlign = TextAlign.Left),
            placeholder = {
                androidx.compose.material3.Text(stringResource(CommonR.string.filters_searchFacet, stringResource(facet.titleRes)))
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, showKeyboardOnFocus = false),
            modifier = Modifier.fillMaxWidth().tvShowImeOnSelect(),
            colors = tvOutlinedTextFieldColors())
        Text(
            note?.text() ?: if (scope == null) {
                stringResource(CommonR.string.filters_limitedList)
            } else {
                stringResource(CommonR.string.filters_searchByPrefix)
            },
        )
    }
    val choices = if (remoteField != null && scope != null) remoteValues else facetOptionPairs(facet, facetOptions)
    choices.forEach { (value, label) ->
        val isSelected = draft.isSelected(facet, value)
        BrowsePanelRow(onClick = { onDraftChanged(draft.toggled(facet, value)) }) { foreground ->
            Icon(
                imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 17.sp),
                color = foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MatchRow(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    BrowsePanelRow(onClick = onClick) { foreground ->
        Icon(
            imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
            contentDescription = null,
            tint = foreground,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 17.sp),
            color = foreground,
            maxLines = 1,
        )
    }
}

@Composable
private fun facetSummary(
    facet: TvCatalogFacet,
    draft: TvCatalogFacetSelection,
    facetOptions: CatalogFiltersResponse?,
): String {
    val values = draft.selectedValues(facet)
    if (values.isEmpty()) return stringResource(CommonR.string.filters_any)
    if (values.size == 1) {
        val only = values.first()
        return facetOptionPairs(facet, facetOptions).firstOrNull { it.first == only }?.second ?: only
    }
    return pluralStringResource(CommonR.plurals.filters_selected, values.size, values.size)
}

/** [TvCatalogFacet.optionPairs] in the interface language, refreshed when it changes. */
@Composable
private fun facetOptionPairs(facet: TvCatalogFacet, facetOptions: CatalogFiltersResponse?): List<Pair<String, String>> {
    return facet.optionPairs(facetOptions, localizedResources())
}

/** The status line under a facet's search field while server-side search runs. */
private sealed interface FacetSearchNote {
    data object Searching : FacetSearchNote
    data object MoreMatches : FacetSearchNote

    /** The server's message, or the catalog's search-failed or network text. */
    data class Failed(val message: UiText) : FacetSearchNote
}

@Composable
private fun FacetSearchNote.text(): String = when (this) {
    FacetSearchNote.Searching -> stringResource(CommonR.string.filters_searching)
    FacetSearchNote.MoreMatches -> stringResource(CommonR.string.filters_moreMatches)
    is FacetSearchNote.Failed -> message.text()
}

// ============================================================================
// Shared panel scaffolding
// ============================================================================

/**
 * Full-screen dimmed scrim hosting a centered panel, presented as a
 * window-level focusable Popup (the [org.siloserver.silo.tv.ui.screens.detail.TvMediaInfoDialog]
 * idiom) so focus is contained and the grid underneath stays inert.
 */
@Composable
private fun BrowsePanelScrim(
    onClose: () -> Unit,
    dismissOnBack: Boolean = true,
    content: @Composable () -> Unit,
) {
    Popup(
        alignment = Alignment.Center,
        onDismissRequest = onClose,
        properties = PopupProperties(focusable = true, dismissOnBackPress = dismissOnBack),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun BrowsePanelMonoHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = 2.sp,
        color = SiloPeach.copy(alpha = 0.88f),
        modifier = modifier,
    )
}

/**
 * A full-width panel list row: transparent at rest, warm-peach rounded fill with
 * dark ink while focused.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun BrowsePanelRow(
    onClick: () -> Unit,
    focusRequester: FocusRequester? = null,
    contentAlpha: Float = 1f,
    content: @Composable androidx.compose.foundation.layout.RowScope.(foreground: Color) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val foreground = (if (isFocused) FocusedContent else Color.White).copy(
        alpha = if (isFocused) 1f else contentAlpha,
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(SiloOpsCompactButtonShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = foreground,
            focusedContainerColor = FocusedContainer,
            focusedContentColor = FocusedContent,
            pressedContainerColor = FocusedContainer,
            pressedContentColor = FocusedContent,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
        ) {
            content(foreground)
        }
    }
}

@Composable
internal fun TvBrowseTelemetryStrip(
    item: org.siloserver.silo.model.catalog.BrowseItem,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(13.dp)
    val overlay = item.overlaySummary
    val videoSpec = buildList {
        overlay?.resolution?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it.uppercase(java.util.Locale.US)) }
        overlay?.hdr?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it) }
    }.joinToString(" ")
    val audioSpec = buildList {
        overlay?.audio?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it) }
        overlay?.audioChannels?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it) }
    }.joinToString(" ")
    val primaryRating = item.ratingImdb?.takeIf { it > 0.0 } ?: item.ratingTmdb?.takeIf { it > 0.0 }

    val specs = buildList {
        if (item.year > 0) add(item.year.toString())
        item.contentRating?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it.uppercase(java.util.Locale.US)) }
        item.runtime?.takeIf { it > 0 }?.let { mins ->
            add(if (mins >= 60) "${mins / 60}h ${mins % 60}m" else "${mins}m")
        }
        if (videoSpec.isNotEmpty()) add(videoSpec)
        if (audioSpec.isNotEmpty()) add(audioSpec)
        if (primaryRating != null) {
            add("★ ${String.format(java.util.Locale.US, "%.1f", primaryRating)}")
        }
        item.ratingRtCritic?.takeIf { it > 0 }?.let { add("RT $it%") }
    }.joinToString("  ·  ")

    val watched = item.userState?.played == true
    val pos = item.positionSeconds
    val dur = item.durationSeconds
    val progressPct = if (pos != null && dur != null && pos > 0.0 && dur > 0.0) {
        ((pos / dur) * 100.0).toInt().coerceIn(1, 99)
    } else {
        null
    }
    val watchedEp = item.userState?.watchedCount ?: 0
    val leftEp = item.userState?.unplayedCount ?: 0
    val statusText = when {
        watched -> "✓ Watched"
        progressPct != null -> "Resume $progressPct%"
        watchedEp > 0 && leftEp > 0 -> "$leftEp left"
        else -> "Unwatched"
    }
    val statusColor = when {
        watched -> OpsGreen
        progressPct != null || (watchedEp > 0 && leftEp > 0) -> SiloPeach
        else -> OpsMuted.copy(alpha = 0.62f)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .clip(shape)
            .background(DarkSurface.copy(alpha = 0.80f))
            .border(1.dp, OpsBorderSubtle, shape)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = item.title,
            color = SiloOnSurface,
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = androidx.compose.ui.text.TextStyle(platformStyle = SiloOpsAlignedPlatformStyle),
            modifier = Modifier.weight(1f, fill = false),
        )
        if (specs.isNotEmpty()) {
            Text(
                text = specs,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.5.sp,
                letterSpacing = 0.7.sp,
                color = SiloPeach,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = androidx.compose.ui.text.TextStyle(platformStyle = SiloOpsAlignedPlatformStyle),
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = statusText,
            fontSize = 12.sp,
            fontWeight = if (watched || progressPct != null) FontWeight.SemiBold else FontWeight.Medium,
            color = statusColor,
            maxLines = 1,
            style = androidx.compose.ui.text.TextStyle(platformStyle = SiloOpsAlignedPlatformStyle),
        )
    }
}
