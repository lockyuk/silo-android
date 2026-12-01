package org.siloserver.silo.tv.ui.screens.detail

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import org.siloserver.silo.model.catalog.ItemExtra
import org.siloserver.silo.model.catalog.ItemVideo
import org.siloserver.silo.model.catalog.TrailerRailEntry
import org.siloserver.silo.model.catalog.trailerRailDurationLabel
import org.siloserver.silo.tv.ui.theme.DarkSurfaceElevated
import org.siloserver.silo.tv.ui.theme.SiloOnSurface
import org.siloserver.silo.tv.ui.theme.SiloSecondaryText
import org.siloserver.silo.tv.ui.theme.TvRailScrollBehavior
import org.siloserver.silo.tv.ui.theme.tvRailPinOnFocus
import androidx.compose.ui.res.stringResource
import org.siloserver.silo.common.R as CommonR
import org.siloserver.silo.common.i18n.text

@Composable
internal fun TvDetailTrailersSection(
    entries: List<TrailerRailEntry>,
    onSelectRemote: (ItemVideo) -> Unit,
    onSelectLocal: (ItemExtra) -> Unit,
    modifier: Modifier = Modifier,
    onDirectionUp: (() -> Boolean)? = null,
) {
    if (entries.isEmpty()) return

    val listState = rememberLazyListState()
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        TvDetailSectionHeader(
            title = stringResource(CommonR.string.detail_trailers),
            modifier = Modifier.padding(horizontal = TvDetailHorizontalInset),
        )
        TvRailScrollBehavior {
            LazyRow(
                state = listState,
                modifier = Modifier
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
                contentPadding = PaddingValues(
                    horizontal = TvDetailHorizontalInset,
                    vertical = 6.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                itemsIndexed(
                    items = entries,
                    key = { _, entry -> entry.key },
                    contentType = { _, entry -> if (entry is TrailerRailEntry.Remote) "remote-trailer" else "local-extra" },
                ) { index, entry ->
                    TvDetailTrailerCard(
                        entry = entry,
                        onClick = {
                            when (entry) {
                                is TrailerRailEntry.Remote -> onSelectRemote(entry.video)
                                is TrailerRailEntry.Local -> onSelectLocal(entry.extra)
                            }
                        },
                        modifier = Modifier.tvRailPinOnFocus(listState, index, TvDetailHorizontalInset),
                    )
                }
            }
        }
    }
}

@Composable
private fun TvDetailTrailerCard(
    entry: TrailerRailEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.04f else 1f,
        animationSpec = tween(160),
        label = "trailerCardScale",
    )
    val cardShape = RoundedCornerShape(10.dp)
    val secondary = remember(entry) { trailerSecondaryLine(entry) }

    Column(
        modifier = modifier
            .width(176.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        // Sticker-free 16:9 trailer frame with subtle centered play ring
        Box(
            modifier = Modifier
                .width(176.dp)
                .height(99.dp)
                .scale(scale)
                .clip(cardShape)
                .background(Color(0xFF181512))
                .border(
                    width = if (isFocused) 2.dp else 1.dp,
                    color = if (isFocused) Color(0xFFF6F1E7) else Color(0xFFF6F1E7).copy(alpha = 0.14f),
                    shape = cardShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            val thumbnailUrl = entry.thumbnailUrl
            if (thumbnailUrl != null) {
                AsyncImage(
                    model = thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Movie,
                    contentDescription = null,
                    tint = SiloSecondaryText,
                    modifier = Modifier.size(28.dp),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x380B0A09)),
            )
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (isFocused) Color(0xFFF6F1E7) else Color(0xC7141210))
                    .border(
                        width = 1.dp,
                        color = if (isFocused) Color(0xFFF6F1E7) else Color(0xFFF6F1E7).copy(alpha = 0.34f),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = if (isFocused) Color(0xFF14110E) else Color(0xFFF6F1E7),
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        // Caption cleanly BELOW the video frame (zero collision with YouTube artwork!)
        Text(
            text = entry.title.text(),
            color = if (isFocused) Color(0xFFF6F1E7) else Color(0xFFF5F2EC).copy(alpha = 0.90f),
            fontSize = 11.5.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (secondary != null) {
            Text(
                text = secondary,
                fontSize = 10.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFF5F2EC).copy(alpha = 0.48f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun trailerSecondaryLine(entry: TrailerRailEntry): String? = when (entry) {
    is TrailerRailEntry.Remote -> "YouTube"
    is TrailerRailEntry.Local -> trailerRailDurationLabel(entry)
}
