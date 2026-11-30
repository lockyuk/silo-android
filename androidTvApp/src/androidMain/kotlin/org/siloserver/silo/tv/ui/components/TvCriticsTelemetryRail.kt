package org.siloserver.silo.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import kotlin.math.roundToInt
import org.siloserver.silo.model.catalog.DisplayRating
import org.siloserver.silo.tv.ui.theme.SiloPeach

private val TelemetryHairlineColor = Color.White.copy(alpha = 0.14f)
private val TelemetryUnlitPipColor = Color.White.copy(alpha = 0.14f)
private val CapsuleSurfaceColor = Color(0xB30E141D)
private val CapsuleBorderColor = Color.White.copy(alpha = 0.11f)
private val CapsuleDividerColor = Color.White.copy(alpha = 0.12f)
private val CapsuleLabelColor = Color(0xFF8D9AB0)
private val TelemetryPipShape = RoundedCornerShape(99.dp)
private val TelemetryTextShadow = Shadow(
    color = Color.Black.copy(alpha = 0.72f),
    offset = Offset(0f, 1.5f),
    blurRadius = 8f,
)
private val TelemetryScoreStyle = TextStyle(
    fontWeight = FontWeight.ExtraBold,
    fontSize = 12.5.sp,
    lineHeight = 14.sp,
    fontFeatureSettings = "tnum",
    color = Color.White,
    shadow = TelemetryTextShadow,
)
private val TelemetrySourceStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.SemiBold,
    fontSize = 7.5.sp,
    lineHeight = 9.sp,
    letterSpacing = 1.1.sp,
    color = CapsuleLabelColor,
    shadow = TelemetryTextShadow,
)

private data class TelemetryRowModel(
    val display: String,
    val shortTag: String,
    val scoreFraction: Float,
)

/**
 * Cohesive obsidian smoked-glass reviews capsule placed directly underneath the
 * metadata line on Movie, Series, Box Set, and non-library Detail pages.
 * Renders every server-supplied [DisplayRating] with muted monospace source
 * labels, crisp white tabular scores, hairline dividers, and warm-peach micro
 * progress bars. Non-focusable so it never adds a D-pad stop.
 */
@Composable
internal fun TvInlineReviewsCapsule(
    ratings: List<DisplayRating>,
    modifier: Modifier = Modifier,
    maxItems: Int = 5,
) {
    if (ratings.isEmpty()) return
    val rows = remember(ratings, maxItems) {
        ratings.take(maxItems).map { rating ->
            val pct = telemetryScorePercent(rating) ?: 80.0
            TelemetryRowModel(
                display = rating.display,
                shortTag = telemetryShortTag(rating),
                scoreFraction = (pct / 100.0).toFloat().coerceIn(0.10f, 1.0f),
            )
        }
    }
    val capsuleShape = org.siloserver.silo.tv.ui.theme.SiloOpsCompactButtonShape
    Row(
        modifier = modifier
            .height(26.dp)
            .clip(capsuleShape)
            .background(CapsuleSurfaceColor)
            .border(1.dp, CapsuleBorderColor, capsuleShape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        rows.forEachIndexed { index, row ->
            if (index > 0) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(12.dp)
                        .background(CapsuleDividerColor),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = row.shortTag,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 8.sp,
                    lineHeight = 10.sp,
                    letterSpacing = 1.1.sp,
                    color = CapsuleLabelColor,
                    maxLines = 1,
                )
                Text(
                    text = row.display,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.5.sp,
                    lineHeight = 13.sp,
                    color = Color.White,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                )
                Box(
                    modifier = Modifier
                        .width(20.dp)
                        .height(2.5.dp)
                        .clip(TelemetryPipShape)
                        .background(TelemetryUnlitPipColor),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(row.scoreFraction)
                            .clip(TelemetryPipShape)
                            .background(SiloPeach),
                    )
                }
            }
        }
    }
}

/**
 * Right-edge Critics Telemetry rail used on Home / Requests spotlight views,
 * unified onto the obsidian + warm-peach palette (single warm-peach micro-bars
 * paired with crisp tabular scores and tracked source tags).
 */
@Composable
internal fun TvCriticsTelemetryRail(
    ratings: List<DisplayRating>,
    modifier: Modifier = Modifier,
    maxItems: Int = 5,
) {
    if (ratings.isEmpty()) return
    val rows = remember(ratings, maxItems) {
        ratings.take(maxItems).map { rating ->
            val pct = telemetryScorePercent(rating) ?: 80.0
            TelemetryRowModel(
                display = rating.display,
                shortTag = telemetryShortTag(rating),
                scoreFraction = (pct / 100.0).toFloat().coerceIn(0.10f, 1.0f),
            )
        }
    }
    Column(
        modifier = modifier
            .drawBehind {
                drawLine(
                    color = TelemetryHairlineColor,
                    start = Offset(size.width, 0f),
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            .padding(end = 11.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        rows.forEach { row ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(2.5.dp)
                        .clip(TelemetryPipShape)
                        .background(TelemetryUnlitPipColor),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(row.scoreFraction)
                            .clip(TelemetryPipShape)
                            .background(SiloPeach),
                    )
                }
                Column(
                    modifier = Modifier.widthIn(min = 38.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = row.display,
                        style = TelemetryScoreStyle,
                        maxLines = 1,
                    )
                    Text(
                        text = row.shortTag,
                        style = TelemetrySourceStyle,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun telemetryShortTag(rating: DisplayRating): String {
    val key = rating.source.trim().lowercase()
    return when {
        key == "imdb" -> "IMDB"
        key == "tvdb" -> "TVDB"
        key == "tmdb" -> "TMDB"
        key == "rt_critic" || key == "rotten_tomatoes" -> "RT"
        key == "rt_audience" -> "RT AUD"
        key == "metacritic" -> "MC"
        key == "trakt" -> "TRAKT"
        key == "letterboxd" -> "LBXD"
        key == "myanimelist" || key == "mal" -> "MAL"
        key == "anilist" -> "ANILIST"
        else -> rating.name.trim().uppercase().take(8)
    }
}

private fun telemetryScorePercent(rating: DisplayRating): Double? {
    rating.score?.takeIf { it.isFinite() && it > 0.0 }?.let { return it.coerceIn(0.0, 100.0) }
    val raw = rating.display.trim()
    if (raw.endsWith("%")) {
        return raw.dropLast(1).trim().toDoubleOrNull()?.coerceIn(0.0, 100.0)
    }
    if ("/" in raw) {
        val parts = raw.split("/")
        val num = parts.getOrNull(0)?.trim()?.toDoubleOrNull()
        val den = parts.getOrNull(1)?.trim()?.toDoubleOrNull()
        if (num != null && den != null && den > 0.0) {
            return ((num / den) * 100.0).coerceIn(0.0, 100.0)
        }
    }
    val plain = raw.toDoubleOrNull() ?: return null
    return when {
        plain <= 0.0 -> null
        plain <= 5.0 && "letterboxd" in rating.source.lowercase() -> (plain * 20.0).coerceIn(0.0, 100.0)
        plain <= 10.0 -> (plain * 10.0).coerceIn(0.0, 100.0)
        else -> plain.coerceIn(0.0, 100.0)
    }
}
