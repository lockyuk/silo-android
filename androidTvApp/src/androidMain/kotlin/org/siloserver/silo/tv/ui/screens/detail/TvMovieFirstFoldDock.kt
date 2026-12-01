package org.siloserver.silo.tv.ui.screens.detail

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.koin.compose.koinInject
import org.siloserver.silo.network.ApiResult
import org.siloserver.silo.network.SiloOkHttp
import org.siloserver.silo.playback.trickplay.TrickplayManifestSource
import org.siloserver.silo.playback.trickplay.TrickplayTarget
import java.util.concurrent.ConcurrentHashMap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusGroup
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import org.siloserver.silo.common.i18n.localizedResources
import org.siloserver.silo.common.i18n.text
import org.siloserver.silo.common.ui.components.DefaultArtworkKind
import org.siloserver.silo.common.ui.components.ThumbhashImage
import org.siloserver.silo.common.ui.components.WatchProgressBar
import org.siloserver.silo.common.ui.components.WatchProgressBarDefaults
import org.siloserver.silo.common.ui.openYoutubeTrailer
import org.siloserver.silo.model.catalog.CatalogBoxSet
import org.siloserver.silo.model.catalog.FileVersion
import org.siloserver.silo.model.catalog.ItemDetail
import org.siloserver.silo.model.catalog.ItemVideo
import org.siloserver.silo.model.catalog.TrailerRailEntry
import org.siloserver.silo.model.catalog.VersionChapter
import org.siloserver.silo.model.request.RequestDisplayState
import org.siloserver.silo.model.request.RequestMediaDetail
import org.siloserver.silo.model.request.RequestMediaResult
import org.siloserver.silo.model.request.requestBackdropUrl
import org.siloserver.silo.model.request.requestPosterUrl
import org.siloserver.silo.model.section.SectionItem
import org.siloserver.silo.tv.ui.theme.CardOutline
import org.siloserver.silo.tv.ui.theme.DarkSurfaceElevated
import org.siloserver.silo.tv.ui.theme.SiloOnPeach
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.SiloPeachGlow
import org.siloserver.silo.tv.ui.theme.TvRailScrollBehavior
import org.siloserver.silo.tv.ui.theme.cardFocusedScale
import org.siloserver.silo.tv.ui.theme.tvRailPinOnFocus
import java.util.Locale

private val DockSilkIvory = Color(0xFFF6F1E7)
private val DockSilkChampagne = Color(0xFFE5D1B0)
private val DockSilkEmerald = Color(0xFF4ADE80)
private val DockSilkMuted = Color(0xFFF5F2EC).copy(alpha = 0.50f)
private val DockSilkHairline = Color(0xFFF6F1E7).copy(alpha = 0.11f)
private val DockCardWidth = 152.dp
private val DockCardHeight = 85.5.dp
private val DockCardShape = RoundedCornerShape(10.dp)

private data class CinemaDockCardModel(
    val key: String,
    val code: String,
    val title: String,
    val meta: String,
    val imageUrl: String?,
    val thumbhash: String?,
    val imageBitmap: ImageBitmap? = null,
    val completed: Boolean = false,
    val progress: Float? = null,
    val onClick: () -> Unit,
)

private object MovieChapterThumbnailCache {
    private const val MAX_MOVIES = 24
    private val cache = ConcurrentHashMap<String, Map<Int, ImageBitmap>>()

    fun get(key: String): Map<Int, ImageBitmap>? = cache[key]

    fun put(key: String, frames: Map<Int, ImageBitmap>) {
        if (cache.size >= MAX_MOVIES) cache.clear()
        cache[key] = frames
    }
}

private fun synthesizeMovieChapters(durationSeconds: Double): List<VersionChapter> {
    if (!durationSeconds.isFinite() || durationSeconds < 120.0) return emptyList()
    val count = ((durationSeconds / 600.0).toInt()).coerceIn(6, 12)
    val step = durationSeconds / count.toDouble()
    return List(count) { idx ->
        val start = idx * step
        val end = ((idx + 1) * step).coerceAtMost(durationSeconds)
        VersionChapter(
            index = idx,
            title = "Chapter ${idx + 1}",
            startSeconds = start,
            endSeconds = end,
            source = "synthetic",
        )
    }
}

/**
 * Pixel-locked Movie Detail first-fold ruler + 16:9 Chapters dock for in-library
 * movies. Displays movie chapters (real FFprobe chapters when present, or evenly
 * spaced scene chapters across the runtime) with chapter thumbnails hydrated from
 * `chapter.thumbnailUrl` or the server's Trickplay sprite sheets. Trailers live
 * lower down the page in [TvDetailTrailersSection].
 */
@Composable
internal fun TvMovieFirstFoldDock(
    detail: ItemDetail,
    selectedVersion: FileVersion?,
    @Suppress("UNUSED_PARAMETER") trailerEntries: List<TrailerRailEntry>,
    @Suppress("UNUSED_PARAMETER") boxSet: CatalogBoxSet?,
    @Suppress("UNUSED_PARAMETER") boxSetItems: List<SectionItem>,
    resumePositionSeconds: Double?,
    onPlayAt: (positionSeconds: Double) -> Unit,
    @Suppress("UNUSED_PARAMETER") onSelectTrailer: (TrailerRailEntry) -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenBoxSetMovie: (contentId: String) -> Unit,
    onReturnToHero: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    val trickplayManifests: TrickplayManifestSource = koinInject()
    val durationSeconds: Double = remember(selectedVersion, detail.runtime) {
        selectedVersion?.duration?.takeIf { it > 0.0 }
            ?: detail.runtime?.takeIf { it > 0 }?.times(60.0)
            ?: 0.0
    }
    val chapters = remember(selectedVersion, durationSeconds) {
        val embedded = selectedVersion?.chapters.orEmpty()
        if (embedded.isNotEmpty()) embedded else synthesizeMovieChapters(durationSeconds)
    }
    val initialChapterIndex = remember(chapters, resumePositionSeconds) {
        if (chapters.isEmpty()) 0
        else if (resumePositionSeconds != null && resumePositionSeconds > 0.0) {
            chapters.indexOfLast { it.startSeconds <= resumePositionSeconds }.coerceAtLeast(0)
        } else {
            0
        }
    }
    var activeChapterIdx by remember(detail.contentId, selectedVersion?.fileId) {
        mutableIntStateOf(initialChapterIndex)
    }
    val clampedChapterIdx = activeChapterIdx.coerceIn(0, (chapters.size - 1).coerceAtLeast(0))

    val runtimeRightLabel = remember(detail.runtime, selectedVersion?.duration) {
        val mins = detail.runtime?.takeIf { it > 0 }
            ?: selectedVersion?.duration?.takeIf { it > 0.0 }?.div(60.0)?.toInt()
            ?: 0
        if (mins >= 60) "${mins / 60}H ${mins % 60}M" else if (mins > 0) "${mins}M" else null
    }

    val fallbackBackdrop = detail.backdropUrl?.takeIf { it.isNotBlank() } ?: detail.posterUrl
    val fallbackThumbhash = detail.backdropThumbhash ?: detail.posterThumbhash

    // Decode and cache real Trickplay scene frames for any chapter that lacks a direct thumbnailUrl
    val chapterCacheKey = "${detail.contentId}:${selectedVersion?.fileId ?: 0}"
    val trickplayBitmaps = remember(chapterCacheKey) {
        mutableStateMapOf<Int, ImageBitmap>().apply {
            MovieChapterThumbnailCache.get(chapterCacheKey)?.let { putAll(it) }
        }
    }
    LaunchedEffect(chapterCacheKey, chapters, selectedVersion?.fileId) {
        val fileId = selectedVersion?.fileId ?: return@LaunchedEffect
        if (chapters.isEmpty()) return@LaunchedEffect
        if (MovieChapterThumbnailCache.get(chapterCacheKey) != null) return@LaunchedEffect
        val missingIndices = chapters.indices.filter { idx ->
            chapters[idx].thumbnailUrl.isNullOrBlank() && !trickplayBitmaps.containsKey(idx)
        }
        if (missingIndices.isEmpty()) return@LaunchedEffect

        val manifestResult = trickplayManifests.manifest(TrickplayTarget(detail.contentId, fileId))
        val manifest = (manifestResult as? ApiResult.Success)?.data
        if (manifest == null) {
            MovieChapterThumbnailCache.put(chapterCacheKey, emptyMap())
            return@LaunchedEffect
        }

        val decoded = withContext(Dispatchers.IO) {
            val resultMap = LinkedHashMap<Int, ImageBitmap>()
            // Group needed chapters by sprite sheet so each sheet is downloaded and parsed once.
            val chaptersBySheet = LinkedHashMap<Int, MutableList<Pair<Int, org.siloserver.silo.playback.trickplay.TrickplayTile>>>()
            for (idx in missingIndices) {
                val ch = chapters[idx]
                // Offset 12s past chapter start (especially Ch 1 at 0:00) to avoid black fade-in frames,
                // while staying strictly inside the chapter span.
                val span = (ch.endSeconds - ch.startSeconds).takeIf { it > 0.0 } ?: 60.0
                val sampleSec = ch.startSeconds + (span * 0.15).coerceIn(0.0, 15.0)
                val tile = manifest.tileAt(sampleSec) ?: continue
                if (tile.sheet in manifest.sheetUrls.indices) {
                    chaptersBySheet.getOrPut(tile.sheet) { mutableListOf() }.add(idx to tile)
                }
            }
            for ((sheetIndex, tilePairs) in chaptersBySheet) {
                val sheetUrl = manifest.sheetUrls.getOrNull(sheetIndex) ?: continue
                val sheetBytes = runCatching {
                    SiloOkHttp.imageClient.newCall(Request.Builder().url(sheetUrl).build()).execute().use { resp ->
                        if (!resp.isSuccessful) return@use null
                        val body = resp.body ?: return@use null
                        if (body.contentLength() > 16L * 1024L * 1024L) return@use null
                        body.bytes()
                    }
                }.getOrNull() ?: continue

                val decoder = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        BitmapRegionDecoder.newInstance(sheetBytes, 0, sheetBytes.size)
                    } else {
                        @Suppress("DEPRECATION")
                        BitmapRegionDecoder.newInstance(sheetBytes, 0, sheetBytes.size, false)
                    }
                }.getOrNull() ?: continue

                try {
                    val scale = decoder.width.toDouble() / (manifest.columns * manifest.thumbnailWidth)
                    for ((chapterIdx, tile) in tilePairs) {
                        val rect = Rect(
                            (tile.x * scale).toInt().coerceAtLeast(0),
                            (tile.y * scale).toInt().coerceAtLeast(0),
                            ((tile.x + tile.width) * scale).toInt().coerceAtMost(decoder.width),
                            ((tile.y + tile.height) * scale).toInt().coerceAtMost(decoder.height),
                        )
                        if (rect.isEmpty) continue
                        val bmp = runCatching {
                            decoder.decodeRegion(
                                rect,
                                BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 },
                            )
                        }.getOrNull()?.asImageBitmap()
                        if (bmp != null) {
                            resultMap[chapterIdx] = bmp
                        }
                    }
                } finally {
                    runCatching { decoder.recycle() }
                }
            }
            resultMap
        }
        if (decoded.isNotEmpty()) {
            trickplayBitmaps.putAll(decoded)
            MovieChapterThumbnailCache.put(chapterCacheKey, trickplayBitmaps.toMap())
        }
    }

    val dockCards: List<CinemaDockCardModel> = remember(
        detail.contentId,
        chapters,
        selectedVersion?.fileId,
        resumePositionSeconds,
        fallbackBackdrop,
        trickplayBitmaps.size,
    ) {
        buildList<CinemaDockCardModel> {
            // In-library movie first-fold dock shows Chapters exclusively;
            // Trailers live cleanly lower down the page in TvDetailTrailersSection.
            chapters.forEachIndexed { idx, chapter ->
                val chNum = idx + 1
                val chTitle = chapter.title.trim().ifBlank { "Chapter $chNum" }
                val isDone = resumePositionSeconds != null &&
                    chapter.endSeconds > 0.0 &&
                    resumePositionSeconds >= chapter.endSeconds
                val chProgress = if (
                    !isDone &&
                    resumePositionSeconds != null &&
                    resumePositionSeconds > chapter.startSeconds &&
                    chapter.endSeconds > chapter.startSeconds
                ) {
                    ((resumePositionSeconds - chapter.startSeconds) / (chapter.endSeconds - chapter.startSeconds))
                        .toFloat()
                        .coerceIn(0.05f, 0.98f)
                } else {
                    null
                }
                val tsLabel = formatChapterTimestamp(chapter.startSeconds)
                val codeLabel = String.format(Locale.US, "%02d", chNum)
                val displayTitle = chTitle
                val metaLabel = when {
                    isDone -> "Watched · $tsLabel"
                    chProgress != null -> "In Progress · $tsLabel"
                    else -> tsLabel
                }
                val resolvedChapterUrl = chapter.thumbnailUrl?.trim()?.takeIf { it.isNotEmpty() }?.let { raw ->
                    if (raw.startsWith("http://", ignoreCase = true) || raw.startsWith("https://", ignoreCase = true)) {
                        raw
                    } else if (!fallbackBackdrop.isNullOrBlank()) {
                        runCatching { org.siloserver.silo.network.resolveArtworkUrl(raw, fallbackBackdrop) }.getOrNull() ?: raw
                    } else {
                        raw
                    }
                }
                add(
                    CinemaDockCardModel(
                        key = "dock-ch-${chapter.index}-$idx",
                        code = codeLabel,
                        title = displayTitle,
                        meta = metaLabel,
                        imageUrl = resolvedChapterUrl ?: fallbackBackdrop,
                        thumbhash = chapter.thumbnailThumbhash ?: fallbackThumbhash,
                        imageBitmap = if (resolvedChapterUrl == null) trickplayBitmaps[idx] else null,
                        completed = isDone,
                        progress = chProgress,
                        onClick = { onPlayAt(chapter.startSeconds) },
                    ),
                )
            }

            // Fallback cinema card only if neither chapters nor duration were available
            if (isEmpty()) {
                val badges = TvDetailMetadata.codecBadges(selectedVersion)
                val specLabel = badges.joinToString(" · ").ifBlank { "Play Movie" }
                add(
                    CinemaDockCardModel(
                        key = "dock-feature-play",
                        code = "01",
                        title = if (resumePositionSeconds != null && resumePositionSeconds > 0.0) "Resume Feature" else "Feature Film",
                        meta = specLabel,
                        imageUrl = fallbackBackdrop,
                        thumbhash = fallbackThumbhash,
                        progress = if (resumePositionSeconds != null && durationSeconds > 0.0) {
                            (resumePositionSeconds / durationSeconds).toFloat().coerceIn(0.02f, 0.98f)
                        } else {
                            null
                        },
                        onClick = { onPlayAt(resumePositionSeconds ?: 0.0) },
                    ),
                )
            }
        }
    }

    val rightHeaderMeta = remember(clampedChapterIdx, chapters.size, resumePositionSeconds, runtimeRightLabel) {
        buildList {
            if (chapters.isNotEmpty()) add("CHAPTER ${clampedChapterIdx + 1} OF ${chapters.size}")
            if (resumePositionSeconds != null && resumePositionSeconds > 0.0) {
                val cur = formatChapterTimestamp(resumePositionSeconds)
                add(if (runtimeRightLabel != null) "$cur / $runtimeRightLabel" else cur)
            } else if (runtimeRightLabel != null) {
                add(runtimeRightLabel)
            }
        }.joinToString("  ·  ")
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // 1. Clean Obsidian Silk Scenes & Chapters Header Strip (replaces cool-slate chapter ruler)
        ObsidianDockHeaderStrip(
            title = "SCENES & CHAPTERS",
            rightMeta = rightHeaderMeta,
            modifier = Modifier.padding(horizontal = TvDetailHorizontalInset),
        )

        // 2. Sticker-Free 16:9 Chapters Stills Dock with captions neatly below
        CinemaStillsDockRow(
            cards = dockCards,
            onCardFocused = { idx ->
                if (idx in chapters.indices) activeChapterIdx = idx
            },
            onDirectionUp = onReturnToHero,
        )
    }
}

@Composable
private fun ObsidianDockHeaderStrip(
    title: String,
    rightMeta: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.5.sp,
                lineHeight = 12.sp,
                letterSpacing = 1.3.sp,
                fontWeight = FontWeight.Bold,
                color = DockSilkChampagne,
                maxLines = 1,
            )
            if (rightMeta.isNotEmpty()) {
                Text(
                    text = rightMeta,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.5.sp,
                    lineHeight = 12.sp,
                    letterSpacing = 0.8.sp,
                    fontWeight = FontWeight.Medium,
                    color = DockSilkMuted,
                    maxLines = 1,
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(DockSilkHairline),
        )
    }
}

/**
 * Out-of-library Detail first-fold ruler + 16:9 Trailers & Clips dock.
 * Instead of chapters, shows direct YouTube trailer links and thumbnails.
 */
@Composable
internal fun TvRequestFirstFoldDock(
    detail: RequestMediaDetail,
    recommendations: List<RequestMediaResult>,
    onOpenRecommendation: (RequestMediaResult) -> Unit,
    onReturnToHero: (() -> Boolean)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val openUrl: (String) -> Unit = remember(context) {
        { url ->
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }
    val playYoutubeKey: (String, String, String, Boolean) -> Unit = remember(context) {
        { key, name, type, official ->
            openYoutubeTrailer(
                context = context,
                video = ItemVideo(
                    kind = type.lowercase(Locale.US),
                    site = "YouTube",
                    siteKey = key,
                    name = name,
                    isOfficial = official,
                ),
            )
        }
    }
    val ytSearchUrl = remember(detail.title, detail.year) {
        val q = listOfNotNull(detail.title.takeIf { it.isNotBlank() }, detail.year?.toString(), "official trailer")
            .joinToString(" ")
        "https://www.youtube.com/results?search_query=${Uri.encode(q)}"
    }
    val videos = remember(detail.videos) {
        detail.videos.filter { it.key.isNotBlank() }.take(10)
    }
    var activeVideoIdx by remember(detail.mediaType, detail.tmdbId) { mutableIntStateOf(0) }
    val clampedVideoIdx = activeVideoIdx.coerceIn(0, (videos.size - 1).coerceAtLeast(0))

    val fallbackBackdrop = remember(detail.backdropPath, detail.posterPath) {
        requestBackdropUrl(detail.backdropPath) ?: requestPosterUrl(detail.posterPath)
    }

    val dockCards = remember(detail.tmdbId, detail.mediaType, videos, fallbackBackdrop, ytSearchUrl) {
        if (videos.isNotEmpty()) {
            videos.mapIndexed { idx, v ->
                val typeLabel = v.type.ifBlank { "Trailer" }
                val ytThumb = "https://i.ytimg.com/vi/${Uri.encode(v.key)}/hqdefault.jpg"
                CinemaDockCardModel(
                    key = "ext-trailer-${detail.tmdbId}-${v.key}-$idx",
                    code = String.format(Locale.US, "%02d", idx + 1),
                    title = v.name.ifBlank { "${detail.title} · $typeLabel" },
                    meta = if (v.official) "YouTube · Official $typeLabel" else "YouTube · $typeLabel",
                    imageUrl = ytThumb,
                    thumbhash = null,
                    onClick = { playYoutubeKey(v.key, v.name, v.type, v.official) },
                )
            }
        } else {
            listOf(
                CinemaDockCardModel(
                    key = "ext-trailer-search-${detail.tmdbId}",
                    code = "01",
                    title = "${detail.title} · Official Trailer",
                    meta = "YouTube",
                    imageUrl = fallbackBackdrop,
                    thumbhash = null,
                    onClick = { openUrl(ytSearchUrl) },
                ),
            )
        }
    }

    val headerMeta = if (videos.isNotEmpty()) {
        "${videos.size} ${if (videos.size == 1) "VIDEO" else "VIDEOS"}  ·  YOUTUBE"
    } else {
        "YOUTUBE"
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ObsidianDockHeaderStrip(
            title = "TRAILERS & CLIPS",
            rightMeta = headerMeta,
            modifier = Modifier.padding(horizontal = TvDetailHorizontalInset),
        )

        if (dockCards.isNotEmpty()) {
            CinemaStillsDockRow(
                cards = dockCards,
                onDirectionUp = onReturnToHero,
                onCardFocused = { idx -> if (idx < videos.size) activeVideoIdx = idx },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CinemaStillsDockRow(
    cards: List<CinemaDockCardModel>,
    onDirectionUp: (() -> Boolean)?,
    onCardFocused: ((Int) -> Unit)? = null,
) {
    if (cards.isEmpty()) return
    val listState = rememberLazyListState()
    TvRailScrollBehavior {
        LazyRow(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .height(DockCardHeight + 44.dp)
                .then(
                    if (onDirectionUp != null) {
                        Modifier.onPreviewKeyEvent { ev ->
                            if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp) {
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
            contentPadding = PaddingValues(horizontal = TvDetailHorizontalInset, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(cards, key = { _, card -> card.key }) { index, card ->
                val interactionSource = remember { MutableInteractionSource() }
                val isFocused by interactionSource.collectIsFocusedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (isFocused) cardFocusedScale(1.04f) else 1f,
                    animationSpec = tween(160),
                    label = "cinemaDockScale",
                )
                Column(
                    modifier = Modifier
                        .width(DockCardWidth)
                        .tvRailPinOnFocus(listState, index, TvDetailHorizontalInset)
                        .onFocusChanged { if (it.isFocused) onCardFocused?.invoke(index) }
                        .combinedClickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = card.onClick,
                        ),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    // Sticker-free 16:9 Cinema Frame
                    Box(
                        modifier = Modifier
                            .width(DockCardWidth)
                            .height(DockCardHeight)
                            .scale(scale)
                            .clip(DockCardShape)
                            .background(DarkSurfaceElevated)
                            .border(
                                width = if (isFocused) 2.dp else 1.dp,
                                color = if (isFocused) DockSilkIvory else DockSilkIvory.copy(alpha = 0.14f),
                                shape = DockCardShape,
                            ),
                    ) {
                        if (card.imageBitmap != null) {
                            Image(
                                bitmap = card.imageBitmap,
                                contentDescription = card.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            ThumbhashImage(
                                url = card.imageUrl,
                                thumbhash = card.thumbhash,
                                contentDescription = card.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                                defaultArtwork = DefaultArtworkKind.Video,
                            )
                        }
                        card.progress?.let { frac ->
                            WatchProgressBar(frac, height = WatchProgressBarDefaults.TvHeight)
                        }
                    }

                    // Clean 2-line caption neatly below the frame (zero sticker collision!)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = card.code,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.5.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = DockSilkChampagne,
                            maxLines = 1,
                        )
                        Text(
                            text = card.title,
                            fontSize = 10.5.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isFocused) DockSilkIvory else DockSilkIvory.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (card.completed || card.progress != null) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(if (card.completed) DockSilkEmerald else DockSilkChampagne),
                            )
                        }
                        Text(
                            text = card.meta,
                            fontSize = 9.5.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = DockSilkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private fun formatChapterTimestamp(seconds: Double): String {
    val total = seconds.toLong().coerceAtLeast(0L)
    val h = total / 3600L
    val m = (total % 3600L) / 60L
    val s = total % 60L
    return if (h > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%d:%02d", m, s)
    }
}
