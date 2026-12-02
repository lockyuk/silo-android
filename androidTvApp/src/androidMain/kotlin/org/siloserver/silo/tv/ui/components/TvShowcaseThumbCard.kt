package org.siloserver.silo.tv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
import org.siloserver.silo.tv.ui.theme.FocusedContainer
import org.siloserver.silo.tv.ui.theme.OpsBorderIdle
import org.siloserver.silo.tv.ui.theme.SiloOnSurface
import org.siloserver.silo.tv.ui.theme.SiloPeachGlow
import org.siloserver.silo.tv.ui.theme.cardFocusedScale

/**
 * Obsidian Silk sticker-free 16:9 showcase thumbnail for Home's first-fold dock.
 * Pure artwork with a hairline champagne progress bar flush at the bottom edge
 * when in-progress, and a crisp 1-line title placed cleanly below the frame so
 * copy never collides with bright bottom-edge stills.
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
    val scale = cardFocusedScale(1.05f)
    val decodeSizePx = with(LocalDensity.current) { width.roundToPx() }

    Column(
        modifier = modifier.width(width),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
            Card(
                onClick = onClick,
                onLongClick = onLongClick ?: if (actions.isEmpty) null else { { menuExpanded = true } },
                interactionSource = interactionSource,
                shape = CardDefaults.shape(shape = shape),
                scale = CardDefaults.scale(focusedScale = scale),
                border = CardDefaults.border(
                    border = Border(
                        border = BorderStroke(1.dp, OpsBorderIdle),
                        shape = shape,
                    ),
                    focusedBorder = Border(
                        border = BorderStroke(CardOutline.width, FocusedContainer),
                        shape = shape,
                    ),
                ),
                glow = CardDefaults.glow(
                    focusedGlow = Glow(
                        elevationColor = SiloPeachGlow,
                        elevation = 14.dp,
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

                    if (progress != null && progress > 0f) {
                        WatchProgressBar(
                            fraction = progress,
                            height = 2.5.dp,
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

        Text(
            text = title,
            color = if (isFocused) SiloOnSurface else SiloOnSurface.copy(alpha = 0.74f),
            fontSize = 10.5.sp,
            lineHeight = 13.sp,
            fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
    }
}

val TvShowcaseThumbWidth: Dp = 156.dp
private val TvShowcaseThumbShape = RoundedCornerShape(10.dp)
