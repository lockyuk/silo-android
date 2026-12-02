package org.siloserver.silo.tv.ui.screens.boxset

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import java.io.File
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.siloserver.silo.common.R as CommonR
import org.siloserver.silo.common.i18n.text
import org.siloserver.silo.common.settings.LocalShowTitleArt
import org.siloserver.silo.common.settings.titleLogoUrl
import org.siloserver.silo.common.ui.OnViewerAccessChanged
import org.siloserver.silo.common.ui.components.DefaultArtworkKind
import org.siloserver.silo.common.ui.components.ThumbhashImage
import org.siloserver.silo.domain.MediaActionsCoordinator
import org.siloserver.silo.model.catalog.BrowseItem
import org.siloserver.silo.model.catalog.CatalogBoxSetDetail
import org.siloserver.silo.model.catalog.DisplayRating
import org.siloserver.silo.model.catalog.boxSetNextMovie
import org.siloserver.silo.model.catalog.boxSetResumePosition
import org.siloserver.silo.model.catalog.playLabel
import org.siloserver.silo.model.catalog.yearsLabel
import org.siloserver.silo.network.AccessChangeSignals
import org.siloserver.silo.network.ApiResult
import org.siloserver.silo.network.apiv2.FanartPluginLogo
import org.siloserver.silo.network.apiv2.FanartPluginV2Api
import org.siloserver.silo.repository.CatalogRepository
import org.siloserver.silo.tv.ui.components.TvCatalogEmptyState
import org.siloserver.silo.tv.ui.components.TvDialogOption
import org.siloserver.silo.tv.ui.components.TvErrorScreen
import org.siloserver.silo.tv.ui.components.TvInlineReviewsCapsule
import org.siloserver.silo.tv.ui.components.TvLoadingScreen
import org.siloserver.silo.tv.ui.components.TvOptionDialog
import org.siloserver.silo.tv.ui.components.TvPageBreadcrumb
import org.siloserver.silo.tv.ui.components.TvPageBreadcrumbTopInset
import org.siloserver.silo.tv.ui.components.TvPrimaryPillButton
import org.siloserver.silo.tv.ui.components.rememberAmbientBackdropTintState
import org.siloserver.silo.tv.ui.components.trimTransparentLogo
import org.siloserver.silo.tv.ui.components.tvCardActions
import org.siloserver.silo.tv.ui.components.withMembershipChanges
import org.siloserver.silo.tv.ui.focus.TvContentInitialFocusMaxAttempts
import org.siloserver.silo.tv.ui.focus.requestFocusUntilObserved
import org.siloserver.silo.tv.ui.screens.detail.TvDetailFixedBackdrop
import org.siloserver.silo.tv.ui.screens.detail.TvDetailHorizontalInset
import org.siloserver.silo.tv.ui.screens.detail.tvDetailPageSurfaceColor
import org.siloserver.silo.tv.ui.screens.watchparty.TvWatchPartyPlayGuardDialog
import org.siloserver.silo.tv.ui.screens.watchparty.rememberTvWatchPartyPlayGuard
import org.siloserver.silo.tv.ui.theme.GlassBorderTop
import org.siloserver.silo.tv.ui.theme.SiloOnPeach
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.viewmodel.BoxSetViewModel

private val BoxSilkIvory = Color(0xFFF6F1E7)
private val BoxSilkEspresso = Color(0xFF14110E)
private val BoxSilkChampagne = Color(0xFFE5D1B0)
private val BoxSilkEmerald = Color(0xFF4ADE80)
private val BoxSilkMuted = Color(0xFFF5F2EC).copy(alpha = 0.50f)
private val BoxSilkHairline = Color(0xFFF6F1E7).copy(alpha = 0.11f)
private val MarathonGlassPanel = Color(0xD1141210)

/**
 * Box Set Collection — Timeline Marathon layout:
 * - Constant dynamic backdrop crossfading to the focused movie
 * - Top-left canonical breadcrumb, bold franchise title, overview, and Continue/Open actions
 * - Top-right smoked-glass Marathon Stats Card (watched progress, total & remaining runtime, span, avg rating)
 * - Bottom chronological poster rail anchored to a glowing release-year timeline spine
 */
@Composable
fun TvBoxSetScreen(
    boxSetId: String,
    libraryId: String,
    onBack: () -> Unit,
    onPlayMovie: (contentId: String, resumePositionSeconds: Double?) -> Unit,
    onOpenMovie: (contentId: String) -> Unit,
    viewModel: BoxSetViewModel = koinViewModel(
        key = "box-set-$libraryId-$boxSetId",
        parameters = { parametersOf(boxSetId, libraryId) },
    ),
) {
    BackHandler(enabled = true) { onBack() }
    val watchPartyPlayGuard = rememberTvWatchPartyPlayGuard()
    val guardedPlayMovie: (String, Double?) -> Unit = { contentId, resumePositionSeconds ->
        watchPartyPlayGuard.requestPlay { onPlayMovie(contentId, resumePositionSeconds) }
    }
    TvWatchPartyPlayGuardDialog(watchPartyPlayGuard)
    OnViewerAccessChanged(koinInject<AccessChangeSignals>(), viewModel.accessChanges) { viewModel.refreshAfterAccessChange() }
    val state by viewModel.uiState.collectAsState()
    val detail = state.detail
    when {
        detail != null -> BoxSetContent(detail, viewModel, guardedPlayMovie, onOpenMovie)
        state.unavailable -> TvCatalogEmptyState(
            message = stringResource(CommonR.string.boxSets_unavailableMessage),
            modifier = Modifier.fillMaxSize(),
        )
        state.error != null -> TvErrorScreen(message = state.error?.text().orEmpty(), onRetry = viewModel::retry)
        else -> TvLoadingScreen()
    }
}

@OptIn(ExperimentalComposeUiApi::class, ExperimentalTvMaterial3Api::class)
@Composable
private fun BoxSetContent(
    detail: CatalogBoxSetDetail,
    viewModel: BoxSetViewModel,
    onPlayMovie: (contentId: String, resumePositionSeconds: Double?) -> Unit,
    onOpenMovie: (contentId: String) -> Unit,
) {
    val boxSet = detail.boxSet
    val next = boxSetNextMovie(detail.items)
    val coordinator: MediaActionsCoordinator = koinInject()
    val catalogRepository: CatalogRepository = koinInject()
    val fanartPluginApi: FanartPluginV2Api = koinInject()
    val context = LocalContext.current.applicationContext
    val membershipActions by coordinator.memberships.actions.collectAsState()

    val movies = remember(detail.items, membershipActions) {
        detail.items.map { movie ->
            movie.copy(
                userState = coordinator.withMembershipChanges(movie.contentId, movie.userState, membershipActions),
            )
        }
    }
    val nextIndex = remember(movies, next?.contentId) {
        movies.indexOfFirst { it.contentId == next?.contentId }.coerceAtLeast(0)
    }

    val playFocus = remember { FocusRequester() }
    val movieReturnFocus = remember { FocusRequester() }
    val firstMovieFocus = remember { FocusRequester() }
    val rowState = rememberLazyListState()

    var returnIndex by rememberSaveable { mutableIntStateOf(-1) }
    var restoreRequest by remember { mutableIntStateOf(0) }
    var playFocusRequest by remember { mutableIntStateOf(0) }
    var screenHasFocus by remember { mutableStateOf(false) }
    var playFocused by remember { mutableStateOf(false) }
    var focusedMovieIndex by rememberSaveable(boxSet.id) { mutableIntStateOf(nextIndex) }
    var focusedCardActive by remember { mutableStateOf(false) }
    var menuMovie by remember { mutableStateOf<BrowseItem?>(null) }

    // Fetch + cache box set clearlogo (Silo URL or installed community.fanart-tv plugin)
    // and pre-decode into Coil's memory & disk cache so it renders immediately.
    val showTitleArt = LocalShowTitleArt.current
    var fanartBoxSetLogo by remember(boxSet.id) {
        mutableStateOf(BoxSetClearLogoCache.getBoxSetPluginLogo(boxSet.id))
    }
    LaunchedEffect(boxSet.id, boxSet.logoUrl, showTitleArt) {
        if (!showTitleArt) return@LaunchedEffect
        val loader = SingletonImageLoader.get(context)
        val localBoxSetUrl = boxSet.logoUrl?.takeIf { it.isNotBlank() }
        if (localBoxSetUrl != null) {
            buildBoxSetLogoImageRequest(
                context = context,
                logoUrl = localBoxSetUrl,
                fanartLogo = null,
                diskFile = null,
            )?.let { loader.enqueue(it) }
        } else {
            val cached = BoxSetClearLogoCache.getBoxSetPluginLogo(boxSet.id)
                ?: fanartPluginApi.getCollectionLogo(boxSet.id)?.also { resolved ->
                    BoxSetClearLogoCache.putBoxSetPluginLogo(context, boxSet.id, resolved)
                }
            fanartBoxSetLogo = cached
            if (cached != null) {
                buildBoxSetLogoImageRequest(
                    context = context,
                    logoUrl = null,
                    fanartLogo = cached,
                    diskFile = BoxSetClearLogoCache.diskFileForKey(context, cached.cacheKey),
                )?.let { loader.enqueue(it) }
            }
        }
    }

    // Eagerly resolve, download, trim, and cache ALL box set item clearlogos
    // (memory + disk + Coil trimmed bitmap cache) as soon as the box set page opens
    // so stepping across films in the dock swaps logos instantaneously with zero pop-in.
    val movieLogos = remember(boxSet.id) {
        mutableStateMapOf<String, String?>().apply {
            movies.forEach { movie ->
                BoxSetClearLogoCache.getItemLogo(movie.contentId)?.let { cached ->
                    put(movie.contentId, cached.logoUrl)
                }
            }
        }
    }
    val moviePluginLogos = remember(boxSet.id) {
        mutableStateMapOf<String, FanartPluginLogo?>().apply {
            movies.forEach { movie ->
                BoxSetClearLogoCache.getItemLogo(movie.contentId)?.let { cached ->
                    put(movie.contentId, cached.pluginLogo)
                }
            }
        }
    }
    LaunchedEffect(boxSet.id, movies, showTitleArt) {
        if (!showTitleArt) return@LaunchedEffect
        val loader = SingletonImageLoader.get(context)
        val semaphore = Semaphore(permits = 4)
        // Prioritize the initially focused film first, then hydrate & cache every remaining film.
        val prioritized = buildList {
            movies.getOrNull(focusedMovieIndex)?.let { add(it) }
            movies.forEach { if (it.contentId != firstOrNull()?.contentId) add(it) }
        }
        coroutineScope {
            prioritized.map { movie ->
                async {
                    semaphore.withPermit {
                        val existing = BoxSetClearLogoCache.getItemLogo(movie.contentId)
                        val resolvedEntry = if (existing != null) {
                            movieLogos[movie.contentId] = existing.logoUrl
                            moviePluginLogos[movie.contentId] = existing.pluginLogo
                            existing
                        } else {
                            val res = catalogRepository.getItemDetailForPrefetch(movie.contentId)
                            if (res is ApiResult.Success) {
                                val localLogo = res.data.logoUrl?.takeIf { it.isNotBlank() }
                                if (localLogo != null) {
                                    BoxSetClearLogoCache.putItemLogo(
                                        context = context,
                                        contentId = movie.contentId,
                                        logoUrl = localLogo,
                                        pluginLogo = null,
                                    ).also {
                                        movieLogos[movie.contentId] = localLogo
                                    }
                                } else {
                                    val pluginLogo = fanartPluginApi.getTitleLogo(
                                        mediaType = "movie",
                                        tmdbId = res.data.tmdbId?.trim()?.toIntOrNull(),
                                        tvdbId = res.data.tvdbId?.trim()?.toIntOrNull(),
                                        title = res.data.title,
                                        year = res.data.year.takeIf { it > 0 },
                                    )
                                    BoxSetClearLogoCache.putItemLogo(
                                        context = context,
                                        contentId = movie.contentId,
                                        logoUrl = pluginLogo?.fallbackUrl,
                                        pluginLogo = pluginLogo,
                                    ).also {
                                        moviePluginLogos[movie.contentId] = pluginLogo
                                        movieLogos[movie.contentId] = pluginLogo?.fallbackUrl
                                    }
                                }
                            } else {
                                null
                            }
                        }

                        if (resolvedEntry != null) {
                            val effectiveUrl = resolvedEntry.logoUrl?.takeIf { it.isNotBlank() }
                            val diskFile = resolvedEntry.pluginLogo?.cacheKey?.let {
                                BoxSetClearLogoCache.diskFileForKey(context, it)
                            }
                            buildBoxSetLogoImageRequest(
                                context = context,
                                logoUrl = effectiveUrl,
                                fanartLogo = resolvedEntry.pluginLogo,
                                diskFile = diskFile,
                            )?.let { req ->
                                // Execute (not just enqueue) under the 4-permit semaphore so the
                                // trimmed bitmap is decoded into Coil's memory & disk cache now.
                                loader.execute(req)
                            }
                        }
                    }
                }
            }.awaitAll()
        }
    }

    val activeMovieIndex = when {
        focusedMovieIndex in movies.indices -> focusedMovieIndex
        nextIndex in movies.indices -> nextIndex
        else -> 0
    }
    val activeMovie = movies.getOrNull(activeMovieIndex)

    LifecycleResumeEffect(viewModel) {
        viewModel.onScreenResumed()
        if (returnIndex >= 0) restoreRequest += 1 else playFocusRequest += 1
        onPauseOrDispose {}
    }

    LaunchedEffect(Unit) {
        if (returnIndex >= 0 || next == null) return@LaunchedEffect
        requestFocusUntilObserved(
            maxAttempts = TvContentInitialFocusMaxAttempts,
            awaitAttempt = { withFrameNanos { } },
            requestFocus = playFocus::requestFocus,
            isFocused = { playFocused },
        )
    }
    LaunchedEffect(playFocusRequest) {
        if (playFocusRequest <= 1 || returnIndex >= 0 || next == null || screenHasFocus) return@LaunchedEffect
        requestFocusUntilObserved(
            maxAttempts = TvContentInitialFocusMaxAttempts,
            awaitAttempt = { withFrameNanos { } },
            requestFocus = playFocus::requestFocus,
            isFocused = { playFocused },
        )
    }
    LaunchedEffect(restoreRequest) {
        if (restoreRequest == 0 || returnIndex < 0) return@LaunchedEffect
        val target = returnIndex.coerceIn(0, (movies.size - 1).coerceAtLeast(0))
        rowState.scrollToItem(target)
        withFrameNanos { }
        requestFocusUntilObserved(
            maxAttempts = TvContentInitialFocusMaxAttempts,
            awaitAttempt = { withFrameNanos { } },
            requestFocus = movieReturnFocus::requestFocus,
            isFocused = { focusedCardActive && focusedMovieIndex == target },
        )
        returnIndex = -1
    }

    val backdropUrl = activeMovie?.backdropUrl?.takeIf { it.isNotBlank() } ?: boxSet.backdropUrl
    val backdropThumbhash = activeMovie?.backdropThumbhash?.takeIf { it.isNotBlank() } ?: boxSet.backdropThumbhash
    val tint = rememberAmbientBackdropTintState()
    LaunchedEffect(backdropUrl) { tint.set(item = null, url = backdropUrl) }

    // Compute real Marathon Stats across the box set's movies.
    val stats = remember(movies, boxSet) {
        val totalCount = maxOf(boxSet.movieCount, movies.size)
        val watchedCount = movies.count { it.userState?.played == true }.coerceAtLeast(boxSet.playedCount)
        val totalMinutes = movies.sumOf { movieRuntimeMinutes(it) }
        val remainingMinutes = movies.sumOf { movie ->
            if (movie.userState?.played == true) {
                0
            } else {
                val mins = movieRuntimeMinutes(movie)
                val posMins = ((movie.positionSeconds ?: 0.0) / 60.0).roundToInt().coerceAtLeast(0)
                (mins - posMins).coerceAtLeast(0)
            }
        }
        val imdbScores = movies.mapNotNull { it.ratingImdb?.takeIf { r -> r > 0.0 } ?: it.ratingTmdb?.takeIf { r -> r > 0.0 } }
        val avgImdb = if (imdbScores.isNotEmpty()) imdbScores.average() else null
        val rtScores = movies.mapNotNull { it.ratingRtCritic?.takeIf { r -> r > 0 } }
        val avgRt = if (rtScores.isNotEmpty()) rtScores.average().roundToInt() else null
        BoxSetMarathonStats(
            watchedCount = watchedCount,
            totalCount = totalCount,
            totalMinutes = totalMinutes,
            remainingMinutes = remainingMinutes,
            avgImdb = avgImdb,
            avgRt = avgRt,
        )
    }
    val spanLabel = boxSet.yearsLabel()?.text() ?: "—"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onFocusChanged { screenHasFocus = it.hasFocus }
            .background(tvDetailPageSurfaceColor(tint.accent)),
    ) {
        var unwatchedFirst by rememberSaveable(boxSet.id) { mutableStateOf(false) }
        val orderedMovies = remember(movies, unwatchedFirst) {
            if (unwatchedFirst) {
                movies.filter { it.userState?.played != true } + movies.filter { it.userState?.played == true }
            } else {
                movies
            }
        }
        val activeOrderedIndex = focusedMovieIndex.coerceIn(0, (orderedMovies.size - 1).coerceAtLeast(0))
        val displayedMovie = orderedMovies.getOrNull(activeOrderedIndex) ?: activeMovie
        val originalPartNumber = remember(displayedMovie, movies) {
            val idx = movies.indexOfFirst { it.contentId == displayedMovie?.contentId }
            if (idx >= 0) idx + 1 else activeOrderedIndex + 1
        }
        val boxRatings = remember(displayedMovie, stats) {
            buildList {
                displayedMovie?.ratingImdb?.takeIf { it > 0.0 }?.let {
                    add(DisplayRating(source = "imdb", name = "IMDb", score = it * 10.0, display = String.format(Locale.US, "%.1f", it)))
                }
                displayedMovie?.ratingRtCritic?.takeIf { it > 0 }?.let {
                    add(DisplayRating(source = "rt_critic", name = "RT", score = it.toDouble(), display = "$it%"))
                }
                if (stats.totalCount > 0) {
                    val pct = (stats.watchedCount.toDouble() / stats.totalCount.toDouble()) * 100.0
                    add(DisplayRating(source = "watched", name = "WATCHED", score = pct.coerceAtLeast(10.0), display = "${stats.watchedCount}/${stats.totalCount}"))
                }
            }
        }
        val displayedBackdropUrl = displayedMovie?.backdropUrl?.takeIf { it.isNotBlank() } ?: boxSet.backdropUrl
        val displayedBackdropThumbhash = displayedMovie?.backdropThumbhash?.takeIf { it.isNotBlank() } ?: boxSet.backdropThumbhash
        LaunchedEffect(displayedBackdropUrl) { tint.set(item = null, url = displayedBackdropUrl) }

        // Constant full-screen backdrop that crossfades per focused film
        TvDetailFixedBackdrop(
            title = displayedMovie?.title ?: boxSet.title,
            backdropUrl = displayedBackdropUrl,
            backdropThumbhash = displayedBackdropThumbhash,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = TvDetailHorizontalInset,
                    end = TvDetailHorizontalInset,
                    top = TvPageBreadcrumbTopInset,
                    bottom = 18.dp,
                ),
        ) {
            // 1. Clean Obsidian Silk Whisper Breadcrumb (no redundant back pill or cool-slate badge)
            Row(
                modifier = Modifier.height(22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TvPageBreadcrumb(text = "COLLECTION  ·  ${stats.totalCount} TITLES  ·  $spanLabel")
                Text(
                    text = "·",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = BoxSilkChampagne.copy(alpha = 0.50f),
                )
                Text(
                    text = "${stats.watchedCount} OF ${stats.totalCount} WATCHED",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.5.sp,
                    lineHeight = 12.sp,
                    letterSpacing = 1.2.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BoxSilkChampagne,
                    maxLines = 1,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 2. Dual Clearlogo Lockup: [Box Set Clearlogo] ←22dp→ × ←22dp→ [Highlighted Film Clearlogo]
            // Both slots shrink-wrap tightly to the trimmed clearlogo bounds so the gap on either side of × is identical.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                BoxSetLogoSlot(
                    logoUrl = titleLogoUrl(boxSet.logoUrl),
                    fanartLogo = fanartBoxSetLogo,
                    fallbackTitle = boxSet.title,
                    maxWidth = 300.dp,
                    height = 84.dp,
                    titleFontSize = 28.sp,
                )
                if (displayedMovie != null) {
                    Text(
                        text = "×",
                        fontSize = 24.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Light,
                        color = BoxSilkChampagne.copy(alpha = 0.78f),
                        maxLines = 1,
                    )
                    Crossfade(
                        targetState = displayedMovie,
                        animationSpec = tween(durationMillis = 160),
                        label = "boxSetHighlightedFilmLogo",
                    ) { film ->
                        BoxSetLogoSlot(
                            logoUrl = titleLogoUrl(movieLogos[film.contentId]),
                            fanartLogo = moviePluginLogos[film.contentId],
                            fallbackTitle = film.title,
                            maxWidth = 320.dp,
                            height = 84.dp,
                            titleFontSize = 24.sp,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 3. Plain Warm-Ivory & Brushed Champagne Editorial Metadata Line
            Box(
                modifier = Modifier.height(18.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                val metaParts = buildList {
                    add("PART $originalPartNumber OF ${movies.size}")
                    displayedMovie?.year?.takeIf { it > 0 }?.let { add(it.toString()) }
                    displayedMovie?.contentRating?.takeIf { it.isNotBlank() }?.let { add(it.uppercase(Locale.US)) }
                    displayedMovie?.let { m ->
                        val mins = movieRuntimeMinutes(m)
                        if (mins > 0) add(formatHoursMinutes(mins).uppercase(Locale.US))
                    }
                }
                Text(
                    text = metaParts.joinToString("  ·  "),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    letterSpacing = 1.2.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFF5F2EC).copy(alpha = 0.86f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(5.dp))

            // 4. Borderless Obsidian Silk Inline Whisper Reviews
            if (boxRatings.isNotEmpty()) {
                TvInlineReviewsCapsule(ratings = boxRatings)
                Spacer(modifier = Modifier.height(6.dp))
            }

            // 5. Focused Film Title + Synopsis
            Column(
                modifier = Modifier.width(500.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                displayedMovie?.title?.takeIf { it.isNotBlank() }?.let { filmTitle ->
                    Text(
                        text = filmTitle,
                        fontSize = 14.5.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = BoxSilkIvory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val synopsis = displayedMovie?.overview?.trim()?.takeIf { it.isNotEmpty() }
                    ?: boxSet.overview?.trim()?.takeIf { it.isNotEmpty() }
                if (synopsis != null) {
                    Text(
                        text = synopsis,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                        color = Color(0xFFF5F2EC).copy(alpha = 0.78f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Open cinematic breathing room so Action Bar + Hairline Header + Sticker-Free Dock anchor cleanly at bottom
            Spacer(modifier = Modifier.weight(1f))

            // 6. Low-Anchored Obsidian Silk Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .focusGroup(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val playTarget = displayedMovie ?: next
                if (playTarget != null) {
                    val resumePos = playTarget.boxSetResumePosition()
                    val btnTitle = if (resumePos != null) {
                        "Resume Part $originalPartNumber"
                    } else {
                        "Play Part $originalPartNumber"
                    }
                    TvPrimaryPillButton(
                        stableHero = true,
                        icon = Icons.Filled.PlayArrow,
                        title = btnTitle,
                        onClick = { onPlayMovie(playTarget.contentId, resumePos) },
                        focusRequester = playFocus,
                        modifier = Modifier
                            .onFocusChanged { playFocused = it.hasFocus }
                            .focusProperties { down = firstMovieFocus },
                    )
                }
                if (displayedMovie != null) {
                    BoxSetSecondaryPill(
                        label = "Title Details",
                        onClick = {
                            returnIndex = activeOrderedIndex
                            onOpenMovie(displayedMovie.contentId)
                        },
                        modifier = Modifier.focusProperties { down = firstMovieFocus },
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                val switchShape = RoundedCornerShape(999.dp)
                Row(
                    modifier = Modifier
                        .clip(switchShape)
                        .background(MarathonGlassPanel)
                        .border(1.dp, BoxSilkIvory.copy(alpha = 0.14f), switchShape)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(
                        false to "Release Order",
                        true to "Unwatched First",
                    ).forEach { (mode, lbl) ->
                        val active = unwatchedFirst == mode
                        Surface(
                            onClick = {
                                if (unwatchedFirst != mode) {
                                    unwatchedFirst = mode
                                    focusedMovieIndex = 0
                                }
                            },
                            shape = ClickableSurfaceDefaults.shape(switchShape),
                            colors = ClickableSurfaceDefaults.colors(
                                containerColor = if (active) BoxSilkIvory else Color.Transparent,
                                contentColor = if (active) BoxSilkEspresso else Color(0xFFF5F2EC).copy(alpha = 0.68f),
                                focusedContainerColor = BoxSilkIvory,
                                focusedContentColor = BoxSilkEspresso,
                            ),
                            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
                            border = ClickableSurfaceDefaults.border(
                                border = Border(BorderStroke(0.dp, Color.Transparent), shape = switchShape),
                                focusedBorder = Border(BorderStroke(1.5.dp, BoxSilkChampagne), shape = switchShape),
                            ),
                            modifier = Modifier.focusProperties { down = firstMovieFocus },
                        ) {
                            Text(
                                text = lbl,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                style = androidx.compose.ui.text.TextStyle(platformStyle = org.siloserver.silo.tv.ui.theme.SiloOpsAlignedPlatformStyle),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 7. Clean Hairline-Ruled Franchise Films Header (replaces cool-slate BoxSetSlimFilmRuler)
            BoxSetFranchiseHeaderStrip(
                partNumber = originalPartNumber,
                totalCount = movies.size,
                watchedCount = stats.watchedCount,
                totalMinutes = stats.totalMinutes,
            )

            Spacer(modifier = Modifier.height(8.dp))

            val partNumberByContentId = remember(movies) {
                movies.mapIndexed { idx, movie -> movie.contentId to (idx + 1) }.toMap()
            }
            // 8. Bottom 16:9 Cinema Film Stills Dock (matching Silo Final / Movie & Series detail dock)
            LazyRow(
                state = rowState,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusGroup(),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                itemsIndexed(
                    orderedMovies,
                    key = { _, movie -> movie.contentId },
                    contentType = { _, _ -> "boxset-still" },
                ) { index, movie ->
                    val watched = movie.userState?.played == true
                    val progressFraction = computeWatchProgress(movie)
                    val partNum = partNumberByContentId[movie.contentId] ?: (index + 1)
                    val requester = when {
                        returnIndex == index -> movieReturnFocus
                        index == 0 -> firstMovieFocus
                        else -> null
                    }
                    val onCardFocused = remember(index) {
                        { focused: Boolean ->
                            if (focused) {
                                focusedMovieIndex = index
                                focusedCardActive = true
                            } else if (focusedMovieIndex == index) {
                                focusedCardActive = false
                            }
                        }
                    }
                    val onCardClick = remember(index, movie.contentId, onOpenMovie) {
                        {
                            returnIndex = index
                            onOpenMovie(movie.contentId)
                        }
                    }
                    val onCardLongClick = remember(movie) {
                        { menuMovie = movie }
                    }
                    BoxSetCinemaStillCard(
                        movie = movie,
                        partNumber = partNum,
                        watched = watched,
                        progressFraction = progressFraction,
                        focusRequester = requester,
                        upFocusRequester = playFocus.takeIf { next != null },
                        onFocused = onCardFocused,
                        onClick = onCardClick,
                        onLongClick = onCardLongClick,
                    )
                }
            }
        }

        // Card context actions dialog (Mark Watched / Watchlist / Favorites)
        menuMovie?.let { target ->
            val actions = coordinator.tvCardActions(
                contentId = target.contentId,
                context = context,
                scope = viewModel.viewModelScope,
                onWatchedChanged = { watched -> viewModel.onMovieWatchedChanged(target.contentId, watched) },
                onWatchedWriteFailed = { viewModel.onMovieWatchedWriteFailed(target.contentId) },
                onWatchedWriteSucceeded = { viewModel.onMovieWatchedWriteSucceeded(target.contentId) },
            )
            val options = buildList {
                actions.onSetWatched?.let { toggle ->
                    add(
                        TvDialogOption(
                            key = "watched",
                            title = if (target.userState?.played == true) "Mark as Unwatched" else "Mark as Watched",
                            onClick = {
                                menuMovie = null
                                toggle(target.userState?.played != true)
                            },
                        ),
                    )
                }
                actions.onToggleWatchlist?.let { toggle ->
                    add(
                        TvDialogOption(
                            key = "watchlist",
                            title = if (target.userState?.inWatchlist == true) "Remove from Watchlist" else "Add to Watchlist",
                            onClick = {
                                menuMovie = null
                                toggle(target.userState?.inWatchlist != true)
                            },
                        ),
                    )
                }
                actions.onToggleFavorite?.let { toggle ->
                    add(
                        TvDialogOption(
                            key = "favorite",
                            title = if (target.userState?.isFavorite == true) "Remove Favorite" else "Add to Favorites",
                            onClick = {
                                menuMovie = null
                                toggle(target.userState?.isFavorite != true)
                            },
                        ),
                    )
                }
            }
            if (options.isNotEmpty()) {
                TvOptionDialog(
                    title = target.title,
                    options = options,
                    onDismiss = { menuMovie = null },
                )
            } else {
                menuMovie = null
            }
        }
    }
}

private data class BoxSetMarathonStats(
    val watchedCount: Int,
    val totalCount: Int,
    val totalMinutes: Int,
    val remainingMinutes: Int,
    val avgImdb: Double?,
    val avgRt: Int?,
)

private data class CachedBoxSetItemLogo(
    val logoUrl: String?,
    val pluginLogo: FanartPluginLogo?,
)

/**
 * Process + disk cache for resolved Box Set and per-film clearlogos.
 * Keeps resolved metadata in memory across screen re-entries and writes
 * authenticated plugin clearlogo bytes to `cacheDir/boxset_clearlogos/` so
 * Coil can load them straight from disk even after app restarts.
 */
private object BoxSetClearLogoCache {
    private const val MAX_ENTRIES = 256
    private const val CACHE_DIR_NAME = "boxset_clearlogos"
    private val itemLogos = ConcurrentHashMap<String, CachedBoxSetItemLogo>()
    private val boxSetPluginLogos = ConcurrentHashMap<String, FanartPluginLogo>()

    fun getItemLogo(contentId: String): CachedBoxSetItemLogo? = itemLogos[contentId]

    fun getBoxSetPluginLogo(boxSetId: String): FanartPluginLogo? = boxSetPluginLogos[boxSetId]

    fun diskFileForKey(context: android.content.Context, cacheKey: String): File? {
        val file = File(File(context.cacheDir, CACHE_DIR_NAME), "${sha256Hex(cacheKey)}.png")
        return file.takeIf { it.isFile && it.length() > 0L }
    }

    suspend fun putBoxSetPluginLogo(
        context: android.content.Context,
        boxSetId: String,
        logo: FanartPluginLogo,
    ) {
        if (boxSetPluginLogos.size >= MAX_ENTRIES) boxSetPluginLogos.clear()
        boxSetPluginLogos[boxSetId] = logo
        persistBytes(context, logo)
    }

    suspend fun putItemLogo(
        context: android.content.Context,
        contentId: String,
        logoUrl: String?,
        pluginLogo: FanartPluginLogo?,
    ): CachedBoxSetItemLogo {
        if (itemLogos.size >= MAX_ENTRIES) itemLogos.clear()
        val entry = CachedBoxSetItemLogo(logoUrl = logoUrl, pluginLogo = pluginLogo)
        itemLogos[contentId] = entry
        if (pluginLogo != null) {
            persistBytes(context, pluginLogo)
        }
        return entry
    }

    private suspend fun persistBytes(context: android.content.Context, logo: FanartPluginLogo) {
        val bytes = logo.imageBytes?.takeIf { it.isNotEmpty() } ?: return
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.cacheDir, CACHE_DIR_NAME)
                if (!dir.exists()) dir.mkdirs()
                val target = File(dir, "${sha256Hex(logo.cacheKey)}.png")
                if (!target.isFile || target.length() != bytes.size.toLong()) {
                    target.writeBytes(bytes)
                }
            }
        }
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return buildString(digest.size * 2) {
            for (b in digest) {
                val v = b.toInt() and 0xFF
                append("0123456789abcdef"[v ushr 4])
                append("0123456789abcdef"[v and 0x0F])
            }
        }
    }
}

private fun buildBoxSetLogoImageRequest(
    context: android.content.Context,
    logoUrl: String?,
    fanartLogo: FanartPluginLogo?,
    diskFile: File?,
): ImageRequest? {
    val fanartBytes = fanartLogo?.imageBytes?.takeIf { it.isNotEmpty() }
    val fanartUrl = fanartLogo?.fallbackUrl?.takeIf { it.isNotBlank() }
    val resolvedData: Any = when {
        !logoUrl.isNullOrBlank() -> logoUrl
        diskFile != null -> diskFile
        fanartBytes != null -> fanartBytes
        fanartUrl != null -> fanartUrl
        else -> return null
    }
    val cacheKey = when {
        !logoUrl.isNullOrBlank() -> "boxset-logo:$logoUrl"
        fanartLogo != null -> "boxset-logo:${fanartLogo.cacheKey}"
        else -> "boxset-logo:$resolvedData"
    }
    return ImageRequest.Builder(context)
        .data(resolvedData)
        .memoryCacheKey(cacheKey)
        .diskCachePolicy(CachePolicy.ENABLED)
        .memoryCachePolicy(CachePolicy.ENABLED)
        .crossfade(false)
        .trimTransparentLogo()
        .build()
}

@Composable
private fun BoxSetLogoSlot(
    logoUrl: String?,
    fanartLogo: FanartPluginLogo?,
    fallbackTitle: String,
    maxWidth: Dp,
    height: Dp,
    titleFontSize: androidx.compose.ui.unit.TextUnit,
) {
    val logoContext = LocalContext.current
    val diskFile = remember(fanartLogo?.cacheKey) {
        fanartLogo?.cacheKey?.let { BoxSetClearLogoCache.diskFileForKey(logoContext, it) }
    }
    val dataKey: String = when {
        !logoUrl.isNullOrBlank() -> logoUrl
        fanartLogo != null -> fanartLogo.cacheKey
        else -> fallbackTitle
    }
    var logoFailed by remember(dataKey) { mutableStateOf(false) }
    val logoRequest = remember(dataKey, diskFile?.path) {
        buildBoxSetLogoImageRequest(
            context = logoContext,
            logoUrl = logoUrl,
            fanartLogo = fanartLogo,
            diskFile = diskFile,
        )
    }

    Box(
        modifier = Modifier
            .wrapContentWidth()
            .widthIn(max = maxWidth)
            .height(height),
        contentAlignment = Alignment.Center,
    ) {
        if (logoRequest != null && !logoFailed) {
            AsyncImage(
                model = logoRequest,
                contentDescription = fallbackTitle,
                contentScale = ContentScale.Fit,
                alignment = Alignment.Center,
                onError = { logoFailed = true },
                modifier = Modifier
                    .height(height)
                    .wrapContentWidth()
                    .widthIn(max = maxWidth),
            )
        } else {
            Text(
                text = fallbackTitle.uppercase(Locale.US),
                fontSize = titleFontSize,
                lineHeight = titleFontSize * 1.1f,
                fontWeight = FontWeight.Black,
                color = BoxSilkIvory,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BoxSetFranchiseHeaderStrip(
    partNumber: Int,
    totalCount: Int,
    watchedCount: Int,
    totalMinutes: Int,
) {
    val rightMeta = remember(partNumber, totalCount, watchedCount, totalMinutes) {
        buildList {
            add("PART $partNumber OF $totalCount")
            add("$watchedCount OF $totalCount WATCHED")
            if (totalMinutes > 0) add("${formatHoursMinutes(totalMinutes).uppercase(Locale.US)} TOTAL")
        }.joinToString("  ·  ")
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "FRANCHISE FILMS",
                fontFamily = FontFamily.Monospace,
                fontSize = 9.5.sp,
                lineHeight = 12.sp,
                letterSpacing = 1.3.sp,
                fontWeight = FontWeight.Bold,
                color = BoxSilkChampagne,
                maxLines = 1,
            )
            Text(
                text = rightMeta,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.5.sp,
                lineHeight = 12.sp,
                letterSpacing = 0.8.sp,
                fontWeight = FontWeight.Medium,
                color = BoxSilkMuted,
                maxLines = 1,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(BoxSilkHairline),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
private fun BoxSetCinemaStillCard(
    movie: BrowseItem,
    partNumber: Int,
    watched: Boolean,
    progressFraction: Float?,
    focusRequester: FocusRequester?,
    upFocusRequester: FocusRequester?,
    onFocused: (Boolean) -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val cardShape = BoxSetCardShape
    val partTag = remember(partNumber) { String.format(Locale.US, "%02d", partNumber) }
    val decodeSizePx = with(LocalDensity.current) { 156.dp.roundToPx() }
    val statusPrefix = remember(watched, progressFraction) {
        when {
            watched -> "Watched"
            progressFraction != null -> "${(progressFraction * 100f).roundToInt()}%"
            else -> null
        }
    }
    val metaLine = remember(movie, statusPrefix) {
        val rest = formatFocusedFilmMeta(movie)
        if (statusPrefix != null && rest.isNotEmpty()) "$statusPrefix · $rest"
        else statusPrefix ?: rest
    }

    Column(
        modifier = Modifier
            .width(156.dp)
            .onFocusChanged { onFocused(it.isFocused) }
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .then(
                if (upFocusRequester != null) {
                    Modifier.focusProperties { up = upFocusRequester }
                } else {
                    Modifier
                },
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        // Sticker-Free 16:9 Cinema Frame
        Box(
            modifier = Modifier
                .width(156.dp)
                .height(88.dp)
                .clip(cardShape)
                .background(Color(0xFF1A1714))
                .border(
                    width = if (isFocused) 2.dp else 1.dp,
                    color = if (isFocused) BoxSilkIvory else BoxSilkIvory.copy(alpha = 0.14f),
                    shape = cardShape,
                ),
        ) {
            ThumbhashImage(
                url = movie.backdropUrl?.takeIf { it.isNotBlank() } ?: movie.posterUrl,
                thumbhash = movie.backdropThumbhash?.takeIf { it.isNotBlank() } ?: movie.posterThumbhash,
                contentDescription = movie.title,
                contentScale = ContentScale.Crop,
                decodeSizePx = decodeSizePx,
                defaultArtwork = DefaultArtworkKind.forItemType(movie.type),
                modifier = Modifier.fillMaxSize(),
            )
            if (progressFraction != null && !watched) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color(0xA60B0A09)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progressFraction)
                            .background(BoxSilkChampagne),
                    )
                }
            }
        }

        // Clean 2-Line Caption Below Frame
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = partTag,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.5.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.Bold,
                color = BoxSilkChampagne,
                maxLines = 1,
            )
            Text(
                text = movie.title,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isFocused) BoxSilkIvory else Color(0xFFF5F2EC).copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (watched || progressFraction != null) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(if (watched) BoxSilkEmerald else BoxSilkChampagne),
                )
            }
            Text(
                text = metaLine,
                fontSize = 9.5.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.Medium,
                color = BoxSilkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun BoxSetSecondaryPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(999.dp)
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color(0xC2141210),
            contentColor = BoxSilkIvory,
            focusedContainerColor = BoxSilkIvory,
            focusedContentColor = BoxSilkEspresso,
            pressedContainerColor = BoxSilkIvory,
            pressedContentColor = BoxSilkEspresso,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.03f),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, BoxSilkIvory.copy(alpha = 0.16f)), shape = shape),
            focusedBorder = Border(BorderStroke(1.5.dp, BoxSilkIvory), shape = shape),
        ),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold,
                style = androidx.compose.ui.text.TextStyle(platformStyle = org.siloserver.silo.tv.ui.theme.SiloOpsAlignedPlatformStyle),
                maxLines = 1,
            )
        }
    }
}

private fun movieRuntimeMinutes(movie: BrowseItem): Int {
    val r = movie.runtime ?: 0
    if (r > 0) return r
    val dur = movie.durationSeconds ?: 0.0
    return if (dur > 0.0) (dur / 60.0).roundToInt() else 0
}

private fun computeWatchProgress(movie: BrowseItem): Float? {
    val pos = movie.positionSeconds ?: return null
    val dur = movie.durationSeconds ?: return null
    if (pos <= 30.0 || dur <= 0.0) return null
    return (pos / dur).toFloat().coerceIn(0.04f, 0.98f)
}

private fun formatHoursMinutes(totalMinutes: Int): String {
    val h = totalMinutes / 60
    val m = totalMinutes % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h"
        else -> "${m}m"
    }
}

private fun formatFocusedFilmMeta(movie: BrowseItem): String {
    val parts = mutableListOf<String>()
    if (movie.year > 0) parts.add(movie.year.toString())
    movie.contentRating?.takeIf { it.isNotBlank() }?.let { parts.add(it.uppercase(Locale.US)) }
    val mins = movieRuntimeMinutes(movie)
    if (mins > 0) parts.add(formatHoursMinutes(mins).uppercase(Locale.US))
    val score = movie.ratingImdb?.takeIf { it > 0.0 } ?: movie.ratingTmdb?.takeIf { it > 0.0 }
    if (score != null) parts.add("★ ${String.format(Locale.US, "%.1f", score)}")
    movie.ratingRtCritic?.takeIf { it > 0 }?.let { parts.add("$it% RT") }
    return parts.joinToString(" · ")
}

private val BoxSetCardShape = RoundedCornerShape(10.dp)
