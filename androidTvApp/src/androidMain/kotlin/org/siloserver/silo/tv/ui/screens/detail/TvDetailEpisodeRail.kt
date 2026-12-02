package org.siloserver.silo.tv.ui.screens.detail

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import org.siloserver.silo.common.cards.LocalEpisodeSpoilerPrefs
import org.siloserver.silo.common.i18n.currentFormatLocale
import org.siloserver.silo.common.overlays.wideCardOverlayScale
import org.siloserver.silo.common.ui.components.SpoilerImage
import org.siloserver.silo.common.ui.components.DefaultArtworkKind
import org.siloserver.silo.common.ui.components.ThumbhashImage
import org.siloserver.silo.model.catalog.EpisodeListItem
import org.siloserver.silo.model.catalog.EpisodeCardCaption
import org.siloserver.silo.model.catalog.EpisodeLabel
import org.siloserver.silo.model.catalog.hasMachineTranslatedOverview
import org.siloserver.silo.model.settings.EpisodeSpoilers
import org.siloserver.silo.tv.ui.components.TvMediaCardActions
import org.siloserver.silo.tv.ui.components.TvMediaCardContextMenu
import org.siloserver.silo.tv.ui.components.bidiIsolated
import org.siloserver.silo.tv.ui.focus.requestFocusUntilObserved
import org.siloserver.silo.tv.ui.theme.TvRailScrollBehavior
import org.siloserver.silo.tv.ui.theme.tvRailPinOnFocus
import org.siloserver.silo.tv.ui.theme.SiloOnSurface
import org.siloserver.silo.tv.ui.theme.SiloSecondaryText
import org.siloserver.silo.tv.ui.theme.DarkSurfaceElevated
import org.siloserver.silo.tv.ui.theme.InterFamily
import org.siloserver.silo.tv.ui.theme.CardOutline
import org.siloserver.silo.tv.ui.theme.SiloOnPeach
import org.siloserver.silo.tv.ui.theme.SiloOpsCompactButtonShape
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.SiloPeachGlow
import org.siloserver.silo.tv.ui.theme.cardFocusedScale
import org.siloserver.silo.tv.ui.theme.cardScaled
import androidx.compose.ui.res.stringResource
import org.siloserver.silo.common.R as CommonR
import org.siloserver.silo.common.i18n.text
import org.siloserver.silo.common.i18n.localizedResources
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import java.util.Locale
import org.siloserver.silo.common.i18n.isRightToLeftText
import org.siloserver.silo.common.ui.components.WatchProgressBar
import org.siloserver.silo.common.ui.components.WatchProgressBarDefaults

/** Sleek Obsidian Silk 16:9 cinema still + 2-line caption height below frame. */
@Composable
internal fun tvSeriesEpisodeRailHeight(): Dp {
    return SeriesThumbCardWidth * (9f / 16f) + 46.dp
}

@Composable
internal fun TvSeriesEpisodeRailSkeleton() {
    val cardWidth = SeriesThumbCardWidth
    val stillHeight = cardWidth * (9f / 16f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(tvSeriesEpisodeRailHeight())
            .clipToBounds()
            .padding(horizontal = TvDetailHorizontalInset, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(SeriesThumbSpacing),
    ) {
        repeat(6) {
            Box(
                Modifier
                    .width(cardWidth)
                    .height(stillHeight)
                    .background(DarkSurfaceElevated, SeriesThumbShape),
            )
        }
    }
}

/**
 * Horizontal rail of episode cards for the series/season/episode detail
 * screens — a direct port of tvOS `TVEpisodeRail`. Pressing OK on a card
 * navigates to that episode's own detail page (where the user picks a
 * version, marks watched and starts playback). Container detail pages may use
 * the rail as a browser; the combined Series page uses OK as direct playback,
 * matching tvOS without pushing a second episode-detail page.
 *
 * When `currentContentId` is non-null the matching card is highlighted
 * (white 2dp ring + full-color title), scrolled to the horizontal center
 * on first appearance, and made the default focus target so d-padding down
 * into the rail lands on the episode the user is already viewing.
 */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun TvDetailEpisodeRail(
    episodes: List<EpisodeListItem>,
    onEpisodeSelected: (EpisodeListItem) -> Unit,
    favoriteStates: Map<String, Boolean>,
    onSetWatched: (contentId: String, watched: Boolean) -> Unit,
    onSetFavorite: (contentId: String, favorite: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    currentContentId: String? = null,
    onEpisodeFocused: ((EpisodeListItem) -> Unit)? = null,
    onDirectionUp: (() -> Boolean)? = null,
    usesSeriesGeometry: Boolean = false,
    carouselJump: TvEpisodeCarouselJump? = null,
    hasPreviousEpisodes: Boolean = false,
    hasNextEpisodes: Boolean = false,
    carouselLoadError: Boolean = false,
    onCarouselEdgeRequested: (String, Int) -> Unit = { _, _ -> },
    onCarouselFocusLost: () -> Unit = {},
    /** The series' `episode_labels`; "air_date" (sports) leads each caption with the title, not the code. */
    episodeLabels: String? = null,
) {
    if (episodes.isEmpty()) return

    val layoutDirection = LocalLayoutDirection.current
    val listState = rememberLazyListState()
    val currentIndex = remember(currentContentId, episodes) {
        episodes.indexOfFirst { it.contentId == currentContentId }.takeIf { it >= 0 }
    }
    // The first entry uses next-up/current. Once the viewer browses sideways,
    // retain that exact episode for every Up/Down round-trip through the
    // selector and supporting rails. Keying by the first episode resets this
    // memory on legacy routes. Series keeps it across prepends and appends.
    val episodeSetKey = if (usesSeriesGeometry) "continuous-series" else episodes.first().contentId
    var rememberedFocusedContentId by remember(episodeSetKey) { mutableStateOf<String?>(null) }
    val entryIndex = remember(rememberedFocusedContentId, currentContentId, episodes) {
        val targetId = rememberedFocusedContentId
            ?.takeIf { remembered -> episodes.any { it.contentId == remembered } }
            ?: currentContentId
        episodes.indexOfFirst { it.contentId == targetId }.takeIf { it >= 0 }
    }
    // Default focus target: the remembered episode, falling back to current.
    // Mirrors tvOS's focusedEpisodeContentId plus its suggestedEpisode entry.
    val defaultFocusRequester = remember { FocusRequester() }
    var observedFocusedContentId by remember { mutableStateOf<String?>(null) }

    // The jump can arrive before its season joins the continuous rail (the
    // selected season publishes ahead of the carousel window). Key on whether
    // the target is present so the jump still lands once that season arrives.
    val jumpTargetPresent = carouselJump != null &&
        episodes.any { it.contentId == carouselJump.contentId }
    LaunchedEffect(carouselJump, jumpTargetPresent) {
        val jump = carouselJump ?: return@LaunchedEffect
        val index = episodes.indexOfFirst { it.contentId == jump.contentId }
        if (index < 0) return@LaunchedEffect
        rememberedFocusedContentId = jump.contentId
        listState.scrollToItem(index + if (hasPreviousEpisodes) 1 else 0)
        if (jump.requestFocus) {
            requestFocusUntilObserved(
                maxAttempts = 8,
                awaitAttempt = { withFrameNanos { } },
                requestFocus = defaultFocusRequester::requestFocus,
                isFocused = { observedFocusedContentId == jump.contentId },
            )
        }
    }

    // Auto-center the suggested episode ONCE when this season's rail appears
    // (parity with tvOS `scrollTo(..., anchor: .center)`). Do not key this on
    // currentContentId: Series focus intentionally updates that id for every
    // Left/Right step. Re-running this centering animation would race the
    // one-shot tvRailPinOnFocus glide and make Right visually travel backward
    // even though focus reached the correct episode.
    //
    // The rail can mount before the suggested episode is in it: a Continue
    // Watching entry into Season 2 may first show a cached or default Season 1,
    // and Season 2 joins the continuous rail later. Wait for the target to
    // appear instead of giving up, but center at most once, and never after the
    // viewer has started browsing the rail.
    var initialCenterDone by remember(episodeSetKey) { mutableStateOf(false) }
    LaunchedEffect(episodeSetKey, currentIndex != null) {
        if (initialCenterDone || rememberedFocusedContentId != null) return@LaunchedEffect
        val target = currentIndex ?: return@LaunchedEffect
        initialCenterDone = true
        val itemIndex = target + if (hasPreviousEpisodes) 1 else 0
        listState.scrollToItem(itemIndex)
        val info = listState.layoutInfo
        val item = info.visibleItemsInfo.firstOrNull { it.index == itemIndex }
            ?: return@LaunchedEffect
        val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2f
        val itemCenter = item.offset + item.size / 2f
        // Instant: the rail is only just appearing, so a slide reads as a jump.
        listState.scrollBy(itemCenter - viewportCenter)
    }

    // When the previous season loads it replaces the "Loading episodes…"
    // placeholder. LazyRow keeps its place by the first visible item's key, so
    // if that was the placeholder it would fall back to index 0 and snap the
    // rail to the series' first episode. Put the episode that replaces the
    // placeholder in the placeholder's exact slot instead, so nothing moves.
    val lastFirstEpisodeId = remember { arrayOfNulls<String>(1) }
    SideEffect {
        val newFirstId = episodes.first().contentId
        val oldFirstId = lastFirstEpisodeId[0]
        lastFirstEpisodeId[0] = newFirstId
        if (oldFirstId == null || oldFirstId == newFirstId) return@SideEffect
        if (listState.layoutInfo.visibleItemsInfo.firstOrNull()?.key != PreviousSeasonPlaceholderKey) {
            return@SideEffect
        }
        val oldFirstIndex = episodes.indexOfFirst { it.contentId == oldFirstId }
        if (oldFirstIndex <= 0) return@SideEffect
        listState.requestScrollToItem(
            index = oldFirstIndex - 1 + if (hasPreviousEpisodes) 1 else 0,
            scrollOffset = listState.firstVisibleItemScrollOffset,
        )
    }

    // Series only, on first appearance: keep the skeleton up until the
    // starting episode and the season before it are in the rail, so the rail
    // appears already in place. Otherwise it shows a half-loaded row (a
    // "Loading episodes…" card and a couple of episodes), then slides when the
    // earlier season fills in. Capped so a slow season load can't hide it.
    var revealed by remember(episodeSetKey) { mutableStateOf(!usesSeriesGeometry) }
    val startSettled = (currentContentId == null || currentIndex != null) && !hasPreviousEpisodes
    LaunchedEffect(revealed) {
        if (revealed) return@LaunchedEffect
        delay(InitialRevealTimeoutMillis)
        revealed = true
    }
    LaunchedEffect(revealed, startSettled) {
        if (revealed || !startSettled) return@LaunchedEffect
        // Let the centering scroll above land before the rail shows.
        repeat(2) { withFrameNanos { } }
        revealed = true
    }

    TvRailScrollBehavior {
    Box {
    LazyRow(
        modifier = modifier
            .graphicsLayer { alpha = if (revealed) 1f else 0f }
            .fillMaxWidth()
            .then(if (usesSeriesGeometry) Modifier.height(tvSeriesEpisodeRailHeight()) else Modifier)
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
            .onFocusChanged {
                if (it.hasFocus) revealed = true else onCarouselFocusLost()
            }
            .focusGroup()
            .then(
                if (entryIndex != null) {
                    Modifier.focusProperties { enter = { defaultFocusRequester } }
                } else {
                    Modifier
                },
            ),
        state = listState,
        contentPadding = PaddingValues(
            horizontal = TvDetailHorizontalInset,
            // Compact Series padding keeps the lowered episode band within the
            // fixed primary viewport beneath the selector and season controls.
            vertical = if (usesSeriesGeometry) 6.dp else 16.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(if (usesSeriesGeometry) SeriesThumbSpacing else 18.dp),
    ) {
        if (hasPreviousEpisodes) {
            item(key = PreviousSeasonPlaceholderKey, contentType = "episode-loading") {
                TvEpisodeBoundaryPlaceholder(carouselLoadError)
            }
        }
        itemsIndexed(
            episodes,
            key = { _, episode -> episode.contentId },
            contentType = { _, _ -> "episode-card" },
        ) { index, episode ->
            val isCurrent = episode.contentId == currentContentId
            val isEntryTarget = index == entryIndex
            val onCardClick = remember(episode, onEpisodeSelected) { { onEpisodeSelected(episode) } }
            val onCardSetWatched = remember(episode.contentId, onSetWatched) {
                { watched: Boolean -> onSetWatched(episode.contentId, watched) }
            }
            val onCardSetFavorite = remember(episode.contentId, onSetFavorite) {
                { favorite: Boolean -> onSetFavorite(episode.contentId, favorite) }
            }
            TvDetailEpisodeCard(
                episode = episode,
                isCurrent = isCurrent,
                isFavorite = favoriteStates[episode.contentId] ?: false,
                onClick = onCardClick,
                onSetWatched = onCardSetWatched,
                onSetFavorite = onCardSetFavorite,
                usesSeriesGeometry = usesSeriesGeometry,
                episodeLabels = episodeLabels,
                modifier = Modifier
                    .tvRailPinOnFocus(
                        listState,
                        index + if (hasPreviousEpisodes) 1 else 0,
                        TvDetailHorizontalInset,
                    )
                    .onPreviewKeyEvent { event ->
                        val direction = episodeCarouselDirection(event.key, layoutDirection)
                        if (direction == 0 || event.type != KeyEventType.KeyDown) {
                            false
                        } else if (usesSeriesGeometry && (
                            (direction == -1 && index == 0) ||
                                (direction == 1 && index == episodes.lastIndex)
                        )) {
                            if ((direction < 0 && hasPreviousEpisodes) || (direction > 0 && hasNextEpisodes)) {
                                onCarouselEdgeRequested(episode.contentId, direction)
                            }
                            // At the real series ends, horizontal input stays in this rail.
                            true
                        } else false
                    }
                    .onFocusChanged { focusState ->
                        if (focusState.isFocused) {
                            observedFocusedContentId = episode.contentId
                            rememberedFocusedContentId = episode.contentId
                            onEpisodeFocused?.invoke(episode)
                        } else if (observedFocusedContentId == episode.contentId) {
                            observedFocusedContentId = null
                        }
                    }
                    .then(
                        if (isEntryTarget) {
                            Modifier.focusRequester(defaultFocusRequester)
                        } else {
                            Modifier
                        },
                    ),
            )
        }
        if (hasNextEpisodes) {
            item(key = "next-season-loading", contentType = "episode-loading") {
                TvEpisodeBoundaryPlaceholder(carouselLoadError)
            }
        }
    }
    if (!revealed) TvSeriesEpisodeRailSkeleton()
    }
    }
}

private const val InitialRevealTimeoutMillis = 1_000L

private const val PreviousSeasonPlaceholderKey = "previous-season-loading"

@Composable
private fun TvEpisodeBoundaryPlaceholder(failed: Boolean) {
    Box(
        modifier = Modifier
            .width(SeriesThumbCardWidth)
            .height(SeriesThumbCardWidth * (9f / 16f))
            .background(DarkSurfaceElevated, SeriesThumbShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(
                if (failed) CommonR.string.detail_episodes_pressToRetry else CommonR.string.detail_episodes_loading,
            ),
            fontSize = 12.sp,
            color = SiloSecondaryText,
        )
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun TvDetailEpisodeCard(
    episode: EpisodeListItem,
    isCurrent: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onSetWatched: (Boolean) -> Unit,
    onSetFavorite: (Boolean) -> Unit,
    usesSeriesGeometry: Boolean,
    episodeLabels: String?,
    modifier: Modifier = Modifier,
) {
    // Combined Series page uses sleek Silo Final 16:9 cinema thumbs with an
    // overlaid top-left episode pill so the hero keeps generous cinematic space.
    // Legacy season/episode routes keep their full captioned card layout.
    val cardWidth = if (usesSeriesGeometry) SeriesThumbCardWidth else 230.dp.cardScaled()
    val spoilers = LocalEpisodeSpoilerPrefs.current
    val unwatched = EpisodeSpoilers.isUnwatched(episode.userData)
    val visibleOverview = episode.overview
        ?.takeIf { it.isNotBlank() && !spoilers.hidesOverview(unwatched) }
    val stillHeight = if (usesSeriesGeometry) cardWidth * (9f / 16f) else 130.dp.cardScaled()
    val shape = if (usesSeriesGeometry) SeriesThumbShape else LegacyThumbShape

    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    var menuExpanded by remember(episode.contentId) { mutableStateOf(false) }
    val actions = remember(episode.contentId, onSetWatched, onSetFavorite) {
        TvMediaCardActions(
            onSetWatched = onSetWatched,
            onToggleFavorite = onSetFavorite,
        )
    }

    val focusedScale = if (usesSeriesGeometry) cardFocusedScale(1.06f) else cardFocusedScale()
    val scale by animateFloatAsState(
        targetValue = if (isFocused) focusedScale else 1f,
        animationSpec = tween(durationMillis = 180),
        label = "episodeCardScale",
    )
    val decodeSizePx = with(LocalDensity.current) { cardWidth.roundToPx() }

    Column(
        modifier = modifier
            .width(cardWidth)
            .then(
                if (usesSeriesGeometry) {
                    Modifier
                } else {
                    Modifier.graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                },
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = { menuExpanded = true },
            ),
        verticalArrangement = Arrangement.spacedBy(if (usesSeriesGeometry) 5.dp else 9.dp),
    ) {
        TvMediaCardContextMenu(
            expanded = menuExpanded,
            onDismiss = { menuExpanded = false },
            actions = actions,
            isPlayed = episode.userData?.played == true,
            isFavorite = isFavorite,
            isInWatchlist = false,
        )

        // Sticker-Free 16:9 Episode Still
        Box(
            modifier = Modifier
                .width(cardWidth)
                .height(stillHeight)
                .then(
                    if (usesSeriesGeometry) {
                        Modifier.graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                    } else {
                        Modifier
                    },
                )
                .clip(shape)
                .background(DarkSurfaceElevated)
                .then(
                    if (isFocused || isCurrent) {
                        Modifier.border(
                            width = if (isFocused) 2.dp else 1.5.dp,
                            color = if (isFocused) Color(0xFFF6F1E7) else Color(0xFFE5D1B0).copy(alpha = 0.65f),
                            shape = shape,
                        )
                    } else {
                        Modifier.border(1.dp, Color(0xFFF6F1E7).copy(alpha = 0.13f), shape)
                    },
                ),
        ) {
            SpoilerImage(
                url = episode.stillUrl,
                thumbhash = episode.stillThumbhash,
                hidden = spoilers.hidesImage(unwatched, episode.stillIsEpisodeStill),
                contentDescription = episode.title,
                contentScale = ContentScale.Crop,
                decodeSizePx = decodeSizePx,
                crossfadeMillis = 0,
                modifier = Modifier.fillMaxSize(),
                defaultArtwork = DefaultArtworkKind.Tv,
            )

            if (!usesSeriesGeometry && episode.userData?.played == true) {
                val checkScale = wideCardOverlayScale()
                Box(
                    modifier = Modifier
                        .padding(6.dp * checkScale)
                        .size(18.dp * checkScale)
                        .clip(CircleShape)
                        .background(SiloPeach)
                        .align(Alignment.TopEnd),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = SiloOnPeach,
                        modifier = Modifier.size(9.dp * checkScale),
                    )
                }
            }

            episode.progressFraction()?.let { fraction ->
                WatchProgressBar(fraction, height = WatchProgressBarDefaults.TvHeight)
            }
        }

        if (usesSeriesGeometry) {
            val dateLocale = currentFormatLocale()
            val shortCode = remember(episode.seasonNumber, episode.episodeNumber, episode.airDate, episodeLabels, dateLocale) {
                if (EpisodeLabel.labelsByAirDate(episodeLabels)) {
                    abbreviatedEpisodeDate(episode.airDate, dateLocale) ?: "E${episode.episodeNumber}"
                } else if (episode.seasonNumber == 0) {
                    "SP${episode.episodeNumber}"
                } else {
                    "E${episode.episodeNumber}"
                }
            }
            val epTitle = episode.title?.trim().orEmpty().ifBlank { "Episode ${episode.episodeNumber}" }
            val metaText = remember(episode.runtime, episode.airDate, dateLocale) {
                buildList {
                    episode.runtime?.takeIf { it > 0 }?.let { add("${it}m") }
                    abbreviatedEpisodeDate(episode.airDate, dateLocale)?.let { add(it) }
                }.joinToString(" · ")
            }
            val isWatched = episode.userData?.played == true
            val isWatching = !isWatched && episode.progressFraction() != null

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = shortCode,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        fontSize = 9.5.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE5D1B0),
                        maxLines = 1,
                    )
                    Text(
                        text = epTitle,
                        fontSize = 10.5.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isFocused || isCurrent) Color(0xFFF6F1E7) else Color(0xFFF5F2EC).copy(alpha = 0.86f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (isWatched || isWatching) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(if (isWatched) Color(0xFF4ADE80) else Color(0xFFE5D1B0)),
                        )
                    }
                    Text(
                        text = metaText.ifBlank { if (isWatched) "Watched" else "" },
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

        if (!usesSeriesGeometry) {
            val resources = localizedResources()
            val configuration = LocalConfiguration.current
            val dateLocale = currentFormatLocale()
            val rtl = isRightToLeftText()
            val title = remember(episode, configuration, episodeLabels, dateLocale) {
                val episodeForCaption = if (rtl || EpisodeLabel.labelsByAirDate(episodeLabels)) {
                    episode
                } else {
                    episode.copy(title = episode.title?.trim()?.let { bidiIsolated(it, false) })
                }
                EpisodeCardCaption.title(episodeForCaption, episodeLabels).text(resources)
            }
            val metadata = remember(episode, configuration, dateLocale) {
                EpisodeCardCaption.metadata(
                    airDate = abbreviatedEpisodeDate(episode.airDate, dateLocale),
                    runtimeMinutes = episode.runtime,
                )?.text(resources)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = CaptionTitleStyle,
                    color = if (isCurrent || isFocused) SiloOnSurface else SiloOnSurface.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = metadata.orEmpty(),
                        style = CaptionMetadataStyle,
                        color = SiloOnSurface.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (visibleOverview != null &&
                        hasMachineTranslatedOverview(episode.machineTranslatedFields)
                    ) {
                        TvMachineTranslatedLabel(compact = true, iconSize = 12.dp)
                    }
                }
                Text(
                    text = visibleOverview.orEmpty(),
                    style = CaptionOverviewStyle,
                    color = SiloSecondaryText,
                    minLines = 3,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private val SeriesThumbCardWidth = 152.dp
private val SeriesThumbSpacing = 12.dp
private val SeriesThumbShape = RoundedCornerShape(10.dp)
private val LegacyThumbShape = RoundedCornerShape(5.dp)
private val SeriesBadgeShape = SiloOpsCompactButtonShape
private val SeriesBadgeBg = Color(0xB80B0A09)
private val SeriesThumbBadgeStyle = TextStyle(
    fontFamily = InterFamily,
    fontSize = 10.5.sp,
    lineHeight = 13.sp,
    fontWeight = FontWeight.SemiBold,
)
private val CaptionTitleStyle = TextStyle(
    fontFamily = InterFamily,
    fontSize = 18.sp,
    lineHeight = 22.sp,
    fontWeight = FontWeight.SemiBold,
    textDirection = TextDirection.Content,
    textAlign = TextAlign.Left,
)
private val CaptionMetadataStyle = TextStyle(
    fontFamily = InterFamily,
    fontSize = 14.sp,
    lineHeight = 17.sp,
    fontWeight = FontWeight.Medium,
)
private val CaptionOverviewStyle = TextStyle(
    fontFamily = InterFamily,
    fontSize = 16.sp,
    lineHeight = 20.sp,
    fontWeight = FontWeight.Normal,
    textDirection = TextDirection.Content,
    textAlign = TextAlign.Left,
)

// Shared with the hero facts row (tvOS parity), so the card dates agree with it.
private fun abbreviatedEpisodeDate(raw: String?, locale: Locale): String? =
    TvDetailMetadata.abbreviatedDate(raw, locale = locale)

private fun EpisodeListItem.progressFraction(): Float? {
    val user = userData ?: return null
    val pos = user.positionSeconds ?: return null
    val dur = user.durationSeconds ?: return null
    if (dur <= 0 || pos <= 0 || pos >= dur) return null
    return (pos / dur).toFloat().coerceIn(0f, 1f)
}


internal fun episodeCarouselDirection(key: Key, layoutDirection: LayoutDirection): Int {
    val physicalDirection = when (key) {
        Key.DirectionLeft -> -1
        Key.DirectionRight -> 1
        else -> 0
    }
    return if (layoutDirection == LayoutDirection.Rtl) -physicalDirection else physicalDirection
}

private val SeriesThumbScrimBrush = androidx.compose.ui.graphics.Brush.verticalGradient(
    0.00f to Color.Transparent,
    0.45f to Color.Transparent,
    1.00f to Color(0xE60B0A09),
)
