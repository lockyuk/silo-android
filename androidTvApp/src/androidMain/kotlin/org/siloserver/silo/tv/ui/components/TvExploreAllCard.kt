package org.siloserver.silo.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import org.siloserver.silo.common.ui.components.ThumbhashImage
import org.siloserver.silo.tv.ui.theme.OpsBorderIdle
import org.siloserver.silo.tv.ui.theme.OpsSurface
import org.siloserver.silo.tv.ui.theme.SiloOnPeach
import org.siloserver.silo.tv.ui.theme.SiloOnSurface
import org.siloserver.silo.tv.ui.theme.SiloOpsAlignedPlatformStyle
import org.siloserver.silo.tv.ui.theme.SiloOpsCardShape
import org.siloserver.silo.tv.ui.theme.SiloOpsCompactButtonShape
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.SiloPeachBright
import org.siloserver.silo.tv.ui.theme.siloCardDefaults
import org.siloserver.silo.tv.ui.theme.siloOpsCornerNotch

/**
 * Silo Ops Option 2 "See All" end-of-row card (Frosted Preview Mosaic).
 *
 * Uses up to 4 tiny low-res preview tiles (`160px`, RGB_565) behind a flat
 * `#0E141D` obsidian scrim (zero blur pass for Fire TV GPU speed), paired with
 * crisp `See All` typography and a single top-right 45° cut-corner Warm Peach
 * `+{N} more →` action badge.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun TvExploreAllCard(
    style: TvRowStyle,
    cardLayout: TvRowCardLayout,
    artworkAspectRatio: Float?,
    posterWidth: Dp,
    onClick: () -> Unit,
    previewUrls: List<String> = emptyList(),
    extraCount: Int = 0,
    cardModifier: Modifier = Modifier,
) {
    val wide = style == TvRowStyle.Backdrop ||
        cardLayout == TvRowCardLayout.ReferenceShelf ||
        cardLayout == TvRowCardLayout.ShowcaseThumb
    val width = when {
        cardLayout == TvRowCardLayout.ShowcaseThumb -> 158.dp
        wide -> tvEpisodeCardWidth()
        else -> posterWidth
    }
    val aspectRatio = if (wide) 16f / 9f else artworkAspectRatio ?: (2f / 3f)
    val shape = SiloOpsCardShape
    val focus = siloCardDefaults(shape = shape)
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val tiles = remember(previewUrls) { previewUrls.filter { it.isNotBlank() }.take(4) }

    Card(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = CardDefaults.shape(shape = shape),
        colors = CardDefaults.colors(
            containerColor = OpsSurface,
            focusedContainerColor = OpsSurface,
        ),
        scale = focus.scale,
        border = focus.border,
        glow = focus.glow,
        modifier = cardModifier
            .width(width)
            .aspectRatio(aspectRatio),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // 2x2 dimmed artwork mosaic hinting at additional titles inside the section
            if (tiles.isNotEmpty()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        MosaicCell(url = tiles.getOrNull(0), modifier = Modifier.weight(1f).fillMaxHeight())
                        MosaicCell(url = tiles.getOrNull(1) ?: tiles.getOrNull(0), modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        MosaicCell(url = tiles.getOrNull(2) ?: tiles.getOrNull(1) ?: tiles.getOrNull(0), modifier = Modifier.weight(1f).fillMaxHeight())
                        MosaicCell(url = tiles.getOrNull(3) ?: tiles.getOrNull(0), modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }

            // Flat dark smoked-glass scrim (zero blur pass for Fire Stick GPU speed)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(OpsSurface.copy(alpha = if (isFocused) 0.72f else 0.82f))
                    .border(
                        width = if (isFocused) 0.dp else 1.dp,
                        color = OpsBorderIdle.copy(alpha = 0.7f),
                        shape = shape,
                    ),
            )

            // Centered "See All" + single top-right cut-corner Warm Peach CTA badge
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "See All",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = if (cardLayout == TvRowCardLayout.ShowcaseThumb) 15.sp else 17.sp,
                        fontWeight = FontWeight.Bold,
                        platformStyle = SiloOpsAlignedPlatformStyle,
                    ),
                    color = SiloOnSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )

                val badgeBg = if (isFocused) SiloPeach else OpsSurface.copy(alpha = 0.92f)
                val badgeFg = if (isFocused) SiloOnPeach else SiloPeach
                val badgeBorder = if (isFocused) SiloPeachBright else SiloPeach.copy(alpha = 0.55f)
                val badgeText = if (extraCount > 0) "+$extraCount more" else "View all"

                Row(
                    modifier = Modifier
                        .clip(SiloOpsCompactButtonShape)
                        .background(badgeBg, SiloOpsCompactButtonShape)
                        .border(1.dp, badgeBorder, SiloOpsCompactButtonShape)
                        .siloOpsCornerNotch(visible = !isFocused, color = SiloPeach, notchSize = 5.dp)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            platformStyle = SiloOpsAlignedPlatformStyle,
                        ),
                        color = badgeFg,
                        maxLines = 1,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = badgeFg,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MosaicCell(url: String?, modifier: Modifier) {
    if (url.isNullOrBlank()) {
        Box(modifier = modifier.background(OpsSurface))
    } else {
        ThumbhashImage(
            url = url,
            thumbhash = null,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            decodeSizePx = 160,
            crossfadeMillis = 0,
            modifier = modifier,
        )
    }
}
