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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import org.siloserver.silo.tv.ui.theme.FocusedContainer
import org.siloserver.silo.tv.ui.theme.FocusedContent
import org.siloserver.silo.tv.ui.theme.OpsBorderIdle
import org.siloserver.silo.tv.ui.theme.OpsSurface
import org.siloserver.silo.tv.ui.theme.SiloOpsButtonShape
import org.siloserver.silo.tv.ui.theme.SiloOpsCompactButtonShape
import org.siloserver.silo.tv.ui.theme.SiloOpsPanelShape
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.siloOpsCornerNotch

private enum class AdminRequestFilter(val label: String) {
    All("ALL"),
    Pending("PENDING"),
    Failed("FAILED"),
    Completed("COMPLETED"),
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
}

private val AdminCardBg = Color(0xFF161A24).copy(alpha = 0.64f)
private val AdminPendingAmber = Color(0xFFE2E8F0)
private val AdminErrorRed = Color(0xFFF87171)
private val AdminSuccessGreen = Color(0xFF34D399)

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
                    statusBanner = "${action.replaceFirstChar { it.uppercase() }}d \"${item.title}\""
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
    val activeCount = remember(requests) { requests.count { it.isActive } }
    val failedCount = remember(requests) { requests.count { it.isFailed } }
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
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Summary strip + filter pills + Refresh
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AdminStatPill("PENDING", pendingCount, if (pendingCount > 0) AdminPendingAmber else Color.White.copy(alpha = 0.72f))
                AdminStatPill("ACTIVE", activeCount, SiloPeach)
                AdminStatPill("FAILED", failedCount, if (failedCount > 0) AdminErrorRed else Color.White.copy(alpha = 0.72f))
                AdminStatPill("TOTAL", requests.size, Color.White.copy(alpha = 0.86f))
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AdminRequestFilter.entries.forEachIndexed { index, filter ->
                    AdminActionChip(
                        label = filter.label,
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        modifier = if (index == 0) Modifier.focusRequester(firstFocusRequester) else Modifier,
                    )
                }
                AdminActionChip(
                    label = "REFRESH",
                    selected = false,
                    icon = Icons.Filled.Refresh,
                    onClick = { scope.launch { loadRequests() } },
                )
            }
        }

        if (!errorBanner.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SiloOpsButtonShape)
                    .background(AdminErrorRed.copy(alpha = 0.14f))
                    .border(1.dp, AdminErrorRed.copy(alpha = 0.45f), SiloOpsButtonShape)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    text = errorBanner.orEmpty(),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = AdminErrorRed,
                )
            }
        }

        if (!statusBanner.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SiloOpsButtonShape)
                    .background(AdminSuccessGreen.copy(alpha = 0.12f))
                    .border(1.dp, AdminSuccessGreen.copy(alpha = 0.42f), SiloOpsButtonShape)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    text = statusBanner.orEmpty(),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = AdminSuccessGreen,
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
                        color = Color.White.copy(alpha = 0.68f),
                    )
                }
            }
            filteredRequests.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(SiloOpsPanelShape)
                        .background(AdminCardBg)
                        .border(1.dp, OpsBorderIdle, SiloOpsPanelShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (requests.isEmpty()) "No media requests in the queue." else "No ${selectedFilter.label.lowercase()} requests.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.68f),
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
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
private fun AdminStatPill(
    label: String,
    count: Int,
    accent: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(SiloOpsCompactButtonShape)
            .background(AdminCardBg)
            .border(1.dp, OpsBorderIdle, SiloOpsCompactButtonShape)
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.7.sp,
            color = Color.White.copy(alpha = 0.62f),
        )
        Text(
            text = count.toString(),
            fontFamily = FontFamily.Monospace,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun AdminActionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    accent: Color = SiloPeach,
    enabled: Boolean = true,
) {
    var focused by remember { mutableStateOf(false) }
    val focusedBg = FocusedContainer
    val focusedFg = FocusedContent
    Surface(
        onClick = { if (enabled) onClick() },
        enabled = enabled,
        shape = ClickableSurfaceDefaults.shape(shape = SiloOpsCompactButtonShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) accent.copy(alpha = 0.16f) else OpsSurface,
            contentColor = Color.White,
            focusedContainerColor = focusedBg,
            focusedContentColor = focusedFg,
            pressedContainerColor = focusedBg,
            pressedContentColor = focusedFg,
            disabledContainerColor = OpsSurface.copy(alpha = 0.5f),
            disabledContentColor = Color.White.copy(alpha = 0.4f),
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                BorderStroke(1.dp, if (selected) accent.copy(alpha = 0.6f) else OpsBorderIdle),
                shape = SiloOpsCompactButtonShape,
            ),
            focusedBorder = Border(BorderStroke(1.5.dp, accent), shape = SiloOpsCompactButtonShape),
            pressedBorder = Border(BorderStroke(1.5.dp, accent), shape = SiloOpsCompactButtonShape),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
        modifier = modifier
            .onFocusChanged { focused = it.hasFocus }
            .siloOpsCornerNotch(visible = focused || selected, color = accent),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = when {
                        focused -> focusedFg
                        selected -> accent
                        else -> Color.White.copy(alpha = 0.82f)
                    },
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = label,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
                color = when {
                    !enabled -> Color.White.copy(alpha = 0.4f)
                    focused -> focusedFg
                    selected -> accent
                    else -> Color.White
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
    val statusColor = when {
        item.isPendingApproval -> AdminPendingAmber
        item.isFailed -> AdminErrorRed
        item.isCompleted -> AdminSuccessGreen
        else -> Color.White.copy(alpha = 0.7f)
    }
    val statusText = (item.state.ifBlank { item.status.ifBlank { item.outcome } })
        .replace('_', ' ')
        .uppercase()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SiloOpsPanelShape)
            .background(AdminCardBg)
            .border(1.dp, OpsBorderIdle, SiloOpsPanelShape)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .width(54.dp)
                .height(78.dp)
                .clip(SiloOpsButtonShape)
                .background(Color(0xFF1A1F2B))
                .border(1.dp, OpsBorderIdle, SiloOpsButtonShape),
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
                    color = Color.White.copy(alpha = 0.45f),
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = if (item.year != null) "${item.title} (${item.year})" else item.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, lineHeight = 19.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Box(
                    modifier = Modifier
                        .clip(SiloOpsCompactButtonShape)
                        .background(statusColor.copy(alpha = 0.14f))
                        .border(1.dp, statusColor.copy(alpha = 0.44f), SiloOpsCompactButtonShape)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = statusText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = statusColor,
                        maxLines = 1,
                    )
                }
            }

            val metaParts = buildList {
                if (item.mediaType.isNotBlank()) add(item.mediaType.uppercase())
                if (item.requester.isNotBlank()) add("Requested by ${item.requester}")
                if (item.integrationKind.isNotBlank()) add(item.integrationKind)
            }
            if (metaParts.isNotEmpty()) {
                Text(
                    text = metaParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 16.sp),
                    color = Color.White.copy(alpha = 0.68f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (item.lastError.isNotBlank()) {
                Text(
                    text = "Error: ${item.lastError}",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 15.sp),
                    color = AdminErrorRed,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            } else if (item.outcomeReason.isNotBlank()) {
                Text(
                    text = "Note: ${item.outcomeReason}",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 15.sp),
                    color = Color.White.copy(alpha = 0.58f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (item.isPendingApproval) {
                    AdminActionChip(
                        label = if (busy) "WORKING…" else "APPROVE",
                        selected = false,
                        icon = Icons.Filled.Check,
                        accent = AdminSuccessGreen,
                        enabled = !busy,
                        onClick = onApprove,
                    )
                }
                if (item.isActive || item.isPendingApproval) {
                    AdminActionChip(
                        label = "DECLINE",
                        selected = false,
                        icon = Icons.Filled.Close,
                        accent = AdminErrorRed,
                        enabled = !busy,
                        onClick = onDecline,
                    )
                }
                if (item.isFailed) {
                    AdminActionChip(
                        label = if (busy) "WORKING…" else "RETRY",
                        selected = false,
                        icon = Icons.Filled.Refresh,
                        accent = SiloPeach,
                        enabled = !busy,
                        onClick = onRetry,
                    )
                }
                if (item.isActive) {
                    AdminActionChip(
                        label = "CANCEL",
                        selected = false,
                        accent = Color.White.copy(alpha = 0.78f),
                        enabled = !busy,
                        onClick = onCancel,
                    )
                }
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
