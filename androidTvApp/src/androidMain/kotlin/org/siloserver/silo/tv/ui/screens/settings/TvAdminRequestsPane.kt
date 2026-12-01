package org.siloserver.silo.tv.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import org.koin.compose.koinInject
import org.siloserver.silo.network.SiloJson
import org.siloserver.silo.network.apiv2.AdminRequestsV2Api
import org.siloserver.silo.tv.ui.theme.DarkSurface
import org.siloserver.silo.tv.ui.theme.DarkSurfaceElevated
import org.siloserver.silo.tv.ui.theme.FocusedContainer
import org.siloserver.silo.tv.ui.theme.FocusedContent
import org.siloserver.silo.tv.ui.theme.OpsBorderSubtle
import org.siloserver.silo.tv.ui.theme.OpsMuted
import org.siloserver.silo.tv.ui.theme.SiloOnSurface
import org.siloserver.silo.tv.ui.theme.SiloPeach

private enum class AdminRequestFilter(val label: String) {
    All("All"),
    Pending("Pending"),
    Failed("Failed"),
    Completed("Completed"),
}

private data class AdminRequestItemUi(
    val id: String,
    val title: String,
    val year: Int?,
    val mediaType: String,
    val status: String,
    val outcome: String,
    val state: String,
    val posterPath: String?,
    val requester: String,
    val integrationKind: String,
    val lastError: String,
    val outcomeReason: String,
    val createdAt: String,
) {
    val isPendingApproval: Boolean
        get() = status.contains("pending", ignoreCase = true) ||
            status.contains("awaiting", ignoreCase = true) ||
            state.equals("pending_approval", ignoreCase = true)

    val isFailed: Boolean
        get() = outcome.equals("failed", ignoreCase = true) ||
            status.contains("fail", ignoreCase = true)

    val isCompleted: Boolean
        get() = outcome.equals("completed", ignoreCase = true) ||
            status.contains("complete", ignoreCase = true) ||
            status.equals("available", ignoreCase = true)

    val isActive: Boolean
        get() = outcome.equals("active", ignoreCase = true) || isPendingApproval

    val isDownloadingOrActive: Boolean
        get() = isActive && !isPendingApproval && !isFailed && !isCompleted
}

private val AdminCardBg = DarkSurface.copy(alpha = 0.78f)
private val AdminCardFocusedBg = DarkSurfaceElevated.copy(alpha = 0.92f)
private val AdminPendingAmber = Color(0xFFE5D1B0)
private val AdminActiveBlue = Color(0xFF7DD3FC)
private val AdminErrorRed = Color(0xFFF87171)
private val AdminErrorSoftText = Color(0xFFFCA5A5)
private val AdminSuccessGreen = Color(0xFF4ADE80)
private val AdminApproveEmeraldInk = Color(0xFF15803D)

private enum class AdminActionTone { Primary, Destructive, Subtle }

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun TvAdminRequestsPane(
    firstFocusRequester: FocusRequester,
    adminRequestsApi: AdminRequestsV2Api = koinInject(),
) {
    val scope = rememberCoroutineScope()
    var requests by remember { mutableStateOf<List<AdminRequestItemUi>>(emptyList()) }
    var serverBaseUrl by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorBanner by remember { mutableStateOf<String?>(null) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var selectedFilter by remember { mutableStateOf(AdminRequestFilter.All) }
    var busyRequestIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    suspend fun loadRequests() {
        isLoading = true
        errorBanner = null
        try {
            serverBaseUrl = adminRequestsApi.activeServerUrl()
            val response = adminRequestsApi.listAdminRequests()
            if (response.ok) {
                requests = parseAdminRequestsJson(response.bodyText)
            } else {
                errorBanner = response.errorMessage
                    ?: "Server returned HTTP ${response.statusCode}"
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errorBanner = e.message ?: "Unable to load admin requests"
        } finally {
            isLoading = false
        }
    }

    fun performAction(item: AdminRequestItemUi, action: String) {
        if (item.id in busyRequestIds) return
        scope.launch {
            busyRequestIds = busyRequestIds + item.id
            statusBanner = null
            errorBanner = null
            try {
                val resp = adminRequestsApi.performAction(item.id, action)
                if (resp.ok) {
                    statusBanner = when (action) {
                        "approve" -> "Approved \"${item.title}\""
                        "decline" -> "Declined \"${item.title}\""
                        "retry" -> "Retrying \"${item.title}\""
                        "cancel" -> "Cancelled \"${item.title}\""
                        else -> "Updated \"${item.title}\""
                    }
                    loadRequests()
                } else {
                    errorBanner = resp.errorMessage
                        ?: "${action.uppercase()} failed (HTTP ${resp.statusCode})"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorBanner = e.message ?: "${action.uppercase()} failed"
            } finally {
                busyRequestIds = busyRequestIds - item.id
            }
        }
    }

    LaunchedEffect(Unit) {
        loadRequests()
    }

    val pendingCount = remember(requests) { requests.count { it.isPendingApproval } }
    val activeCount = remember(requests) { requests.count { it.isDownloadingOrActive } }
    val failedCount = remember(requests) { requests.count { it.isFailed } }
    val completedCount = remember(requests) { requests.count { it.isCompleted } }
    val filteredRequests = remember(requests, selectedFilter) {
        when (selectedFilter) {
            AdminRequestFilter.All -> requests
            AdminRequestFilter.Pending -> requests.filter { it.isPendingApproval }
            AdminRequestFilter.Failed -> requests.filter { it.isFailed }
            AdminRequestFilter.Completed -> requests.filter { it.isCompleted }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Calm inline stat counters + clean underline filter bar & subtle Refresh
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                AdminInlineStat("Pending", pendingCount, AdminPendingAmber)
                AdminInlineStat("Active", activeCount, AdminActiveBlue)
                AdminInlineStat("Failed", failedCount, AdminErrorRed)
                AdminInlineStat("Total", requests.size, dotColor = null)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    AdminRequestFilter.entries.forEachIndexed { index, filter ->
                        val count = when (filter) {
                            AdminRequestFilter.All -> requests.size
                            AdminRequestFilter.Pending -> pendingCount
                            AdminRequestFilter.Failed -> failedCount
                            AdminRequestFilter.Completed -> completedCount
                        }
                        AdminUnderlineFilterTab(
                            label = filter.label,
                            count = count,
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            modifier = if (index == 0) Modifier.focusRequester(firstFocusRequester) else Modifier,
                        )
                    }
                }
                AdminRefreshPill(
                    onClick = { scope.launch { loadRequests() } },
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(OpsBorderSubtle),
            )
        }

        if (!errorBanner.isNullOrBlank()) {
            val bannerShape = RoundedCornerShape(12.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(bannerShape)
                    .background(AdminErrorRed.copy(alpha = 0.12f))
                    .border(1.dp, AdminErrorRed.copy(alpha = 0.36f), bannerShape)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.size(6.dp).background(AdminErrorRed, CircleShape))
                Text(
                    text = errorBanner.orEmpty(),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = AdminErrorSoftText,
                )
            }
        }

        if (!statusBanner.isNullOrBlank()) {
            val bannerShape = RoundedCornerShape(12.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(bannerShape)
                    .background(DarkSurfaceElevated.copy(alpha = 0.90f))
                    .border(1.dp, SiloPeach.copy(alpha = 0.34f), bannerShape)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.size(6.dp).background(AdminSuccessGreen, CircleShape))
                Text(
                    text = statusBanner.orEmpty(),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = SiloOnSurface,
                )
            }
        }

        when {
            isLoading && requests.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Loading moderation queue…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OpsMuted,
                    )
                }
            }
            filteredRequests.isEmpty() -> {
                val emptyShape = RoundedCornerShape(14.dp)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(emptyShape)
                        .background(AdminCardBg)
                        .border(1.dp, OpsBorderSubtle, emptyShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (requests.isEmpty()) {
                            "No media requests in the queue."
                        } else {
                            "No ${selectedFilter.label.lowercase()} requests."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = OpsMuted,
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    items(filteredRequests, key = { it.id }) { item ->
                        AdminRequestModerationCard(
                            item = item,
                            posterUrl = resolveAdminPosterUrl(item.id, item.posterPath, serverBaseUrl),
                            busy = item.id in busyRequestIds,
                            onApprove = { performAction(item, "approve") },
                            onDecline = { performAction(item, "decline") },
                            onRetry = { performAction(item, "retry") },
                            onCancel = { performAction(item, "cancel") },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminInlineStat(
    label: String,
    count: Int,
    dotColor: Color?,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(dotColor, CircleShape),
            )
        }
        Text(
            text = count.toString(),
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (dotColor != null) SiloOnSurface else OpsMuted,
        )
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = OpsMuted.copy(alpha = if (dotColor != null) 0.85f else 0.65f),
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun AdminUnderlineFilterTab(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val pillShape = RoundedCornerShape(999.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            onClick = onClick,
            shape = ClickableSurfaceDefaults.shape(shape = pillShape),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                contentColor = if (selected) SiloOnSurface else OpsMuted.copy(alpha = 0.72f),
                focusedContainerColor = FocusedContainer,
                focusedContentColor = FocusedContent,
                pressedContainerColor = FocusedContainer,
                pressedContentColor = FocusedContent,
            ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
            border = ClickableSurfaceDefaults.border(
                border = Border(BorderStroke(0.dp, Color.Transparent), shape = pillShape),
                focusedBorder = Border(BorderStroke(0.dp, Color.Transparent), shape = pillShape),
            ),
            modifier = modifier.onFocusChanged { focused = it.hasFocus },
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = if (focused) 11.dp else 4.dp,
                    vertical = 6.dp,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = if (selected || focused) FontWeight.SemiBold else FontWeight.Medium,
                    color = when {
                        focused -> FocusedContent
                        selected -> SiloOnSurface
                        else -> OpsMuted.copy(alpha = 0.72f)
                    },
                    maxLines = 1,
                )
                Text(
                    text = count.toString(),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        focused -> FocusedContent.copy(alpha = 0.72f)
                        selected -> SiloPeach
                        else -> OpsMuted.copy(alpha = 0.55f)
                    },
                    maxLines = 1,
                )
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .width(if (selected && !focused) 28.dp else 0.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (selected && !focused) SiloPeach else Color.Transparent),
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun AdminRefreshPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(999.dp)
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = DarkSurface.copy(alpha = 0.80f),
            contentColor = OpsMuted,
            focusedContainerColor = FocusedContainer,
            focusedContentColor = FocusedContent,
            pressedContainerColor = FocusedContainer,
            pressedContentColor = FocusedContent,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, OpsBorderSubtle), shape = shape),
            focusedBorder = Border(BorderStroke(1.dp, FocusedContainer), shape = shape),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
        modifier = modifier
            .padding(bottom = 5.dp)
            .onFocusChanged { focused = it.hasFocus },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = null,
                tint = if (focused) FocusedContent else OpsMuted,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = "Refresh",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (focused) FocusedContent else OpsMuted,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun AdminActionPill(
    label: String,
    tone: AdminActionTone,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    emeraldIcon: Boolean = false,
    enabled: Boolean = true,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(999.dp)
    val idleContainer = when (tone) {
        AdminActionTone.Primary -> FocusedContainer
        AdminActionTone.Destructive -> AdminErrorRed.copy(alpha = 0.11f)
        AdminActionTone.Subtle -> Color.White.copy(alpha = 0.06f)
    }
    val idleContent = when (tone) {
        AdminActionTone.Primary -> FocusedContent
        AdminActionTone.Destructive -> AdminErrorSoftText
        AdminActionTone.Subtle -> SiloOnSurface.copy(alpha = 0.88f)
    }
    val idleBorder = when (tone) {
        AdminActionTone.Primary -> FocusedContainer
        AdminActionTone.Destructive -> AdminErrorRed.copy(alpha = 0.30f)
        AdminActionTone.Subtle -> OpsBorderSubtle
    }
    val focusedContainer = when (tone) {
        AdminActionTone.Destructive -> AdminErrorRed
        else -> FocusedContainer
    }
    val focusedContent = when (tone) {
        AdminActionTone.Destructive -> Color(0xFF1A0808)
        else -> FocusedContent
    }
    val focusedBorder = when (tone) {
        AdminActionTone.Primary -> SiloPeach
        AdminActionTone.Destructive -> AdminErrorRed
        AdminActionTone.Subtle -> FocusedContainer
    }

    Surface(
        onClick = { if (enabled) onClick() },
        enabled = enabled,
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = idleContainer,
            contentColor = idleContent,
            focusedContainerColor = focusedContainer,
            focusedContentColor = focusedContent,
            pressedContainerColor = focusedContainer,
            pressedContentColor = focusedContent,
            disabledContainerColor = DarkSurface.copy(alpha = 0.5f),
            disabledContentColor = OpsMuted.copy(alpha = 0.4f),
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, idleBorder), shape = shape),
            focusedBorder = Border(BorderStroke(1.5.dp, focusedBorder), shape = shape),
            pressedBorder = Border(BorderStroke(1.5.dp, focusedBorder), shape = shape),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.03f),
        modifier = modifier.onFocusChanged { focused = it.hasFocus },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = when {
                        !enabled -> OpsMuted.copy(alpha = 0.4f)
                        emeraldIcon && tone == AdminActionTone.Primary -> AdminApproveEmeraldInk
                        focused -> focusedContent
                        else -> idleContent
                    },
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = if (tone == AdminActionTone.Primary) FontWeight.Bold else FontWeight.SemiBold,
                color = when {
                    !enabled -> OpsMuted.copy(alpha = 0.4f)
                    focused -> focusedContent
                    else -> idleContent
                },
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun AdminRequestModerationCard(
    item: AdminRequestItemUi,
    posterUrl: String?,
    busy: Boolean,
    onApprove: () -> Unit,
    onDecline: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
) {
    var cardHasFocus by remember { mutableStateOf(false) }
    val statusColor = when {
        item.isPendingApproval -> AdminPendingAmber
        item.isFailed -> AdminErrorRed
        item.isCompleted -> AdminSuccessGreen
        item.isDownloadingOrActive -> AdminActiveBlue
        else -> OpsMuted
    }
    val statusText = when {
        item.isPendingApproval -> "Pending"
        item.isFailed -> "Failed"
        item.isCompleted -> "In Library"
        else -> (item.state.ifBlank { item.status.ifBlank { item.outcome } })
            .replace('_', ' ')
            .split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
    }

    val cardShape = RoundedCornerShape(14.dp)
    val posterShape = RoundedCornerShape(8.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { cardHasFocus = it.hasFocus }
            .clip(cardShape)
            .background(if (cardHasFocus) AdminCardFocusedBg else AdminCardBg)
            .border(
                width = 1.dp,
                color = if (cardHasFocus) SiloPeach.copy(alpha = 0.34f) else OpsBorderSubtle,
                shape = cardShape,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .width(50.dp)
                .height(74.dp)
                .clip(posterShape)
                .background(DarkSurfaceElevated)
                .border(1.dp, OpsBorderSubtle, posterShape),
            contentAlignment = Alignment.Center,
        ) {
            if (!posterUrl.isNullOrBlank()) {
                AsyncImage(
                    model = posterUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(
                    text = item.mediaType.take(3).uppercase(),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = OpsMuted.copy(alpha = 0.6f),
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = SiloOnSurface, fontWeight = FontWeight.SemiBold)) {
                            append(item.title)
                        }
                        if (item.year != null) {
                            withStyle(SpanStyle(color = OpsMuted.copy(alpha = 0.65f), fontWeight = FontWeight.Normal)) {
                                append(" (${item.year})")
                            }
                        }
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp, lineHeight = 19.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(statusColor, CircleShape),
                    )
                    Text(
                        text = statusText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor,
                        maxLines = 1,
                    )
                }
            }

            val metaParts = buildList {
                if (item.mediaType.isNotBlank()) {
                    add(item.mediaType.replaceFirstChar { it.uppercase() })
                }
                if (item.requester.isNotBlank()) add("Requested by ${item.requester}")
                if (item.integrationKind.isNotBlank()) {
                    add(item.integrationKind.replaceFirstChar { it.uppercase() })
                }
            }
            if (metaParts.isNotEmpty()) {
                Text(
                    text = metaParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    color = OpsMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (item.lastError.isNotBlank()) {
                Text(
                    text = "Error: ${item.lastError}",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 15.sp),
                    color = AdminErrorSoftText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            } else if (item.outcomeReason.isNotBlank()) {
                Text(
                    text = item.outcomeReason,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 15.sp),
                    color = OpsMuted.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Right-aligned Obsidian Silk moderation actions
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            if (item.isPendingApproval) {
                AdminActionPill(
                    label = if (busy) "Working…" else "Approve",
                    tone = AdminActionTone.Primary,
                    icon = Icons.Filled.Check,
                    emeraldIcon = true,
                    enabled = !busy,
                    onClick = onApprove,
                )
            }
            if (item.isFailed) {
                AdminActionPill(
                    label = if (busy) "Working…" else "Retry",
                    tone = AdminActionTone.Primary,
                    icon = Icons.Filled.Refresh,
                    enabled = !busy,
                    onClick = onRetry,
                )
            }
            if (item.isPendingApproval || item.isFailed) {
                AdminActionPill(
                    label = "Decline",
                    tone = AdminActionTone.Destructive,
                    icon = Icons.Filled.Close,
                    enabled = !busy,
                    onClick = onDecline,
                )
            } else if (item.isActive) {
                AdminActionPill(
                    label = "Cancel",
                    tone = AdminActionTone.Subtle,
                    enabled = !busy,
                    onClick = onCancel,
                )
            }
        }
    }
}

private fun resolveAdminPosterUrl(
    requestId: String,
    posterPath: String?,
    serverBaseUrl: String?,
): String? {
    val clean = posterPath?.trim()?.takeIf { it.isNotEmpty() }
    if (clean != null) {
        if (clean.startsWith("http://") || clean.startsWith("https://")) return clean
        if (clean.startsWith("/")) return "https://image.tmdb.org/t/p/w342$clean"
    }
    val base = serverBaseUrl?.takeIf { it.isNotBlank() } ?: return null
    return "$base/api/v2/admin/requests/$requestId/poster"
}

private fun parseAdminRequestsJson(raw: String): List<AdminRequestItemUi> {
    if (raw.isBlank()) return emptyList()
    val root = runCatching { SiloJson.parseToJsonElement(raw) }.getOrNull() ?: return emptyList()
    val array: JsonArray = when (root) {
        is JsonArray -> root
        is JsonObject -> (root["items"] as? JsonArray)
            ?: (root["requests"] as? JsonArray)
            ?: (root["data"] as? JsonArray)
            ?: return emptyList()
        else -> return emptyList()
    }
    return array.mapNotNull { element ->
        val obj = element as? JsonObject ?: return@mapNotNull null
        val id = obj.str("id") ?: return@mapNotNull null
        AdminRequestItemUi(
            id = id,
            title = obj.str("title") ?: "Untitled Request",
            year = (obj["year"] as? JsonPrimitive)?.intOrNull,
            mediaType = obj.str("media_type") ?: "",
            status = obj.str("status") ?: "",
            outcome = obj.str("outcome") ?: "",
            state = obj.str("state") ?: "",
            posterPath = obj.str("poster_path"),
            requester = obj.str("requested_by_username")
                ?: obj.str("requested_by_profile_name")
                ?: obj.str("requested_by_user_id")
                ?: obj.str("requested_by_profile_id")
                ?: "",
            integrationKind = obj.str("integration_kind") ?: "",
            lastError = obj.str("last_error") ?: "",
            outcomeReason = obj.str("outcome_reason") ?: "",
            createdAt = obj.str("created_at") ?: "",
        )
    }
}

private fun JsonObject.str(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
