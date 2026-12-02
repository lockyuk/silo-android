package org.siloserver.silo.tv.ui.screens.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import org.siloserver.silo.model.catalog.DisplayRating
import org.siloserver.silo.tv.ui.components.TvInlineReviewsCapsule
import org.siloserver.silo.tv.ui.theme.SiloPeach
import androidx.compose.runtime.remember
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import org.siloserver.silo.tv.ui.components.trimTransparentLogo
import org.siloserver.silo.common.cards.LocalCardPresentation
import org.siloserver.silo.model.settings.CardPosterSize
import org.siloserver.silo.common.i18n.text
import org.siloserver.silo.common.settings.titleLogoUrl
import org.siloserver.silo.common.ui.components.ThumbhashImage
import org.siloserver.silo.tv.R
import org.siloserver.silo.tv.ui.components.TvFactsRow
import org.siloserver.silo.tv.ui.components.TvHeroFactToken
import org.siloserver.silo.tv.ui.theme.SiloOnSurface

/**
 * Approved tvOS detail hero, mapped onto Android TV's half-scale layout
 * canvas. The page owns the sampled opaque tint; this composable draws only
 * the crisp top-trailing artwork and its alpha masks, so the image naturally
 * scrolls away with the hero instead of behaving like a fixed backdrop.
 *
 * The editorial and action stack is top-leading (50dp / 58dp = tvOS
 * 100pt / 116pt), while the artwork occupies the trailing 64 percent and
 * dissolves into the page surface at its leading and lower edges. The action
 * cluster remains full-width and focus-grouped; Version and Subtitles live in
 * that same row as circular actions.
 */
@Composable
internal fun TvDetailHero(
    title: String,
    seriesTitle: String?,
    logoUrl: String?,
    backdropUrl: String?,
    backdropThumbhash: String?,
    sourceTokens: List<String>,
    ratingChip: String?,
    overview: String?,
    tagline: String?,
    factsLine: List<TvHeroFactToken>,
    directorText: String?,
    actions: @Composable () -> Unit,
    playbackSummary: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    /** Series reserves its editorial and disclosure slots as episodes change. */
    compactSeries: Boolean = false,
    // Optional description-translation affordance (Apple tvOS parity),
    // rendered as its own focus stop directly under the synopsis.
    translation: (@Composable () -> Unit)? = null,
    /** The shown synopsis was machine-translated: mark it "Translated by AI". */
    machineTranslated: Boolean = false,
    /** Shown in the synopsis slot when [overview] is null/blank (omitted when spoiler-hidden). */
    emptyOverviewPlaceholder: String? = null,
    /** Optional status badge beside the hero eyebrow (e.g. "NOT IN LIBRARY"). */
    availabilityBadge: String? = null,
    /** Optional right-aligned clickable pill in the hero eyebrow row (e.g. Collections pill). */
    trailingEyebrowBadge: (@Composable () -> Unit)? = null,
    /** Server-supplied external ratings rendered as a borderless right-edge Critics Telemetry rail. */
    telemetryRatings: List<DisplayRating> = emptyList(),
    /** Compact glass codec badges shown beside the mono metadata line (e.g. "4K DV", "ATMOS"). */
    codecBadges: List<String> = emptyList(),
    /** Bold white single-line lead directly above the synopsis (e.g. "S14:E9 · Title" or "Directed by …"). */
    leadLine: String? = null,
    /** When false, the parent page owns a constant fixed [TvDetailFixedBackdrop] behind the scrolling LazyColumn. */
    drawBackdrop: Boolean = true,
    /** Optional pre-fetched clearlogo image bytes (e.g. from community.fanart-tv v0.2.1). */
    logoBytes: ByteArray? = null,
    /** Cache key for [logoBytes]. */
    logoBytesCacheKey: String? = null,
    /** Grows the hero, not the artwork, for a taller summary strip (request
     *  detail's status and stage track) so the actions stay inside its clip. */
    extraHeight: Dp = 0.dp,
    onBack: (() -> Unit)? = null,
    backLabel: String? = null,
) {
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val heightFraction = HERO_HEIGHT_FRACTION
    val heroHeight = screenHeight * heightFraction + extraHeight

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(heroHeight)
            .clipToBounds(),
    ) {
        if (drawBackdrop) {
            val artworkWidth = maxWidth * ARTWORK_WIDTH_FRACTION
            val artworkHeight = maxOf(heroHeight, maxWidth * 9f / 16f * ARTWORK_HEIGHT_FRACTION)
            TvDetailBackdropArtwork(
                title = title,
                backdropUrl = backdropUrl,
                backdropThumbhash = backdropThumbhash,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .width(artworkWidth)
                    .height(artworkHeight),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = HERO_TOP_INSET, bottom = 8.dp, start = TvDetailHorizontalInset, end = TvDetailHorizontalInset),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            EditorialColumn(
                title = title,
                seriesTitle = seriesTitle,
                logoUrl = logoUrl,
                logoBytes = logoBytes,
                logoBytesCacheKey = logoBytesCacheKey,
                sourceTokens = sourceTokens,
                ratingChip = ratingChip,
                overview = overview,
                tagline = tagline,
                factsLine = factsLine,
                directorText = directorText,
                leadLine = leadLine,
                codecBadges = codecBadges,
                contentMaxWidth = HERO_CONTENT_MAX_WIDTH,
                verticalSpacing = EDITORIAL_SPACING,
                collapsedSynopsisLines = 3,
                compactSeries = compactSeries,
                onBack = onBack,
                backLabel = backLabel,
                translation = translation.takeUnless { compactSeries },
                machineTranslated = machineTranslated && !compactSeries,
                emptyOverviewPlaceholder = emptyOverviewPlaceholder,
                availabilityBadge = availabilityBadge,
                trailingEyebrowBadge = trailingEyebrowBadge,
                telemetryRatings = telemetryRatings,
                playbackSummary = playbackSummary,
                modifier = Modifier.weight(1f),
            )

            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .fillMaxWidth()
                    .focusGroup(),
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { actions() }
                    if (compactSeries && translation != null) {
                        translation()
                    } else if (compactSeries && machineTranslated) {
                        TvMachineTranslatedLabel()
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialColumn(
    title: String,
    seriesTitle: String?,
    logoUrl: String?,
    logoBytes: ByteArray? = null,
    logoBytesCacheKey: String? = null,
    sourceTokens: List<String>,
    ratingChip: String?,
    overview: String?,
    tagline: String?,
    factsLine: List<TvHeroFactToken>,
    directorText: String?,
    leadLine: String? = null,
    codecBadges: List<String> = emptyList(),
    contentMaxWidth: androidx.compose.ui.unit.Dp,
    verticalSpacing: androidx.compose.ui.unit.Dp,
    collapsedSynopsisLines: Int,
    compactSeries: Boolean,
    translation: (@Composable () -> Unit)? = null,
    machineTranslated: Boolean = false,
    emptyOverviewPlaceholder: String? = null,
    availabilityBadge: String? = null,
    trailingEyebrowBadge: (@Composable () -> Unit)? = null,
    telemetryRatings: List<DisplayRating> = emptyList(),
    playbackSummary: (@Composable () -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    backLabel: String? = null,
    modifier: Modifier = Modifier,
) {
    val isCombinedSeriesEpisode = compactSeries && !seriesTitle.isNullOrBlank()
    val breadcrumbText = remember(sourceTokens) {
        sourceTokens.filter { it.isNotBlank() }.joinToString("  ·  ").uppercase()
    }
    val resolvedLeadLine = remember(leadLine, isCombinedSeriesEpisode, title, directorText) {
        leadLine?.trim()?.takeIf { it.isNotEmpty() }
            ?: title.takeIf { isCombinedSeriesEpisode && it.isNotBlank() }
            ?: directorText?.trim()?.takeIf { it.isNotEmpty() }
    }
    val resources = org.siloserver.silo.common.i18n.localizedResources()
    val monoMetaText = remember(ratingChip, factsLine, resources) {
        buildList {
            ratingChip?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it.uppercase()) }
            factsLine.forEach { token ->
                when (token) {
                    is TvHeroFactToken.TextToken -> token.value.trim().takeIf { it.isNotEmpty() }?.let { add(it.uppercase()) }
                    is TvHeroFactToken.NumberToken -> add(token.value.value.toString())
                    is TvHeroFactToken.ResToken -> {
                        val str = if (token.args.isEmpty()) resources.getString(token.id)
                        else resources.getString(token.id, *token.args.toTypedArray())
                        str.trim().takeIf { it.isNotEmpty() }?.let { add(it.uppercase()) }
                    }
                    is TvHeroFactToken.UiTextToken -> token.text.text(resources).trim().takeIf { it.isNotEmpty() }?.let { add(it.uppercase()) }
                    is TvHeroFactToken.Rating -> token.value.trim().takeIf { it.isNotEmpty() }?.let { add(it.uppercase()) }
                    is TvHeroFactToken.Chip, is TvHeroFactToken.ExternalRating -> Unit
                }
            }
        }.joinToString("  ·  ")
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start,
    ) {
        // 1. Canonical top tracked monospace breadcrumb + optional availability pill + right-aligned eyebrow action
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (breadcrumbText.isNotEmpty() || !availabilityBadge.isNullOrBlank() || trailingEyebrowBadge != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (breadcrumbText.isNotEmpty()) {
                        org.siloserver.silo.tv.ui.components.TvPageBreadcrumb(text = breadcrumbText)
                    }
                    availabilityBadge?.takeIf { it.isNotBlank() }?.let { badge ->
                        val badgeShape = RoundedCornerShape(999.dp)
                        Row(
                            modifier = Modifier
                                .clip(badgeShape)
                                .background(Color(0xE6141210))
                                .border(
                                    width = 1.dp,
                                    color = Color(0xFFE5D1B0).copy(alpha = 0.55f),
                                    shape = badgeShape,
                                )
                                .padding(horizontal = 9.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE5D1B0)),
                            )
                            Text(
                                text = badge.uppercase(),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                                lineHeight = 11.sp,
                                letterSpacing = 1.3.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE5D1B0),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (trailingEyebrowBadge != null) {
                        Spacer(modifier = Modifier.weight(1f))
                        trailingEyebrowBadge()
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))

        Column(
            modifier = Modifier.widthIn(max = contentMaxWidth),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        ) {
            // 2. Fixed-height Clearlogo / Display Title box
            Box(
                modifier = Modifier
                    .width(360.dp)
                    .height(90.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                TitleBlock(
                    title = if (isCombinedSeriesEpisode) seriesTitle!! else title,
                    seriesTitle = seriesTitle.takeUnless { isCombinedSeriesEpisode },
                    logoUrl = logoUrl,
                    logoBytes = logoBytes,
                    logoBytesCacheKey = logoBytesCacheKey,
                    compactSeries = compactSeries,
                )
            }

            // 3. Plain Warm-Ivory & Brushed Champagne Editorial Metadata (zero boxed codec chips)
            Box(
                modifier = Modifier
                    .height(SERIES_METADATA_SLOT_HEIGHT)
                    .clipToBounds(),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (monoMetaText.isNotEmpty() || codecBadges.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        if (monoMetaText.isNotEmpty()) {
                            Text(
                                text = monoMetaText,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Medium,
                                fontSize = 10.sp,
                                lineHeight = 14.sp,
                                letterSpacing = 1.2.sp,
                                color = Color(0xFFF5F2EC).copy(alpha = 0.86f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (monoMetaText.isNotEmpty() && codecBadges.isNotEmpty()) {
                            Text(
                                text = "·",
                                fontSize = 10.sp,
                                color = Color(0xFFE5D1B0).copy(alpha = 0.48f),
                            )
                        }
                        if (codecBadges.isNotEmpty()) {
                            Text(
                                text = codecBadges.take(3).joinToString("  ·  ") { it.uppercase() },
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp,
                                lineHeight = 14.sp,
                                letterSpacing = 1.0.sp,
                                color = Color(0xFFE5D1B0),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // 4. Borderless Obsidian Silk Inline Whisper Reviews directly underneath metadata
            if (telemetryRatings.isNotEmpty()) {
                TvInlineReviewsCapsule(ratings = telemetryRatings)
            }

            // 5. Bold White Lead Line + 3-Line Synopsis (top: 221dp, h: 86dp)
            val cleanOverview = overview?.trim()?.takeIf { it.isNotEmpty() }
            Box(
                modifier = Modifier
                    .height(SERIES_EPISODE_SYNOPSIS_HEIGHT)
                    .clipToBounds(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (!resolvedLeadLine.isNullOrBlank()) {
                        Text(
                            text = resolvedLeadLine,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            lineHeight = 17.sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (cleanOverview != null) {
                        TvExpandableSynopsis(
                            overview = cleanOverview,
                            tagline = tagline.takeUnless { isCombinedSeriesEpisode },
                            collapsedMaxLines = collapsedSynopsisLines,
                            dialogTitle = title,
                            previewText = cleanOverview,
                        )
                    } else if (!emptyOverviewPlaceholder.isNullOrBlank()) {
                        EmptySynopsisText(text = emptyOverviewPlaceholder)
                    }
                }
            }
            if (machineTranslated && !overview.isNullOrBlank()) TvMachineTranslatedLabel()
            translation?.invoke()
        }

        // Open cinematic breathing room between editorial copy and the lower action bar.
        Spacer(modifier = Modifier.weight(1f))
        playbackSummary?.invoke()
    }
}

@Composable
private fun HeroCodecBadge(text: String) {
    val shape = RoundedCornerShape(5.dp)
    val isLiveAccent = text.contains("LIVE", ignoreCase = true)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(org.siloserver.silo.tv.ui.theme.DarkSurface.copy(alpha = 0.78f))
            .border(
                width = 1.dp,
                color = if (isLiveAccent) SiloPeach.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.18f),
                shape = shape,
            )
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text.uppercase(),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.5.sp,
            lineHeight = 10.sp,
            letterSpacing = 0.9.sp,
            color = if (isLiveAccent) SiloPeach else Color(0xFFDCE4F2),
            maxLines = 1,
        )
    }
}

@Composable
private fun EmptySynopsisText(text: String) {
    Text(
        text = text,
        fontWeight = FontWeight.Normal,
        fontStyle = FontStyle.Italic,
        fontSize = 13.sp,
        lineHeight = 17.5.sp,
        color = Color.White.copy(alpha = 0.56f),
        textAlign = TextAlign.Start,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun HeroCreditLine(line: String) {
    Text(
        text = line,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 14.sp,
        color = Color.White.copy(alpha = 0.62f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun TitleBlock(
    title: String,
    seriesTitle: String?,
    logoUrl: String?,
    logoBytes: ByteArray? = null,
    logoBytesCacheKey: String? = null,
    compactSeries: Boolean = false,
) {
    val seriesContext = seriesTitle?.trim()?.takeIf { it.isNotEmpty() }
    // "Show title art" off: every title here is text, episodes included.
    val shownLogoUrl = titleLogoUrl(logoUrl)
    val hasLogoBytes = logoBytes != null && logoBytes.isNotEmpty() && titleLogoUrl("placeholder") != null

    when {
        hasLogoBytes || !shownLogoUrl.isNullOrBlank() -> {
            val logoContext = LocalContext.current
            val data: Any = if (hasLogoBytes) logoBytes!! else shownLogoUrl!!
            val reqKey = if (hasLogoBytes) (logoBytesCacheKey ?: title) else shownLogoUrl!!
            val logoRequest = remember(reqKey) {
                ImageRequest.Builder(logoContext)
                    .data(data)
                    .apply {
                        if (hasLogoBytes && !logoBytesCacheKey.isNullOrBlank()) {
                            memoryCacheKey(logoBytesCacheKey)
                        }
                    }
                    .crossfade(false)
                    .trimTransparentLogo()
                    .build()
            }
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.CenterStart,
            ) {
                AsyncImage(
                    model = logoRequest,
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterStart,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        else -> HeroTextTitle(title = title)
    }
}

@Composable
private fun HeroTextTitle(title: String) {
    val parts = remember(title) { splitDisplayTitle(title) }
    Column(
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = parts.first.uppercase(),
            style = heroDisplayHero,
            color = Color.White,
            textAlign = TextAlign.Start,
            maxLines = 2,
        )
        parts.second?.let { sub ->
            Text(
                text = sub.uppercase(),
                style = heroDisplayHero.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    lineHeight = 22.sp,
                    // tvOS `.tracking(1.5)` → 0.75sp at half scale.
                    letterSpacing = 0.75.sp,
                ),
                color = Color.White.copy(alpha = 0.95f),
                textAlign = TextAlign.Start,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun EpisodeHierarchyTitle(
    seriesTitle: String,
    episodeTitle: String,
    logoUrl: String?,
) {
    Column(
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (!logoUrl.isNullOrBlank()) {
            val logoContext = LocalContext.current
            val logoRequest = remember(logoUrl) {
                ImageRequest.Builder(logoContext)
                    .data(logoUrl)
                    .crossfade(false)
                    .trimTransparentLogo()
                    .build()
            }
            Box(
                modifier = Modifier
                    .width(420.dp)
                    .height(96.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                AsyncImage(
                    model = logoRequest,
                    contentDescription = seriesTitle,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterStart,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        } else {
            Text(
                text = seriesTitle.uppercase(),
                style = heroDisplayHero,
                color = Color.White,
                textAlign = TextAlign.Start,
                maxLines = 2,
            )
        }
        Text(
            text = episodeTitle,
            style = heroDisplayHero.copy(
                fontWeight = FontWeight.ExtraBold,
                // The episode hierarchy shares the compact Series hero with
                // its persistent actions. A slightly smaller two-line title
                // keeps long episode names readable without colliding with
                // Play or the selector below.
                fontSize = 20.sp,
                lineHeight = 22.sp,
            ),
            color = Color.White.copy(alpha = 0.94f),
            textAlign = TextAlign.Start,
            maxLines = 2,
        )
    }
}

@Composable
private fun MetadataRow(
    tokens: List<TvHeroFactToken>,
    sourceTokens: List<String>,
    ratingChip: String?,
    compactRating: Boolean = false,
) {
    // Like tvOS: the source tokens (type, genres) give way first, then
    // ratings from the end of the list, so the other facts and any playback
    // formats stay visible.
    TvFactsRow(
        tokens = tokens + sourceTokens.map { TvHeroFactToken.TextToken(it, givesWayFirst = true) },
        style = LocalTextStyle.current.merge(
            TextStyle(
                fontWeight = FontWeight.Medium,
                fontSize = 12.5.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.6.sp,
                color = Color.White.copy(alpha = 0.80f),
            ),
        ),
        dividerColor = Color.White.copy(alpha = 0.42f),
        ratingsDropFirst = true,
        leading = ratingChip?.takeIf { it.isNotBlank() }?.let { rating ->
            { RatingChip(text = rating, compact = compactRating) }
        },
    )
}

@Composable
private fun RatingChip(text: String, compact: Boolean) {
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = Modifier
            .border(
                width = 0.75.dp,
                color = SiloOnSurface.copy(alpha = 0.38f),
                shape = shape,
            )
            .padding(
                horizontal = if (compact) 6.dp else 8.dp,
                vertical = if (compact) 2.dp else 3.dp,
            ),
    ) {
        Text(
            text = text,
            fontWeight = FontWeight.Bold,
            fontSize = if (compact) 10.5.sp else 14.sp,
            lineHeight = if (compact) 12.sp else 16.sp,
            letterSpacing = if (compact) 0.5.sp else 0.7.sp,
            color = SiloOnSurface,
            maxLines = 1,
        )
    }
}

private fun splitDisplayTitle(raw: String): Pair<String, String?> {
    val separators = listOf(": ", " — ", " – ", " - ")
    for (sep in separators) {
        val idx = raw.indexOf(sep)
        if (idx > 0) {
            val head = raw.substring(0, idx).trim()
            val tail = raw.substring(idx + sep.length).trim()
            if (head.isNotEmpty() && tail.isNotEmpty()) return head to tail
        }
    }
    return raw to null
}

/**
 * Constant full-screen hero backdrop pinned behind a scrolling detail page so
 * the artwork stays stationary while the hero text, episodes, cast, and lower
 * sections move over it.
 */
@Composable
internal fun TvDetailFixedBackdrop(
    title: String,
    backdropUrl: String?,
    backdropThumbhash: String?,
    scrimAlphaProvider: () -> Float = { 0f },
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        TvDetailBackdropArtwork(
            title = title,
            backdropUrl = backdropUrl,
            backdropThumbhash = backdropThumbhash,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val alpha = scrimAlphaProvider()
                    if (alpha > 0.001f) {
                        drawRect(Color(0xFF0B0A09).copy(alpha = alpha))
                    }
                },
        )
    }
}

@Composable
private fun TvDetailBackdropArtwork(
    title: String,
    backdropUrl: String?,
    backdropThumbhash: String?,
    modifier: Modifier = Modifier,
) {
    if (!backdropUrl.isNullOrEmpty() || !backdropThumbhash.isNullOrEmpty()) {
        ThumbhashImage(
            url = backdropUrl,
            thumbhash = backdropThumbhash,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            holdPreviousImage = true,
            modifier = modifier
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.horizontalGradient(
                            0.00f to Color.Black.copy(alpha = 0.16f),
                            0.18f to Color.Black.copy(alpha = 0.40f),
                            0.42f to Color.Black.copy(alpha = 0.78f),
                            0.66f to Color.Black,
                            1.00f to Color.Black,
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.00f to Color.Black,
                            0.54f to Color.Black,
                            0.76f to Color.Black.copy(alpha = 0.72f),
                            0.94f to Color.Black.copy(alpha = 0.28f),
                            1.00f to Color.Black.copy(alpha = 0.14f),
                        ),
                        size = Size(size.width, size.height),
                        blendMode = BlendMode.DstIn,
                    )
                },
        )
    }
}

/** Pixel-locked first-fold hero geometry matching Obsidian Silk detail viewport on 960×540dp canvas. */
private const val HERO_HEIGHT_FRACTION = 374f / 540f
private const val ARTWORK_WIDTH_FRACTION = 1.00f
private const val ARTWORK_HEIGHT_FRACTION = 0.90f
private val HERO_TOP_INSET = org.siloserver.silo.tv.ui.components.TvPageBreadcrumbTopInset
private val HERO_CONTENT_MAX_WIDTH = 460.dp
private val EDITORIAL_SPACING = 6.dp
private val SERIES_METADATA_SLOT_HEIGHT = 18.dp
private val SERIES_EPISODE_SYNOPSIS_HEIGHT = 76.dp

/**
 * Condensed family for the hero display title. tvOS renders the title in SF
 * Pro `.width(.compressed)` at `.black`; Inter has no width axis, so this
 * uses Inter Tight Black — the official narrow Inter companion — keeping the
 * hero on-brand with the app's Inter type system. (The most condensed system
 * alternative is `DeviceFontFamilyName("sans-serif-condensed")` / Roboto
 * Condensed, which is narrower but off-brand.)
 */
private val heroCondensedFamily = FontFamily(
    Font(R.font.inter_tight_black, weight = FontWeight.Bold),
    Font(R.font.inter_tight_black, weight = FontWeight.ExtraBold),
    Font(R.font.inter_tight_black, weight = FontWeight.Black),
)

/**
 * Hero display title — primary line. Mirrors tvOS `TVHeroTitle` /
 * `TVEpisodeHierarchyTitle` (92pt `.black` `.width(.compressed)`) on Android
 * TV's half-scale layout canvas, via the condensed device family above. Kept
 * local so the shared home `heroDisplay` token stays unchanged.
 */
private val heroDisplayHero = TextStyle(
    fontFamily = heroCondensedFamily,
    fontWeight = FontWeight.Black,
    // tvOS uses 92pt in its 1920x1080 POINT canvas; Android TV is a 960x540 DP
    // canvas (≈half) → 46sp, trimmed to 42sp per design review (2026-07-11).
    fontSize = 42.sp,
    lineHeight = 46.sp,
    letterSpacing = 0.sp,
    textDirection = TextDirection.Content,
    textAlign = TextAlign.Left,
    // Apple shadows the hero title (black@0.55, r16, y4) for legibility on
    // bright backdrops. Inherited by the subtitle/episode `.copy()` variants.
    shadow = Shadow(color = Color.Black.copy(alpha = 0.55f), offset = Offset(0f, 4f), blurRadius = 16f),
)
