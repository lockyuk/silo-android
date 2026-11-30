package org.siloserver.silo.tv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Glow
import androidx.tv.material3.Text
import org.siloserver.silo.common.ui.components.DefaultArtworkKind
import org.siloserver.silo.common.ui.components.SpoilerImage
import org.siloserver.silo.common.ui.components.WatchProgressBar
import org.siloserver.silo.model.catalog.MediaItemUserState
import org.siloserver.silo.tv.ui.theme.CardOutline
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.SiloPeachGlow
import org.siloserver.silo.tv.ui.theme.cardFocusedScale

/**
 * Sleek borderless 16:9 showcase thumbnail for Home's first-fold dock.
 * Pure cinema artwork with a warm-peach progress bar along the bottom edge and
 * a crisp warm-peach focus outline — zero stacked codec badges or captions.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvShowcaseThumbCard(
    title: String,
    imageUrl: String?,
    imageThumbhash: String?,
    onClick: () -> Unit,
    hideArtwork: Boolean = false,
    mediaType: String? = null,
    progress: Float? = null,
    width: Dp = TvShowcaseThumbWidth,
    focusRequester: FocusRequester? = null,
    cardModifier: Modifier = Modifier,
    userState: MediaItemUserState? = null,
    actions: TvMediaCardActions = TvMediaCardActions(),
    contentKey: Any? = null,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    var menuExpanded by remember(contentKey) { mutableStateOf(false) }

    val shape = TvShowcaseThumbShape
    val scale = cardFocusedScale(1.06f)
    val decodeSizePx = with(LocalDensity.current) { width.roundToPx() }

    Box(modifier = modifier.width(width).aspectRatio(16f / 9f)) {
        Card(
            onClick = onClick,
            onLongClick = onLongClick ?: if (actions.isEmpty) null else { { menuExpanded = true } },
            interactionSource = interactionSource,
            shape = CardDefaults.shape(shape = shape),
            scale = CardDefaults.scale(focusedScale = scale),
            border = CardDefaults.border(
                border = Border(
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    shape = shape,
                ),
                focusedBorder = Border(
                    border = BorderStroke(CardOutline.width, SiloPeach),
                    shape = shape,
                ),
            ),
            glow = CardDefaults.glow(
                focusedGlow = Glow(
                    elevationColor = SiloPeachGlow,
                    elevation = 16.dp,
                ),
            ),
            modifier = cardModifier
                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                .fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                SpoilerImage(
                    hidden = hideArtwork,
                    url = imageUrl,
                    thumbhash = imageThumbhash,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    decodeSizePx = decodeSizePx,
                    modifier = Modifier.fillMaxSize(),
                    defaultArtwork = DefaultArtworkKind.forItemType(mediaType),
                )

                // Bottom scrim + overlaid title matching `.lcard` in the mockup
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (isFocused) TvShowcaseThumbScrimFocused else TvShowcaseThumbScrimRest),
                )

                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(
                            start = 8.dp,
                            end = 8.dp,
                            bottom = if (progress != null && progress > 0f) 11.dp else 6.dp,
                        ),
                )

                if (progress != null && progress > 0f) {
                    WatchProgressBar(
                        fraction = progress,
                        height = 3.dp,
                    )
                }
            }
        }

        TvMediaCardContextMenu(
            expanded = menuExpanded,
            onDismiss = { menuExpanded = false },
            actions = actions,
            isPlayed = userState?.played == true,
            isFavorite = userState?.isFavorite == true,
            isInWatchlist = userState?.inWatchlist == true,
        )
    }
}

val TvShowcaseThumbWidth: Dp = 156.dp
private val TvShowcaseThumbShape = RoundedCornerShape(10.dp)
private val TvShowcaseThumbScrimFocused = Brush.verticalGradient(
    0.00f to Color.Transparent,
    0.45f to Color.Transparent,
    1.00f to Color.Black.copy(alpha = 0.76f),
)
private val TvShowcaseThumbScrimRest = Brush.verticalGradient(
    0.00f to Color.Transparent,
    0.45f to Color.Transparent,
    1.00f to Color.Black.copy(alpha = 0.84f),
)
