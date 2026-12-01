package org.siloserver.silo.tv.ui.screens.detail

import android.content.res.Resources
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import org.siloserver.silo.common.R as CommonR
import org.siloserver.silo.common.i18n.LocaleFormat
import org.siloserver.silo.common.i18n.localizedResources
import org.siloserver.silo.model.catalog.Season
import org.siloserver.silo.model.catalog.isSpecialsForDisplay
import org.siloserver.silo.tv.ui.theme.SiloOnPeach
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.TvControlCorner

private val SilkIvory = Color(0xFFF6F1E7)
private val SilkEspresso = Color(0xFF14110E)
private val SilkChampagne = Color(0xFFE5D1B0)
private val SilkMuted = Color(0xFFF5F2EC).copy(alpha = 0.50f)
private val SilkHairline = Color(0xFFF6F1E7).copy(alpha = 0.11f)
private val RulerCapsuleBorder = Color(0xFFF6F1E7).copy(alpha = 0.14f)
private val RulerBucketBg = Color(0xC2141210)
private val RulerBucketActiveBg = Color(0x2EE5D1B0)
private val SeasonChipShape = RoundedCornerShape(999.dp)

private data class SeasonEraBucket(
    val label: String,
    val firstSeason: Season,
    val seasonNumbers: Set<Int>,
)

/**
 * Horizontal scroll of season chips for legacy Season/Episode standalone pages.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TvSeasonPicker(
    seasons: List<Season>,
    selectedSeason: Int?,
    onSeasonSelected: (Season) -> Unit,
    modifier: Modifier = Modifier,
    horizontalContentPadding: Dp = 0.dp,
    onDirectionUp: (() -> Boolean)? = null,
) {
    if (seasons.isEmpty()) return
    val listState = rememberLazyListState()
    val selectedFocusRequester = remember { FocusRequester() }
    val selectedIndex = remember(selectedSeason, seasons) {
        seasons.indexOfFirst { it.seasonNumber == selectedSeason }.takeIf { it >= 0 }
    }
    LaunchedEffect(selectedIndex) {
        val idx = selectedIndex ?: return@LaunchedEffect
        listState.scrollToItem(idx)
        val info = listState.layoutInfo
        val item = info.visibleItemsInfo.firstOrNull { it.index == idx } ?: return@LaunchedEffect
        val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2f
        val itemCenter = item.offset + item.size / 2f
        listState.animateScrollBy(itemCenter - viewportCenter)
    }
    LazyRow(
        modifier = modifier
            .focusProperties {
                selectedIndex?.let {
                    enter = { selectedFocusRequester }
                }
            }
            .then(
                if (onDirectionUp != null) {
                    Modifier.onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp) {
                            onDirectionUp()
                        } else {
                            false
                        }
                    }
                } else {
                    Modifier
                },
            )
            .focusGroup(),
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        contentPadding = PaddingValues(horizontal = horizontalContentPadding, vertical = 6.dp),
    ) {
        items(
            seasons,
            key = { "season-${it.seasonNumber}-${it.contentId}" },
            contentType = { "season-chip" },
        ) { season ->
            TvSeasonChip(
                season = season,
                isSelected = season.seasonNumber == selectedSeason,
                onClick = { onSeasonSelected(season) },
                modifier = if (season.seasonNumber == selectedSeason) {
                    Modifier.focusRequester(selectedFocusRequester)
                } else {
                    Modifier
                },
            )
        }
    }
}

/**
 * Slim single-row Chronological Season Ruler for the combined Series page.
 *
 * Replaces a flat row of 25+ `Season X` buttons with a compact 32dp smoked-glass
 * timeline capsule showing:
 * - Left anchor: active season label, premiere year, and watched/total progress
 * - Center spine: chronological dots (solid peach = watched, glowing ring = in
 *   progress, muted dot = unwatched) with the active season expanded into a
 *   tactile warm-peach pill
 * - Right anchor: series year span (`1997–2024`) or total season count
 *
 * For long-running shows (>10 seasons), a sleek row of 10-season Era Jump Pills
 * (`SPEC`, `S1–10`, `S11–20`, `S21–30`, ...) sits above the ruler so any season
 * in a 35-season show is reachable in 2–3 D-pad presses.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TvSeriesEraBucketsRow(
    seasons: List<Season>,
    selectedSeason: Int?,
    onSeasonSelected: (Season) -> Unit,
    modifier: Modifier = Modifier,
) {
    val eraBuckets = remember(seasons) { buildSeasonEraBuckets(seasons) }
    if (eraBuckets.isEmpty()) return
    val activeSeasonNumber = selectedSeason ?: seasons.firstOrNull()?.seasonNumber
    Row(
        modifier = modifier.focusGroup(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        eraBuckets.forEach { bucket ->
            val isActiveBucket = activeSeasonNumber != null && activeSeasonNumber in bucket.seasonNumbers
            SeasonEraJumpPill(
                label = bucket.label,
                selected = isActiveBucket,
                onClick = { onSeasonSelected(bucket.firstSeason) },
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TvSeriesModePicker(
    seasons: List<Season>,
    selectedSeason: Int?,
    onSeasonSelected: (Season) -> Unit,
    modifier: Modifier = Modifier,
    horizontalContentPadding: Dp = 0.dp,
    onDirectionUp: (() -> Boolean)? = null,
    showInlineEraBuckets: Boolean = false,
) {
    if (seasons.isEmpty()) return
    val resources = localizedResources()
    val listState = rememberLazyListState()
    val selectedFocusRequester = remember { FocusRequester() }
    val selectedIndex = remember(selectedSeason, seasons) {
        seasons.indexOfFirst { it.seasonNumber == selectedSeason }.takeIf { it >= 0 } ?: 0
    }
    val activeSeason = seasons[selectedIndex]
    val eraBuckets = remember(seasons, showInlineEraBuckets) {
        if (showInlineEraBuckets) buildSeasonEraBuckets(seasons) else emptyList()
    }
    val yearSpan = remember(seasons) { seasonYearSpanLabel(seasons) }

    LaunchedEffect(selectedIndex, seasons.size) {
        if (seasons.size <= 12) return@LaunchedEffect
        listState.scrollToItem(selectedIndex)
        val info = listState.layoutInfo
        val item = info.visibleItemsInfo.firstOrNull { it.index == selectedIndex }
            ?: return@LaunchedEffect
        val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2f
        val itemCenter = item.offset + item.size / 2f
        listState.animateScrollBy(itemCenter - viewportCenter)
    }

    val activeYear = remember(activeSeason.airDate) { activeSeason.premiereYear() }
    val activeRightMeta = remember(activeSeason, activeYear) {
        val total = activeSeason.episodeCount
        val watched = activeSeason.userData?.watchedCount
            ?: if (activeSeason.userData?.played == true) total else 0
        buildList {
            if (activeYear != null) add(activeYear)
            if (total > 0) {
                if (watched > 0) {
                    add("$watched OF $total WATCHED")
                } else {
                    add(if (total == 1) "1 EPISODE" else "$total EPISODES")
                }
            }
        }.joinToString("  ·  ")
    }

    val upKeyModifier = if (onDirectionUp != null) {
        Modifier.onPreviewKeyEvent { event ->
            if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp) {
                onDirectionUp()
            } else {
                false
            }
        }
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalContentPadding),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (eraBuckets.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(upKeyModifier)
                    .focusGroup(),
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                eraBuckets.forEach { bucket ->
                    val isActiveBucket = activeSeason.seasonNumber in bucket.seasonNumbers
                    SeasonEraJumpPill(
                        label = bucket.label,
                        selected = isActiveBucket,
                        onClick = { onSeasonSelected(bucket.firstSeason) },
                    )
                }
            }
        }

        // Obsidian Silk Typographic Season Underline Tabs + Right Summary
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .then(if (eraBuckets.isEmpty()) upKeyModifier else Modifier),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                LazyRow(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .focusProperties { enter = { selectedFocusRequester } }
                        .focusGroup(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    items(
                        seasons,
                        key = { "series-tab-${it.seasonNumber}-${it.contentId}" },
                        contentType = { "series-season-tab" },
                    ) { season ->
                        val isSelected = season.seasonNumber == activeSeason.seasonNumber
                        SeasonUnderlineTab(
                            season = season,
                            label = tvSeasonPickerLabel(resources, season),
                            isSelected = isSelected,
                            onActivated = { onSeasonSelected(season) },
                            modifier = if (isSelected) Modifier.focusRequester(selectedFocusRequester) else Modifier,
                        )
                    }
                }

                if (activeRightMeta.isNotEmpty()) {
                    Text(
                        text = activeRightMeta,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.5.sp,
                        lineHeight = 12.sp,
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.Medium,
                        color = SilkMuted,
                        maxLines = 1,
                        modifier = Modifier.padding(start = 12.dp, bottom = 7.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(SilkHairline),
            )
        }
    }
}

@Composable
private fun SeasonUnderlineTab(
    season: Season,
    label: String,
    isSelected: Boolean,
    onActivated: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val total = season.episodeCount
    val watched = season.userData?.watchedCount
        ?: if (season.userData?.played == true) total else 0
    val countLabel = remember(total, watched, season.isSpecials) {
        when {
            total <= 0 -> null
            season.isSpecialsForDisplay() -> "$total"
            else -> "$watched/$total"
        }
    }
    val textColor = when {
        isFocused || isSelected -> SilkIvory
        else -> SilkMuted
    }
    val underlineWidth = when {
        isFocused || isSelected -> 36.dp
        else -> 0.dp
    }

    Column(
        modifier = modifier
            .onFocusChanged { focusState ->
                if (focusState.isFocused && !isSelected) onActivated()
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onActivated,
            ),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                lineHeight = 14.sp,
                fontWeight = if (isSelected || isFocused) FontWeight.SemiBold else FontWeight.Medium,
                color = textColor,
                maxLines = 1,
            )
            if (countLabel != null) {
                Text(
                    text = countLabel,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.5.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isSelected || isFocused) SilkChampagne else SilkMuted.copy(alpha = 0.72f),
                    maxLines = 1,
                )
            }
        }
        Box(
            modifier = Modifier
                .width(underlineWidth)
                .height(2.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (isFocused) SilkIvory else SilkChampagne),
        )
    }
}

@Composable
private fun SeasonEraJumpPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val bg = when {
        isFocused -> SiloPeach
        selected -> RulerBucketActiveBg
        else -> RulerBucketBg
    }
    val fg = when {
        isFocused -> SiloOnPeach
        selected -> SiloPeach
        else -> Color.White.copy(alpha = 0.68f)
    }
    val borderColor = when {
        isFocused -> Color.White
        selected -> SiloPeach.copy(alpha = 0.65f)
        else -> RulerCapsuleBorder
    }
    Box(
        modifier = Modifier
            .height(20.dp)
            .clip(CircleShape)
            .background(bg)
            .border(width = if (isFocused) 1.5.dp else 1.dp, color = borderColor, shape = CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 8.5.sp,
            lineHeight = 10.sp,
            letterSpacing = 0.9.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
        )
    }
}

private fun buildSeasonEraBuckets(seasons: List<Season>): List<SeasonEraBucket> {
    if (seasons.size <= 10) return emptyList()
    val buckets = mutableListOf<SeasonEraBucket>()
    val specials = seasons.filter { it.isSpecialsForDisplay() }
    if (specials.isNotEmpty()) {
        buckets += SeasonEraBucket(
            label = "SPEC",
            firstSeason = specials.first(),
            seasonNumbers = specials.mapTo(mutableSetOf()) { it.seasonNumber },
        )
    }
    val numbered = seasons.filterNot { it.isSpecialsForDisplay() }.sortedBy { it.seasonNumber }
    numbered.chunked(10).forEach { chunk ->
        val first = chunk.first()
        val last = chunk.last()
        val label = if (first.seasonNumber == last.seasonNumber) {
            "S${first.seasonNumber}"
        } else {
            "S${first.seasonNumber}–${last.seasonNumber}"
        }
        buckets += SeasonEraBucket(
            label = label,
            firstSeason = first,
            seasonNumbers = chunk.mapTo(mutableSetOf()) { it.seasonNumber },
        )
    }
    return buckets
}

private fun Season.premiereYear(): String? =
    airDate?.trim()?.take(4)?.takeIf { it.length == 4 && it.all(Char::isDigit) }

private fun seasonYearSpanLabel(seasons: List<Season>): String? {
    val years = seasons
        .filterNot { it.isSpecialsForDisplay() }
        .mapNotNull { it.premiereYear() }
    val first = years.minOrNull()
    val last = years.maxOrNull()
    return when {
        first != null && last != null && first != last -> "$first–$last"
        first != null -> first
        seasons.size > 1 -> "${seasons.size} SEASONS"
        else -> null
    }
}

private fun Modifier.seriesModeFocusRing(visible: Boolean): Modifier = drawWithContent {
    drawContent()
    if (!visible) return@drawWithContent
    val inset = 1.5.dp.toPx()
    val stroke = 1.25.dp.toPx()
    drawRoundRect(
        color = Color.White.copy(alpha = 0.98f),
        topLeft = Offset(-inset, -inset),
        size = Size(size.width + inset * 2f, size.height + inset * 2f),
        cornerRadius = CornerRadius((size.height + inset * 2f) / 2f),
        style = Stroke(width = stroke),
    )
}

/**
 * Squared season chip for legacy Season/Episode pages.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvSeasonChip(
    season: Season,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var isFocused by remember { mutableStateOf(false) }

    val fill by animateColorAsState(
        targetValue = when {
            isSelected -> SiloPeach
            isFocused -> Color.White.copy(alpha = 0.18f)
            else -> Color.Transparent
        },
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f),
        label = "chipFill",
    )
    val labelColor by animateColorAsState(
        targetValue = if (isSelected) SiloOnPeach else Color.White,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f),
        label = "chipLabel",
    )
    val borderWidth = if (!isSelected && !isFocused) 1.5.dp else 0.dp
    val borderColor = if (!isSelected && !isFocused) Color.White.copy(alpha = 0.25f) else Color.Transparent
    val scale by animateFloatAsState(
        targetValue = (if (isFocused) 1.04f else 1f) * (if (isPressed) 0.97f else 1f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f),
        label = "chipScale",
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .background(fill, SeasonChipShape)
            .border(borderWidth, borderColor, SeasonChipShape)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 13.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = tvSeasonPickerLabel(localizedResources(), season),
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 16.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = labelColor,
        )
    }
}

internal fun tvSeasonPickerLabel(resources: Resources, season: Season): String {
    if (season.isSpecialsForDisplay()) return resources.getString(CommonR.string.detail_specials)
    return season.title?.takeIf { it.isNotBlank() }
        ?: resources.getString(CommonR.string.detail_season, LocaleFormat.integer(season.seasonNumber))
}
