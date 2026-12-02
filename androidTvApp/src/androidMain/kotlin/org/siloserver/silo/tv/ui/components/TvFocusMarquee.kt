package org.siloserver.silo.tv.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.coroutines.delay
import org.siloserver.silo.common.cards.LocalEpisodeSpoilerPrefs
import org.siloserver.silo.common.settings.titleLogoUrl
import org.siloserver.silo.common.ui.components.MachineTranslatedLabel
import org.siloserver.silo.model.catalog.hasMachineTranslatedOverview
import org.siloserver.silo.network.apiv2.FanartPluginLogo
import org.siloserver.silo.network.apiv2.FanartPluginV2Api
import org.siloserver.silo.tv.ui.theme.SiloOnSurface
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.SiloSecondaryText
import java.util.Locale

/**
 * Full-page editorial cinema billboard over the hero backdrop.
 *
 * Uses the entire vertical canvas from top to bottom rather than bunching copy
 * against the row dock:
 * - Top: tracked uppercase monospace breadcrumb (`CONTINUE WATCHING · SEASON 1 · EPISODE 1`)
 * - Upper third: clearlogo or editorial display title with generous breathing room
 * - Middle band: tracked monospace metadata, bold episode subtitle, and 3-line synopsis
 * - Lower open margin leading cleanly into the Jump In dock / lower shelves
 */
@Composable
fun TvFocusMarquee(
    content: TvMarqueeContent?,
    detailLine: String? = content?.detailLine,
    translation: TvMarqueeTranslation? = null,
    modifier: Modifier = Modifier,
    startPadding: androidx.compose.ui.unit.Dp = 88.dp,
    topPadding: androidx.compose.ui.unit.Dp = TvPageBreadcrumbTopInset,
    bottomPadding: androidx.compose.ui.unit.Dp = 0.dp,
    animateTransition: Boolean = true,
    /** Full-canvas showcase rhythm used on Home's first fold. */
    editorialShowcase: Boolean = false,
    footer: (@Composable (TvMarqueeContent) -> Unit)? = null,
    airDate: String? = content?.airDate,
    runtimeMinutes: Int? = content?.runtimeMinutes,
) {
    val shownDetailLine = tvMarqueeDetailLine(airDate, detailLine)
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(start = startPadding, top = topPadding, bottom = bottomPadding)
            .clipToBounds(),
        contentAlignment = Alignment.TopStart,
    ) {
        var hasDisplayedContent by remember { mutableStateOf(false) }
        val spoilerPrefs = LocalEpisodeSpoilerPrefs.current
        val snapInitialContent = content != null && !hasDisplayedContent
        LaunchedEffect(content != null) {
            if (content != null) hasDisplayedContent = true
        }
        if (animateTransition) {
            Crossfade(
                targetState = content,
                animationSpec = tween(
                    if (snapInitialContent) 0 else TvMarqueeCrossfadeMs,
                    easing = TvMarqueeEasing,
                ),
                label = "tvFocusMarquee",
                modifier = Modifier.fillMaxSize(),
            ) { value ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopStart,
                ) {
                    if (value != null) {
                        TvMarqueeBlock(
                            content = if (content != null && value.id == content.id) {
                                content
                            } else {
                                value.underPrefs(spoilerPrefs)
                            },
                            detailLine = shownDetailLine.takeIf { value.id == content?.id },
                            translation = translation.takeIf { it?.contentId == value.contentId },
                            editorialShowcase = editorialShowcase,
                            footer = footer,
                            runtimeMinutes = if (value.id == content?.id) {
                                runtimeMinutes ?: value.runtimeMinutes
                            } else {
                                value.runtimeMinutes
                            },
                        )
                    }
                }
            }
        } else if (content != null) {
            TvMarqueeBlock(
                content = content,
                detailLine = shownDetailLine,
                translation = translation.takeIf { it?.contentId == content.contentId },
                editorialShowcase = editorialShowcase,
                footer = footer,
                runtimeMinutes = runtimeMinutes ?: content.runtimeMinutes,
            )
        }
    }
}

@Composable
private fun TvMarqueeBlock(
    content: TvMarqueeContent,
    detailLine: String?,
    translation: TvMarqueeTranslation? = null,
    editorialShowcase: Boolean = false,
    footer: (@Composable (TvMarqueeContent) -> Unit)? = null,
    runtimeMinutes: Int? = content.runtimeMinutes,
) {
    var titleLineCount by remember(content.id) { mutableStateOf(1) }
    val directLogoUrl = titleLogoUrl(content.logoUrl)
    val fanartPluginApi = remember {
        org.koin.core.context.GlobalContext.getOrNull()?.getOrNull<FanartPluginV2Api>()
    }
    var pluginLogo by remember(content.contentId) { mutableStateOf<FanartPluginLogo?>(null) }
    LaunchedEffect(content.contentId, directLogoUrl) {
        if (directLogoUrl.isNullOrBlank() && fanartPluginApi != null) {
            val rawType = content.source.type.lowercase(Locale.US)
            val isVideo = rawType in setOf("movie", "movies", "series", "show", "tv", "season", "episode")
            if (isVideo) {
                delay(220)
                val mediaKind = if (rawType in setOf("movie", "movies")) "movie" else "series"
                pluginLogo = fanartPluginApi.getTitleLogo(
                    mediaType = mediaKind,
                    tmdbId = null,
                    tvdbId = null,
                    title = content.title,
                    year = content.year?.takeIf { it > 0 },
                )
            }
        }
    }
    val logoUrl = directLogoUrl ?: titleLogoUrl(pluginLogo?.fallbackUrl)
    val logoBytes = if (directLogoUrl == null) pluginLogo?.imageBytes?.takeIf { it.isNotEmpty() } else null
    val logoRequestKey = when {
        logoBytes != null && pluginLogo != null -> pluginLogo!!.cacheKey
        !logoUrl.isNullOrBlank() -> logoUrl
        else -> null
    }
    var logoLoaded by remember(logoRequestKey) { mutableStateOf(false) }
    var showTitleFallback by remember(logoRequestKey) { mutableStateOf(false) }
    LaunchedEffect(logoRequestKey) {
        delay(MarqueeLogoGraceMs)
        if (!logoLoaded) showTitleFallback = true
    }
    val logoAlpha = animateFloatAsState(
        targetValue = if (logoLoaded) 1f else 0f,
        animationSpec = tween(TvMarqueeCrossfadeMs, easing = TvMarqueeEasing),
        label = "marqueeLogoAlpha",
    )
    val logoFadeDone by remember(logoAlpha) { derivedStateOf { logoAlpha.value >= 1f } }

    val eyebrowText = remember(content.rowTitle, content.isEpisode, content.seasonNumber, content.episodeNumber, content.year) {
        buildList {
            content.rowTitle.trim().takeIf { it.isNotEmpty() }?.let { add(it.uppercase(Locale.US)) }
            if (content.isEpisode) {
                content.seasonNumber?.let { add("SEASON $it") }
                content.episodeNumber?.let { add("EPISODE $it") }
            } else {
                content.year?.let { add(it.toString()) }
            }
        }.joinToString("  ·  ")
    }

    val effectiveRuntimeMinutes = runtimeMinutes ?: content.runtimeMinutes
    val monoMetaLine = remember(content.badges, content.year, effectiveRuntimeMinutes) {
        buildList {
            content.badges.firstOrNull()?.takeIf { it.isNotBlank() }?.let { add(it.uppercase(Locale.US)) }
            content.year?.let { add(it.toString()) }
            effectiveRuntimeMinutes?.takeIf { it > 0 }?.let { mins ->
                if (mins >= 60) {
                    val h = mins / 60
                    val m = mins % 60
                    add(if (m == 0) "${h}H" else "${h}H ${m}M")
                } else {
                    add("$mins MIN")
                }
            }
        }.joinToString("  ·  ")
    }

    val hidesSynopsis = content.isEpisode && LocalEpisodeSpoilerPrefs.current.hidesOverview(
        org.siloserver.silo.model.settings.EpisodeSpoilers.isUnwatched(content.source),
    )
    val synopsisText = (translation?.synopsis ?: content.synopsis)
        ?.takeIf { it.isNotBlank() && !hidesSynopsis }
    val translating = translation?.translating == true
    val machineTranslated = !translating && synopsisText != null &&
        (translation?.machineTranslated ?: hasMachineTranslatedOverview(content.source.machineTranslatedFields))

    val marqueeRatings = remember(content.metaParts) {
        content.metaParts.filterIsInstance<TvHeroFactToken.ExternalRating>().map { it.rating }
    }
    val nonRatingMetaParts = remember(content.metaParts, marqueeRatings) {
        if (marqueeRatings.isNotEmpty()) {
            content.metaParts.filterNot { it is TvHeroFactToken.ExternalRating }
        } else {
            content.metaParts
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!editorialShowcase && marqueeRatings.isNotEmpty()) {
            TvCriticsTelemetryRail(
                ratings = marqueeRatings,
                maxItems = 4,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 48.dp),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = MarqueeContentWidth),
        ) {
        // 1. Top Breadcrumb — pinned cleanly at the canonical page breadcrumb slot
        if (eyebrowText.isNotEmpty()) {
            TvPageBreadcrumb(text = eyebrowText)
        }

        // Generous upper breathing room before the title/clearlogo
        if (editorialShowcase) {
            Spacer(modifier = Modifier.weight(0.36f))
        } else {
            Spacer(modifier = Modifier.height(10.dp))
        }

        // 2. Upper-third Clearlogo or Editorial Title (fixed full-box fit, identical size on every row)
        if (logoRequestKey != null) {
            val logoContext = LocalContext.current
            val density = LocalDensity.current
            val (logoMaxWidthPx, logoMaxHeightPx) = remember(density) {
                with(density) { MarqueeLogoMaxWidth.roundToPx() to MarqueeLogoHeight.roundToPx() }
            }
            val resolvedData: Any = logoBytes ?: logoUrl!!
            val logoRequest = remember(logoRequestKey, logoMaxWidthPx, logoMaxHeightPx) {
                ImageRequest.Builder(logoContext)
                    .data(resolvedData)
                    .size(logoMaxWidthPx, logoMaxHeightPx)
                    .apply {
                        if (logoBytes != null && pluginLogo != null) {
                            memoryCacheKey(pluginLogo!!.cacheKey)
                        }
                    }
                    .crossfade(false)
                    .trimTransparentLogo()
                    .build()
            }
            Box(
                modifier = Modifier
                    .width(MarqueeLogoMaxWidth)
                    .height(MarqueeLogoHeight),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (!logoLoaded || !logoFadeDone) {
                    Text(
                        text = content.title,
                        style = TextStyle(
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = MarqueeTitleSize,
                            lineHeight = MarqueeTitleSize * 1.1f,
                            letterSpacing = 1.2.sp,
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.65f),
                                offset = Offset(0f, 4f),
                                blurRadius = 18f,
                            ),
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        onTextLayout = { titleLineCount = it.lineCount },
                        modifier = Modifier.drawAlpha {
                            if (showTitleFallback) 1f - logoAlpha.value else 0f
                        },
                    )
                }
                AsyncImage(
                    model = logoRequest,
                    contentDescription = content.title,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterStart,
                    onSuccess = { logoLoaded = true },
                    onError = { showTitleFallback = true },
                    modifier = Modifier
                        .fillMaxSize()
                        .drawAlpha { logoAlpha.value },
                )
            }
        } else {
            Text(
                text = content.title,
                style = TextStyle(
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = MarqueeTitleSize,
                    lineHeight = MarqueeTitleSize * 1.1f,
                    letterSpacing = 1.2.sp,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.65f),
                        offset = Offset(0f, 4f),
                        blurRadius = 18f,
                    ),
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { titleLineCount = it.lineCount },
            )
        }

        // Airy editorial separation between title and the middle synopsis block
        if (editorialShowcase) {
            Spacer(modifier = Modifier.weight(0.36f))
        } else {
            Spacer(modifier = Modifier.height(10.dp))
        }

        // 3. Middle band: metadata + bold episode title + synopsis
        Column(
            verticalArrangement = Arrangement.spacedBy(if (editorialShowcase) 6.dp else 5.dp),
        ) {
            if (monoMetaLine.isNotEmpty() && (editorialShowcase || content.badges.isNotEmpty())) {
                val specParts = remember(content.specLine) {
                    content.specLine
                        ?.split("·")
                        ?.map { it.trim().uppercase(Locale.US) }
                        ?.filter { it.isNotEmpty() }
                        ?.take(3)
                        ?: emptyList()
                }
                val combinedSpecLine = remember(monoMetaLine, specParts) {
                    if (specParts.isEmpty()) monoMetaLine
                    else "$monoMetaLine  ·  ${specParts.joinToString("  ·  ")}"
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = combinedSpecLine,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp,
                        letterSpacing = 1.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = SiloPeach.copy(alpha = 0.90f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (machineTranslated) {
                        MachineTranslatedLabel(
                            color = SiloSecondaryText,
                            compact = true,
                            iconSize = 14.dp,
                        )
                    }
                }
                if (editorialShowcase && marqueeRatings.isNotEmpty()) {
                    TvInlineReviewsCapsule(
                        ratings = marqueeRatings,
                        maxItems = 4,
                    )
                }
            } else if (content.badges.isNotEmpty() || nonRatingMetaParts.isNotEmpty() || machineTranslated) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (content.badges.isNotEmpty()) {
                        Text(
                            text = content.badges.joinToString("  ·  ") { it.uppercase(Locale.US) },
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.5.sp,
                            lineHeight = 14.sp,
                            letterSpacing = 1.4.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SiloPeach.copy(alpha = 0.90f),
                            maxLines = 1,
                        )
                    }
                    if (nonRatingMetaParts.isNotEmpty()) {
                        TvFactsRow(
                            tokens = nonRatingMetaParts,
                            style = LocalTextStyle.current.merge(
                                TextStyle(
                                    color = SiloSecondaryText,
                                    fontSize = MarqueeMetaSize,
                                    fontWeight = FontWeight.Medium,
                                ),
                            ),
                            spacing = MarqueeMetaGap,
                        )
                    }
                    if (machineTranslated) {
                        MachineTranslatedLabel(
                            color = SiloSecondaryText,
                            compact = true,
                            iconSize = 14.dp,
                        )
                    }
                }
            }

            // Bold episode subtitle right above synopsis (e.g. "Tape 1, Side A")
            if (content.isEpisode && !content.episodeTitle.isNullOrBlank()) {
                Text(
                    text = content.episodeTitle,
                    color = Color.White,
                    fontSize = 15.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            synopsisText?.let { synopsis ->
                val pulse: State<Float>? = if (translating) {
                    rememberInfiniteTransition(label = "marqueeTranslating").animateFloat(
                        initialValue = 0.35f,
                        targetValue = 0.7f,
                        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
                        label = "marqueeTranslatingAlpha",
                    )
                } else {
                    null
                }
                Text(
                    text = synopsis,
                    color = SiloSecondaryText,
                    fontSize = if (editorialShowcase) 14.sp else MarqueeSynopsisSize,
                    lineHeight = if (editorialShowcase) 19.5.sp else MarqueeSynopsisSize * 1.32f,
                    maxLines = if (editorialShowcase) 3 else if (titleLineCount > 1) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .widthIn(max = MarqueeSynopsisMaxWidth)
                        .drawAlpha { pulse?.value ?: 1f },
                )
            }

            if (!editorialShowcase) {
                Box(
                    modifier = Modifier
                        .height(MarqueeDetailLineHeight)
                        .widthIn(max = MarqueeSynopsisMaxWidth),
                    contentAlignment = Alignment.TopStart,
                ) {
                    Crossfade(
                        targetState = detailLine?.takeIf { it.isNotBlank() },
                        animationSpec = tween(TvMarqueeCrossfadeMs, easing = TvMarqueeEasing),
                        label = "tvMarqueeDetailLine",
                    ) { line ->
                        if (line != null) {
                            Text(
                                text = line,
                                color = SiloOnSurface.copy(alpha = 0.72f),
                                fontSize = MarqueeDetailSize,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = MarqueeSynopsisMaxWidth),
                            )
                        }
                    }
                }

                content.specLine
                    ?.split(" · ")
                    ?.map { it.trim().uppercase(Locale.US) }
                    ?.filter { it.isNotEmpty() }
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { specs ->
                        Text(
                            text = specs.joinToString("  ·  "),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            lineHeight = 13.sp,
                            letterSpacing = 1.3.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SiloPeach.copy(alpha = 0.86f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
            }

            footer?.invoke(content)
        }

        // Open breathing room below the synopsis down to the Jump In / row dock
        if (editorialShowcase) {
            Spacer(modifier = Modifier.weight(1.25f))
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
        }
    }
}

private fun Modifier.drawAlpha(alpha: () -> Float): Modifier = graphicsLayer {
    val value = alpha()
    this.alpha = value
    clip = value != 1f
}

private val MarqueeContentWidth = 460.dp
private val MarqueeSynopsisMaxWidth = 420.dp
private val MarqueeLogoMaxWidth = 420.dp
private val MarqueeLogoHeight = 112.dp
private val MarqueeDetailLineHeight = 18.dp
private val MarqueeTitleSize = 40.sp
private val MarqueeMetaSize = 14.sp
private val MarqueeMetaGap = 4.dp
private val MarqueeDetailSize = 13.5.sp
private val MarqueeSynopsisSize = 14.5.sp
private const val MarqueeLogoGraceMs = 700L
