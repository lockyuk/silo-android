package org.siloserver.silo.tv.ui.screens.notifications

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.siloserver.silo.common.R as CommonR
import org.siloserver.silo.common.i18n.text
import org.siloserver.silo.common.ui.components.ThumbhashImage
import org.siloserver.silo.repository.NotificationsRepository
import org.siloserver.silo.tv.ui.components.TvHeroActionPill
import org.siloserver.silo.tv.ui.components.TvLoadingScreen
import org.siloserver.silo.tv.ui.components.TvPageBreadcrumb
import org.siloserver.silo.tv.ui.components.TvPageBreadcrumbTopInset
import org.siloserver.silo.tv.ui.components.TvPillVariant
import org.siloserver.silo.tv.ui.focus.TvContentInitialFocusMaxAttempts
import org.siloserver.silo.tv.ui.focus.TvFrameRelocationMaxAttempts
import org.siloserver.silo.tv.ui.focus.requestFocusUntilObserved
import org.siloserver.silo.tv.ui.theme.DarkBackground
import org.siloserver.silo.tv.ui.theme.DarkSurface
import org.siloserver.silo.tv.ui.theme.FocusedContainer
import org.siloserver.silo.tv.ui.theme.FocusedContent
import org.siloserver.silo.tv.ui.theme.OpsBorderSubtle
import org.siloserver.silo.tv.ui.theme.OpsSurface
import org.siloserver.silo.tv.ui.theme.SiloOnSurface
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.SiloSecondaryText
import org.siloserver.silo.tv.ui.theme.Spacing
import org.siloserver.silo.tv.ui.theme.TvSkyline
import java.time.Instant
import java.util.Locale

private val InboxBg = DarkBackground
private val InboxGlassPanel = OpsSurface
private val InboxGlassBorder = OpsBorderSubtle
private val InboxMutedMono = SiloSecondaryText
private val InboxDimMono = SiloSecondaryText.copy(alpha = 0.72f)
private val InboxActiveInk: Color get() = FocusedContent
private val InboxFocusBarShape = RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp)

private enum class InboxFilterTab(val label: String) {
    All("All"),
    Unread("Unread"),
    Releases("Releases"),
    Requests("Requests"),
}

/**
 * TV Notifications Inbox — split Master-Detail smoked-glass Activity Center
 * matching the HTML mockup (`index.html`):
 * - Canonical breadcrumb (`NOTIFICATIONS · ACTIVITY CENTER`) + `Inbox` title
 * - Segmented filter pills (`All`, `Unread`) + `Mark all read` pill
 * - Left smoked-glass feed (focused rows invert to warm peach + dark ink)
 * - Right smoked-glass live preview card with poster artwork + `Open` / `Mark Read` actions
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvInboxScreen(
    onOpenItemDetail: (contentId: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    repository: NotificationsRepository = koinInject(),
) {
    val scope = rememberCoroutineScope()
    val rows by repository.rows.collectAsState()
    val unreadCount by repository.unreadCount.collectAsState()
    val nextCursor by repository.nextCursor.collectAsState()
    val error by repository.error.collectAsState()

    var isRefreshing by remember { mutableStateOf(false) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf(InboxFilterTab.All) }

    LaunchedEffect(Unit) {
        isRefreshing = true
        repository.refresh()
        isRefreshing = false
    }

    val listState = rememberLazyListState()
    val shouldLoadMore by remember {
        derivedStateOf {
            val layout = listState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: -1
            val total = layout.totalItemsCount
            total > 0 && lastVisible >= total - 4
        }
    }

    LaunchedEffect(shouldLoadMore, nextCursor) {
        val cursor = nextCursor
        if (shouldLoadMore && cursor != null && !isLoadingMore) {
            isLoadingMore = true
            try {
                repository.loadMore(cursor)
            } finally {
                isLoadingMore = false
            }
        }
    }

    val now = remember(rows) { Instant.now() }
    val allCards = remember(rows, now) { rows.map { tvInboxCardModel(it, now) } }
    val cards = remember(allCards, activeFilter) {
        when (activeFilter) {
            InboxFilterTab.All -> allCards
            InboxFilterTab.Unread -> allCards.filter { it.isUnread }
            InboxFilterTab.Releases -> allCards.filter { it.isRelease }
            InboxFilterTab.Requests -> allCards.filter { it.isRequest }
        }
    }
    val hasUnread = unreadCount > 0

    var selectedCardId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(cards) {
        if (selectedCardId == null || cards.none { it.id == selectedCardId }) {
            selectedCardId = cards.firstOrNull()?.id
        }
    }
    val selectedCard = cards.firstOrNull { it.id == selectedCardId } ?: cards.firstOrNull()

    val firstRowFocusRequester = remember { FocusRequester() }
    var initialFocusRequested by remember { mutableStateOf(false) }
    var pendingMarkAllRefocus by remember { mutableStateOf(false) }
    var firstRowHasFocus by remember { mutableStateOf(false) }

    LaunchedEffect(cards.isNotEmpty(), hasUnread) {
        if (cards.isNotEmpty() && !initialFocusRequested) {
            initialFocusRequested = true
            requestFocusUntilObserved(
                maxAttempts = TvContentInitialFocusMaxAttempts,
                awaitAttempt = { withFrameNanos { } },
                requestFocus = firstRowFocusRequester::requestFocus,
                isFocused = { firstRowHasFocus },
            )
        }
        if (pendingMarkAllRefocus && !hasUnread && cards.isNotEmpty()) {
            pendingMarkAllRefocus = false
            requestFocusUntilObserved(
                maxAttempts = TvFrameRelocationMaxAttempts,
                awaitAttempt = { withFrameNanos { } },
                requestFocus = firstRowFocusRequester::requestFocus,
                isFocused = { firstRowHasFocus },
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(InboxBg)
            .onFocusChanged { firstRowHasFocus = it.hasFocus },
    ) {
        // Subtle ambient glow behind preview panel
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            SiloPeach.copy(alpha = 0.14f),
                            Color.Transparent,
                        ),
                        radius = 700f,
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = TvSkyline.safeAreaX,
                    end = Spacing.safeArea,
                    top = TvPageBreadcrumbTopInset,
                    bottom = 24.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TvPageBreadcrumb(text = "NOTIFICATIONS  ·  ACTIVITY CENTER")

            // Header bar: Inbox title + segmented filter track + Mark all read pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(CommonR.string.notifications_inbox_tvTitle),
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 26.sp,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.focusGroup(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        InboxFilterTab.entries.forEach { tab ->
                            val isSelected = activeFilter == tab
                            val label = if (tab == InboxFilterTab.Unread && unreadCount > 0) {
                                "${tab.label} ($unreadCount)"
                            } else {
                                tab.label
                            }
                            InboxFilterPill(
                                label = label,
                                selected = isSelected,
                                onClick = { activeFilter = tab },
                            )
                        }
                    }

                    TvHeroActionPill(
                        label = stringResource(CommonR.string.notifications_inbox_markAllRead),
                        icon = Icons.Rounded.DoneAll,
                        variant = TvPillVariant.Hollow,
                        heightOverride = 32.dp,
                        horizontalPaddingOverride = 12.dp,
                        iconSizeOverride = 15.dp,
                        iconLabelSpacingOverride = 5.dp,
                        onClick = {
                            if (hasUnread) {
                                pendingMarkAllRefocus = true
                                scope.launch { repository.markAllRead() }
                            }
                        },
                    )
                }
            }

            if (error != null) {
                Card(onClick = { scope.launch { repository.refresh() } }) {
                    Text(
                        stringResource(CommonR.string.notifications_inbox_errorRetry, error?.text?.text().orEmpty()),
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }

            when {
                isRefreshing && allCards.isEmpty() -> TvLoadingScreen()
                cards.isEmpty() && error == null -> InboxEmptyState()
                cards.isEmpty() -> Unit
                else -> {
                    val panelShape = RoundedCornerShape(22.dp)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        // Left smoked-glass notification feed
                        Box(
                            modifier = Modifier
                                .weight(1.05f)
                                .fillMaxHeight()
                                .clip(panelShape)
                                .background(InboxGlassPanel)
                                .border(1.dp, InboxGlassBorder, panelShape),
                        ) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .focusGroup(),
                                contentPadding = PaddingValues(vertical = 8.dp),
                            ) {
                                itemsIndexed(cards, key = { _, card -> card.id }) { index, card ->
                                    TvInboxFeedRow(
                                        card = card,
                                        isSelected = card.id == selectedCard?.id,
                                        focusRequester = firstRowFocusRequester.takeIf { index == 0 },
                                        onFocused = { selectedCardId = card.id },
                                        onClick = {
                                            scope.launch { repository.markRead(card.id) }
                                            card.targetContentId?.let(onOpenItemDetail)
                                        },
                                    )
                                }
                            }
                        }

                        // Right smoked-glass live preview card
                        selectedCard?.let { preview ->
                            TvInboxPreviewPane(
                                card = preview,
                                onOpen = {
                                    scope.launch { repository.markRead(preview.id) }
                                    preview.targetContentId?.let(onOpenItemDetail)
                                },
                                onMarkRead = {
                                    scope.launch { repository.markRead(preview.id) }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun InboxFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = org.siloserver.silo.tv.ui.theme.SiloOpsCompactButtonShape
    val fg = when {
        isFocused -> FocusedContent
        selected -> SiloOnSurface
        else -> SiloSecondaryText
    }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = fg,
            focusedContainerColor = FocusedContainer,
            focusedContentColor = FocusedContent,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(border = BorderStroke(0.dp, Color.Transparent), shape = shape),
            focusedBorder = Border(border = BorderStroke(1.dp, FocusedContainer), shape = shape),
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected || isFocused) FontWeight.Bold else FontWeight.Medium,
                color = fg,
                maxLines = 1,
            )
            Box(
                modifier = Modifier
                    .height(2.dp)
                    .width(if (selected && !isFocused) 22.dp else 0.dp)
                    .background(SiloPeach),
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvInboxFeedRow(
    card: TvInboxCardModel,
    isSelected: Boolean,
    focusRequester: FocusRequester?,
    onFocused: () -> Unit,
    onClick: () -> Unit,
) {
    val resources = LocalResources.current
    val title = card.title.resolve(resources)
    val subtitle = card.subtitle?.resolve(resources)
    val relativeTime = card.relativeTime?.resolve(resources).orEmpty()
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    LaunchedEffect(isFocused) { if (isFocused) onFocused() }

    val fg = if (isFocused) FocusedContent else SiloOnSurface
    val subFg = if (isFocused) FocusedContent.copy(alpha = 0.72f) else InboxDimMono
    val dotColor = when {
        isFocused -> FocusedContent
        card.isUnread -> SiloPeach
        else -> SiloOnSurface.copy(alpha = 0.22f)
    }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(RectangleShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (isSelected) SiloPeach.copy(alpha = 0.12f) else Color.Transparent,
            contentColor = SiloOnSurface,
            focusedContainerColor = FocusedContainer,
            focusedContentColor = FocusedContent,
            pressedContainerColor = FocusedContainer,
            pressedContentColor = FocusedContent,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            border = Border(border = BorderStroke(0.dp, Color.Transparent), shape = RectangleShape),
            focusedBorder = Border(border = BorderStroke(0.dp, Color.Transparent), shape = RectangleShape),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = if (isSelected && !isFocused) 0.dp else 18.dp, end = 18.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (isSelected && !isFocused) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(34.dp)
                            .background(SiloPeach, InboxFocusBarShape),
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                }
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = card.categoryLabel,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        letterSpacing = 0.9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isFocused) InboxActiveInk.copy(alpha = 0.72f) else SiloPeach,
                        maxLines = 1,
                    )
                    Text(
                        text = title,
                        color = fg,
                        fontWeight = if (card.isUnread || isFocused) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    subtitle?.takeIf { it.isNotBlank() }?.let { sub ->
                        Text(
                            text = sub,
                            color = subFg,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (relativeTime.isNotBlank()) {
                    Text(
                        text = relativeTime,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.5.sp,
                        color = subFg,
                        maxLines = 1,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.06f)),
            )
        }
    }
}

@Composable
private fun TvInboxPreviewPane(
    card: TvInboxCardModel,
    onOpen: () -> Unit,
    onMarkRead: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val title = card.title.resolve(resources)
    val subtitle = card.subtitle?.resolve(resources).orEmpty()
    val relativeTime = card.relativeTime?.resolve(resources).orEmpty()
    val shape = RoundedCornerShape(22.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .background(InboxGlassPanel)
            .border(1.dp, InboxGlassBorder, shape),
    ) {
        if (card.isRich && !card.posterUrl.isNullOrBlank()) {
            ThumbhashImage(
                url = card.posterUrl,
                thumbhash = card.posterThumbhash,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.24f),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to DarkSurface.copy(alpha = 0.80f),
                            1.0f to DarkBackground.copy(alpha = 0.96f),
                        ),
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val eyebrow = buildList {
                add(if (card.isUnread) "UNREAD" else "NOTIFICATION")
                if (relativeTime.isNotBlank()) add(relativeTime.uppercase(Locale.US))
            }.joinToString("  ·  ")
            Text(
                text = eyebrow,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.5.sp,
                letterSpacing = 1.4.sp,
                fontWeight = FontWeight.Bold,
                color = SiloPeach,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top,
            ) {
                if (card.isRich && !card.posterUrl.isNullOrBlank()) {
                    ThumbhashImage(
                        url = card.posterUrl,
                        thumbhash = card.posterThumbhash,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(72.dp)
                            .height(108.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp,
                        lineHeight = 26.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            color = Color(0xFFD3DBEA),
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (card.targetContentId != null) {
                    val openLabel = when {
                        card.isRelease -> "Watch / Open"
                        card.isRequest -> "View Request Status →"
                        else -> "Open Details"
                    }
                    TvHeroActionPill(
                        label = openLabel,
                        icon = Icons.Rounded.PlayArrow,
                        variant = TvPillVariant.Filled,
                        heightOverride = 34.dp,
                        horizontalPaddingOverride = 16.dp,
                        iconSizeOverride = 16.dp,
                        onClick = onOpen,
                    )
                }
                TvHeroActionPill(
                    label = if (card.isUnread) "Mark Read" else "Dismiss",
                    variant = TvPillVariant.Hollow,
                    heightOverride = 34.dp,
                    horizontalPaddingOverride = 15.dp,
                    onClick = onMarkRead,
                )
            }
        }
    }
}

@Composable
private fun InboxEmptyState() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.NotificationsNone,
                contentDescription = null,
                tint = InboxMutedMono,
                modifier = Modifier.size(30.dp),
            )
            Text(
                text = stringResource(CommonR.string.notifications_inbox_emptyTitle),
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
            )
            Text(
                text = stringResource(CommonR.string.notifications_inbox_emptyBody),
                style = MaterialTheme.typography.bodyLarge,
                color = InboxDimMono,
            )
        }
    }
}
