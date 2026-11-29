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

private val DockRulerShape = RoundedCornerShape(100.dp)
private val DockRulerBg = Color(0xB80E141D)
private val DockRulerBorder = Color.White.copy(alpha = 0.12f)
private val DockDividerColor = Color.White.copy(alpha = 0.12f)
private val DockTrackIdle = Color.White.copy(alpha = 0.16f)
private val DockDotIdle = Color(0xFF2B3444)
private val DockDotBorder = Color.White.copy(alpha = 0.24f)
private val DockCardWidth = 144.dp
private val DockCardHeight = 81.dp
private val DockCardShape = RoundedCornerShape(10.dp)
private val DockBadgeShape = RoundedCornerShape(6.dp)
private val DockBadgeBg = Color(0xC2080B10)

private data class CinemaDockCardModel(
    val key: String,
    val tag: String,
    val subtitle: String,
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
                val subtitleLabel = if (chTitle.equals("Chapter $chNum", ignoreCase = true)) {
                    tsLabel
                } else {
                    "$tsLabel · $chTitle"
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
                        tag = "Chapter $chNum",
                        subtitle = subtitleLabel,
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
                        tag = if (resumePositionSeconds != null && resumePositionSeconds > 0.0) "Resume" else "Feature Film",
                        subtitle = specLabel,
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

    val upModifier = Modifier.onPreviewKeyEvent { ev ->
        if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp) {
            onReturnToHero()
        } else {
            false
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // 1. Slim 28dp Chapter Ruler Capsule
        MovieSlimChapterRuler(
            chapters = chapters,
            activeIndex = clampedChapterIdx,
            resumePositionSeconds = resumePositionSeconds,
            selectedVersion = selectedVersion,
            runtimeLabel = runtimeRightLabel,
            onChapterFocused = { activeChapterIdx = it },
            onChapterSelected = { idx ->
                activeChapterIdx = idx
                chapters.getOrNull(idx)?.let { onPlayAt(it.startSeconds) }
            },
            modifier = Modifier
                .padding(horizontal = TvDetailHorizontalInset)
                .then(upModifier),
        )

        // 2. 144×81dp 16:9 Chapters Stills Dock (exact same geometry as Series Episode Dock)
        CinemaStillsDockRow(
            cards = dockCards,
            onCardFocused = { idx ->
                if (idx in chapters.indices) activeChapterIdx = idx
            },
            onDirectionUp = if (chapters.isEmpty()) onReturnToHero else null,
        )
    }
}

@Composable
private fun MovieSlimChapterRuler(
    chapters: List<VersionChapter>,
    activeIndex: Int,
    resumePositionSeconds: Double?,
    selectedVersion: FileVersion?,
    runtimeLabel: String?,
    onChapterFocused: (Int) -> Unit,
    onChapterSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeChapter = chapters.getOrNull(activeIndex)
    val leftTitle = if (activeChapter != null) {
        val num = activeIndex + 1
        val name = activeChapter.title.trim().ifBlank { "SCENE $num" }.uppercase(Locale.US)
        "CH $num · $name"
    } else {
        "SCENES & EXTRAS"
    }
    val leftSub = if (activeChapter != null) {
        formatChapterTimestamp(activeChapter.startSeconds)
    } else {
        TvDetailMetadata.codecBadges(selectedVersion).joinToString(" · ").ifBlank { "FEATURE" }
    }
    val progressFraction = when {
        chapters.size > 1 -> activeIndex.toFloat() / (chapters.size - 1).toFloat()
        resumePositionSeconds != null && (selectedVersion?.duration ?: 0.0) > 0.0 ->
            (resumePositionSeconds / selectedVersion!!.duration).toFloat().coerceIn(0f, 1f)
        else -> 0.25f
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .clip(DockRulerShape)
            .background(DockRulerBg)
            .border(1.dp, DockRulerBorder, DockRulerShape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.widthIn(max = 220.dp),
        ) {
            Text(
                text = leftTitle,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                lineHeight = 11.sp,
                letterSpacing = 1.0.sp,
                fontWeight = FontWeight.Bold,
                color = SiloPeach,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Text(
                text = leftSub,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.5.sp,
                lineHeight = 10.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.64f),
                maxLines = 1,
            )
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(14.dp)
                .background(DockDividerColor),
        )

        // Center timeline spine
        Box(
            modifier = Modifier
                .weight(1f)
                .height(24.dp)
                .drawBehind {
                    val y = size.height / 2f
                    val startX = 6.dp.toPx()
                    val endX = (size.width - 6.dp.toPx()).coerceAtLeast(startX)
                    val stroke = 1.dp.toPx()
                    drawLine(
                        color = DockTrackIdle,
                        start = Offset(startX, y),
                        end = Offset(endX, y),
                        strokeWidth = stroke,
                    )
                    val splitX = startX + (endX - startX) * progressFraction
                    if (splitX > startX) {
                        drawLine(
                            color = SiloPeach,
                            start = Offset(startX, y),
                            end = Offset(splitX, y),
                            strokeWidth = stroke,
                        )
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (chapters.isNotEmpty()) {
                val visibleChapters = remember(chapters) { chapters.take(16) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusGroup(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    visibleChapters.forEachIndexed { idx, chapter ->
                        val isSelected = idx == activeIndex
                        val isDone = resumePositionSeconds != null &&
                            chapter.endSeconds > 0.0 &&
                            resumePositionSeconds >= chapter.endSeconds
                        val interactionSource = remember { MutableInteractionSource() }
                        val isFocused by interactionSource.collectIsFocusedAsState()
                        val expanded = isSelected || isFocused
                        Box(
                            modifier = Modifier
                                .height(20.dp)
                                .widthIn(min = if (expanded) 30.dp else 16.dp)
                                .onFocusChanged { if (it.isFocused) onChapterFocused(idx) }
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = { onChapterSelected(idx) },
                                )
                                .then(
                                    if (expanded) {
                                        Modifier
                                            .clip(DockRulerShape)
                                            .background(SiloPeach)
                                            .border(
                                                width = if (isFocused) 1.5.dp else 1.dp,
                                                color = Color.White,
                                                shape = DockRulerShape,
                                            )
                                            .padding(horizontal = 6.dp)
                                    } else {
                                        Modifier
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (expanded) {
                                Text(
                                    text = "C${idx + 1}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SiloOnPeach,
                                    maxLines = 1,
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(if (isDone) 5.5.dp else 4.5.dp)
                                        .clip(CircleShape)
                                        .background(if (isDone) SiloPeach else DockDotIdle)
                                        .border(1.dp, if (isDone) SiloPeach else DockDotBorder, CircleShape),
                                )
                            }
                        }
                    }
                }
            }
        }

        runtimeLabel?.let { rightText ->
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(14.dp)
                    .background(DockDividerColor),
            )
            Text(
                text = rightText,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.5.sp,
                lineHeight = 10.sp,
                letterSpacing = 0.8.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.56f),
                maxLines = 1,
            )
        }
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
                val typeLabel = v.type.ifBlank { "Trailer" }.uppercase(Locale.US)
                val ytThumb = "https://i.ytimg.com/vi/${Uri.encode(v.key)}/hqdefault.jpg"
                CinemaDockCardModel(
                    key = "ext-trailer-${detail.tmdbId}-${v.key}-$idx",
                    tag = if (v.official) "▶ $typeLabel · OFFICIAL" else "▶ $typeLabel",
                    subtitle = v.name.ifBlank { "${detail.title} · ${v.type.ifBlank { "Trailer" }}" },
                    imageUrl = ytThumb,
                    thumbhash = null,
                    onClick = { playYoutubeKey(v.key, v.name, v.type, v.official) },
                )
            }
        } else {
            listOf(
                CinemaDockCardModel(
                    key = "ext-trailer-search-${detail.tmdbId}",
                    tag = "▶ YOUTUBE TRAILER",
                    subtitle = "${detail.title} · Official Trailer",
                    imageUrl = fallbackBackdrop,
                    thumbhash = null,
                    onClick = { openUrl(ytSearchUrl) },
                ),
            )
        }
    }

    val upKeyModifier = if (onReturnToHero != null) {
        Modifier.onPreviewKeyEvent { ev ->
            if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionUp) {
                onReturnToHero()
            } else {
                false
            }
        }
    } else {
        Modifier
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Slim 28dp Trailers & Clips Ruler (replaces Chapters/Episodes bar on out-of-library items)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = TvDetailHorizontalInset)
                .height(28.dp)
                .clip(DockRulerShape)
                .background(DockRulerBg)
                .border(1.dp, DockRulerBorder, DockRulerShape)
                .padding(horizontal = 12.dp)
                .then(upKeyModifier),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "▶ TRAILERS & CLIPS",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    letterSpacing = 1.1.sp,
                    fontWeight = FontWeight.Bold,
                    color = SiloPeach,
                    maxLines = 1,
                )
                Text(
                    text = if (videos.isNotEmpty()) "${videos.size} ${if (videos.size == 1) "VIDEO" else "VIDEOS"}" else "YOUTUBE",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.5.sp,
                    color = Color.White.copy(alpha = 0.64f),
                    maxLines = 1,
                )
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(14.dp)
                    .background(DockDividerColor),
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .focusGroup(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val pillItems: List<Pair<String, () -> Unit>> = if (videos.isNotEmpty()) {
                    videos.take(5).map { v ->
                        val label = v.type.ifBlank { "Trailer" }.uppercase(Locale.US)
                        label to { playYoutubeKey(v.key, v.name, v.type, v.official) }
                    }
                } else {
                    listOf("OFFICIAL TRAILER" to { openUrl(ytSearchUrl) })
                }
                pillItems.forEachIndexed { idx, (label, action) ->
                    val interactionSource = remember { MutableInteractionSource() }
                    val isFocused by interactionSource.collectIsFocusedAsState()
                    val active = idx == clampedVideoIdx || isFocused
                    Box(
                        modifier = Modifier
                            .height(18.dp)
                            .onFocusChanged { if (it.isFocused) activeVideoIdx = idx }
                            .clip(DockRulerShape)
                            .background(if (active) SiloPeach else Color(0xFF0E141D))
                            .border(
                                width = if (isFocused) 1.5.dp else if (active) 1.dp else 0.75.dp,
                                color = if (active) Color.White else Color.White.copy(alpha = 0.16f),
                                shape = DockRulerShape,
                            )
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = action,
                            )
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "▶ $label",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            letterSpacing = 0.7.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) SiloOnPeach else Color(0xFFC9D3E3),
                            maxLines = 1,
                        )
                    }
                }
            }
            Text(
                text = "YOUTUBE ↗",
                fontFamily = FontFamily.Monospace,
                fontSize = 8.5.sp,
                color = Color.White.copy(alpha = 0.54f),
                maxLines = 1,
            )
        }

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
                .height(DockCardHeight + 12.dp)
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
            contentPadding = PaddingValues(horizontal = TvDetailHorizontalInset, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(cards, key = { _, card -> card.key }) { index, card ->
                val interactionSource = remember { MutableInteractionSource() }
                val isFocused by interactionSource.collectIsFocusedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (isFocused) cardFocusedScale(1.06f) else 1f,
                    animationSpec = tween(180),
                    label = "cinemaDockScale",
                )
                Box(
                    modifier = Modifier
                        .width(DockCardWidth)
                        .height(DockCardHeight)
                        .scale(scale)
                        .tvRailPinOnFocus(listState, index, TvDetailHorizontalInset)
                        .onFocusChanged { if (it.isFocused) onCardFocused?.invoke(index) }
                        .shadow(
                            elevation = if (isFocused) CardOutline.shadowElevation else 8.dp,
                            shape = DockCardShape,
                            ambientColor = if (isFocused) SiloPeachGlow else Color.Black,
                            spotColor = if (isFocused) SiloPeachGlow else Color.Black,
                        )
                        .clip(DockCardShape)
                        .background(DarkSurfaceElevated)
                        .border(
                            width = if (isFocused) CardOutline.width else 1.dp,
                            color = if (isFocused) SiloPeach else Color.White.copy(alpha = 0.14f),
                            shape = DockCardShape,
                        )
                        .combinedClickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = card.onClick,
                        ),
                ) {
                    if (card.imageBitmap != null) {
                        Image(
                            bitmap = card.imageBitmap,
                            contentDescription = card.subtitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        ThumbhashImage(
                            url = card.imageUrl,
                            thumbhash = card.thumbhash,
                            contentDescription = card.subtitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            defaultArtwork = DefaultArtworkKind.Video,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.00f to Color.Transparent,
                                    0.42f to Color.Transparent,
                                    1.00f to Color(0xE8080B10),
                                ),
                            ),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .clip(DockBadgeShape)
                            .background(DockBadgeBg)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = card.tag,
                            fontSize = 9.5.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isFocused) SiloPeach else Color.White.copy(alpha = 0.94f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (card.completed) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(17.dp)
                                .clip(CircleShape)
                                .background(SiloPeach),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = SiloOnPeach,
                                modifier = Modifier.size(10.dp),
                            )
                        }
                    }
                    Text(
                        text = card.subtitle,
                        fontSize = 10.sp,
                        lineHeight = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = if (isFocused) 1f else 0.90f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 7.dp, end = 7.dp, bottom = 6.dp),
                    )
                    card.progress?.let { frac ->
                        WatchProgressBar(frac, height = WatchProgressBarDefaults.TvHeight)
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
