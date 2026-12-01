package org.siloserver.silo.tv.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Save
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import org.koin.compose.koinInject
import org.siloserver.silo.network.SiloJson
import org.siloserver.silo.network.apiv2.AdminMaintenanceV2Api
import org.siloserver.silo.tv.ui.theme.DarkSurface
import org.siloserver.silo.tv.ui.theme.DarkSurfaceElevated
import org.siloserver.silo.tv.ui.theme.FocusedContainer
import org.siloserver.silo.tv.ui.theme.FocusedContent
import org.siloserver.silo.tv.ui.theme.OpsBorderSubtle
import org.siloserver.silo.tv.ui.theme.OpsMuted
import org.siloserver.silo.tv.ui.theme.SiloOnSurface
import org.siloserver.silo.tv.ui.theme.SiloPeach
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private enum class MaintenanceCategoryFilter(val key: String?, val label: String) {
    All(null, "All"),
    Library("library", "Library"),
    Metadata("metadata", "Metadata"),
    System("system", "System"),
}

private enum class MaintenanceActionTone { Primary, Subtle, Destructive }

internal data class AdminTaskUi(
    val key: String,
    val name: String,
    val description: String,
    val category: String,
    val state: String,
    val progressFraction: Float,
    val manualOnly: Boolean,
    val startedAt: String?,
    val nextRunAt: String?,
    val lastStatus: String?,
    val lastCompletedAt: String?,
    val lastDurationSeconds: Double?,
    val lastError: String?,
) {
    val isRunning: Boolean
        get() = state.equals("running", ignoreCase = true) || state.equals("cancelling", ignoreCase = true)

    val isCancelling: Boolean
        get() = state.equals("cancelling", ignoreCase = true)

    val lastFailed: Boolean
        get() = lastStatus?.contains("fail", ignoreCase = true) == true ||
            lastStatus?.contains("error", ignoreCase = true) == true ||
            !lastError.isNullOrBlank()
}

internal data class ServerHealthSnapshotUi(
    val health: String = "Unknown",
    val uptimeLabel: String? = null,
    val cpuLabel: String? = null,
    val ramLabel: String? = null,
    val gpuLabel: String? = null,
    val lastBackupLabel: String? = null,
    val restartRequired: Boolean = false,
    val restartReason: String? = null,
) {
    val isHealthy: Boolean
        get() = health.equals("healthy", ignoreCase = true) ||
            health.equals("ok", ignoreCase = true) ||
            health.equals("running", ignoreCase = true)
}

private val MaintCardBg = DarkSurface.copy(alpha = 0.78f)
private val MaintCardFocusedBg = DarkSurfaceElevated.copy(alpha = 0.94f)
private val MaintCardRunningBg = Color(0xE6221D18)
private val MaintChampagne = Color(0xFFE5D1B0)
private val MaintEmerald = Color(0xFF4ADE80)
private val MaintRed = Color(0xFFF87171)
private val MaintRedSoft = Color(0xFFFCA5A5)
private val MaintRedBg = Color(0x26F87171)
private val MaintRedBorder = Color(0x57F87171)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun TvServerMaintenancePane(
    firstFocusRequester: FocusRequester,
    maintenanceApi: AdminMaintenanceV2Api = koinInject(),
) {
    val scope = rememberCoroutineScope()
    var tasks by remember { mutableStateOf<List<AdminTaskUi>>(emptyList()) }
    var health by remember { mutableStateOf(ServerHealthSnapshotUi()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorBanner by remember { mutableStateOf<String?>(null) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var selectedFilter by remember { mutableStateOf(MaintenanceCategoryFilter.All) }
    var busyKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var quickActionBusy by remember { mutableStateOf<String?>(null) }
    var showRestartConfirm by remember { mutableStateOf(false) }

    suspend fun loadMaintenance(silent: Boolean = false) {
        if (!silent) isLoading = true
        if (!silent) errorBanner = null
        try {
            coroutineScope {
                val tasksDeferred = async { runCatching { maintenanceApi.listTasks() }.getOrNull() }
                val statusDeferred = async { runCatching { maintenanceApi.getServerStatus() }.getOrNull() }
                val resourcesDeferred = async { runCatching { maintenanceApi.getSystemResources() }.getOrNull() }
                val backupsDeferred = async { runCatching { maintenanceApi.listBackups() }.getOrNull() }

                val tasksResp = tasksDeferred.await()
                val statusResp = statusDeferred.await()
                val resourcesResp = resourcesDeferred.await()
                val backupsResp = backupsDeferred.await()

                if (tasksResp != null && tasksResp.ok) {
                    tasks = parseAdminTasksJson(tasksResp.bodyText)
                } else if (!silent) {
                    errorBanner = tasksResp?.errorMessage
                        ?: tasksResp?.let { "Server returned HTTP ${it.statusCode}" }
                        ?: "Unable to load maintenance tasks"
                }

                health = parseServerHealthSnapshot(
                    statusBody = statusResp?.takeIf { it.ok }?.bodyText,
                    resourcesBody = resourcesResp?.takeIf { it.ok }?.bodyText,
                    backupsBody = backupsResp?.takeIf { it.ok }?.bodyText,
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!silent) {
                errorBanner = e.message ?: "Unable to reach server maintenance API"
            }
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        loadMaintenance(silent = false)
    }

    // Smooth live polling while any task is actively running or cancelling
    val hasActiveTask = remember(tasks) { tasks.any { it.isRunning } }
    LaunchedEffect(hasActiveTask) {
        if (!hasActiveTask) return@LaunchedEffect
        while (true) {
            delay(3_000L)
            loadMaintenance(silent = true)
        }
    }

    val scanRunning = remember(tasks) {
        tasks.any { it.isRunning && (it.key.contains("scan", ignoreCase = true) || it.name.contains("scan", ignoreCase = true)) }
    }

    val filteredTasks = remember(tasks, selectedFilter) {
        val cat = selectedFilter.key
        if (cat == null) tasks else tasks.filter { it.category.equals(cat, ignoreCase = true) }
    }

    fun triggerTask(task: AdminTaskUi) {
        if (task.key in busyKeys) return
        scope.launch {
            busyKeys = busyKeys + task.key
            errorBanner = null
            statusBanner = null
            try {
                val res = if (task.isRunning) {
                    maintenanceApi.cancelTask(task.key)
                } else {
                    maintenanceApi.runTask(task.key)
                }
                if (res.ok) {
                    statusBanner = if (task.isRunning) {
                        "Cancellation requested for ${task.name}."
                    } else {
                        "Started ${task.name}."
                    }
                    loadMaintenance(silent = true)
                } else {
                    errorBanner = res.errorMessage ?: "Action failed (HTTP ${res.statusCode})"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorBanner = e.message ?: "Request failed"
            } finally {
                busyKeys = busyKeys - task.key
            }
        }
    }

    fun triggerQuickScan() {
        if (quickActionBusy != null) return
        scope.launch {
            quickActionBusy = "scan"
            errorBanner = null
            statusBanner = null
            try {
                val res = if (scanRunning) {
                    maintenanceApi.cancelScan()
                } else {
                    maintenanceApi.scanAllLibraries()
                }
                if (res.ok) {
                    statusBanner = if (scanRunning) "Library scan cancelled." else "Scanning all libraries…"
                    loadMaintenance(silent = true)
                } else {
                    errorBanner = res.errorMessage ?: "Library scan failed (HTTP ${res.statusCode})"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorBanner = e.message ?: "Library scan failed"
            } finally {
                quickActionBusy = null
            }
        }
    }

    fun triggerCreateBackup() {
        if (quickActionBusy != null) return
        scope.launch {
            quickActionBusy = "backup"
            errorBanner = null
            statusBanner = null
            try {
                val res = maintenanceApi.createBackup()
                if (res.ok) {
                    statusBanner = "Server backup created."
                    loadMaintenance(silent = true)
                } else {
                    errorBanner = res.errorMessage ?: "Backup failed (HTTP ${res.statusCode})"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorBanner = e.message ?: "Backup failed"
            } finally {
                quickActionBusy = null
            }
        }
    }

    fun confirmServerRestart() {
        showRestartConfirm = false
        if (quickActionBusy != null) return
        scope.launch {
            quickActionBusy = "restart"
            errorBanner = null
            statusBanner = null
            try {
                val res = maintenanceApi.restartServer()
                if (res.ok) {
                    statusBanner = "Server restart requested. Reconnecting automatically…"
                } else {
                    errorBanner = res.errorMessage ?: "Restart failed (HTTP ${res.statusCode})"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Server may close the socket while restarting; surface a clear notice.
                statusBanner = "Server restart triggered."
            } finally {
                quickActionBusy = null
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 1. Inline Server Telemetry Strip (Obsidian Silk — zero boxed stat cards)
        ServerTelemetryInlineStrip(health = health)

        // 2. Quick Actions Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MaintenancePillButton(
                label = when {
                    quickActionBusy == "scan" -> "Working…"
                    scanRunning -> "Cancel Scan"
                    else -> "Scan All Libraries"
                },
                icon = if (scanRunning) Icons.Filled.Close else Icons.Filled.Refresh,
                tone = if (scanRunning) MaintenanceActionTone.Destructive else MaintenanceActionTone.Primary,
                enabled = quickActionBusy == null,
                onClick = ::triggerQuickScan,
                modifier = Modifier.focusRequester(firstFocusRequester),
            )
            MaintenancePillButton(
                label = if (quickActionBusy == "backup") "Creating…" else "Create Backup",
                icon = Icons.Outlined.Save,
                tone = MaintenanceActionTone.Subtle,
                enabled = quickActionBusy == null,
                onClick = ::triggerCreateBackup,
            )
            Spacer(modifier = Modifier.weight(1f))
            MaintenancePillButton(
                label = if (quickActionBusy == "restart") "Restarting…" else "Restart Server",
                icon = Icons.Filled.PowerSettingsNew,
                tone = MaintenanceActionTone.Destructive,
                enabled = quickActionBusy == null,
                onClick = { showRestartConfirm = true },
            )
        }

        // 3. Category Underline Tabs + Subtle Refresh
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    MaintenanceCategoryFilter.entries.forEach { filter ->
                        val count = if (filter.key == null) {
                            tasks.size
                        } else {
                            tasks.count { it.category.equals(filter.key, ignoreCase = true) }
                        }
                        MaintenanceUnderlineTab(
                            label = filter.label,
                            count = count,
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                        )
                    }
                }

                MaintenancePillButton(
                    label = if (isLoading) "Loading…" else "Refresh",
                    icon = Icons.Filled.Refresh,
                    tone = MaintenanceActionTone.Subtle,
                    compact = true,
                    enabled = !isLoading,
                    onClick = { scope.launch { loadMaintenance(silent = false) } },
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.08f)),
            )
        }

        // Optional status / error notice
        errorBanner?.let { msg ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaintRedBg)
                    .border(1.dp, MaintRedBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(MaintRed))
                Text(
                    text = msg,
                    fontSize = 11.5.sp,
                    color = MaintRedSoft,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        statusBanner?.let { msg ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaintChampagne.copy(alpha = 0.12f))
                    .border(1.dp, MaintChampagne.copy(alpha = 0.34f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(MaintChampagne))
                Text(
                    text = msg,
                    fontSize = 11.5.sp,
                    color = FocusedContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // 4. Scheduled Tasks Whisper List
        when {
            isLoading && tasks.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Loading maintenance tasks…",
                        fontSize = 13.sp,
                        color = OpsMuted,
                    )
                }
            }
            filteredTasks.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (selectedFilter == MaintenanceCategoryFilter.All) {
                            "No maintenance tasks reported by server."
                        } else {
                            "No ${selectedFilter.label.lowercase(Locale.US)} tasks available."
                        },
                        fontSize = 13.sp,
                        color = OpsMuted,
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    contentPadding = PaddingValues(bottom = 12.dp),
                ) {
                    items(filteredTasks, key = { it.key }) { task ->
                        MaintenanceTaskWhisperRow(
                            task = task,
                            busy = task.key in busyKeys,
                            onAction = { triggerTask(task) },
                        )
                    }
                }
            }
        }
    }

    if (showRestartConfirm) {
        ServerRestartConfirmDialog(
            onDismiss = { showRestartConfirm = false },
            onConfirm = ::confirmServerRestart,
        )
    }
}

@Composable
private fun ServerTelemetryInlineStrip(health: ServerHealthSnapshotUi) {
    val entries = remember(health) {
        buildList<Pair<String?, String>> {
            if (health.uptimeLabel != null) add("Uptime" to health.uptimeLabel)
            if (health.cpuLabel != null) add("CPU" to health.cpuLabel)
            if (health.ramLabel != null) add("RAM" to health.ramLabel)
            if (health.gpuLabel != null) add("GPU" to health.gpuLabel)
            if (health.lastBackupLabel != null) add("Backup" to health.lastBackupLabel)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                health.restartRequired -> MaintChampagne
                                health.isHealthy -> MaintEmerald
                                else -> OpsMuted
                            },
                        ),
                )
                Text(
                    text = if (health.restartRequired) "Restart Required" else health.health,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = FocusedContainer,
                    maxLines = 1,
                )
            }
            entries.forEach { (label, value) ->
                Text(
                    text = "·",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.24f),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (label != null) {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            color = OpsMuted,
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = value,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FocusedContainer,
                        maxLines = 1,
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.08f)),
        )
    }
}

@Composable
private fun MaintenanceUnderlineTab(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val textColor = when {
        focused || selected -> FocusedContainer
        else -> OpsMuted
    }
    Column(
        modifier = Modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(top = 2.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected || focused) FontWeight.Bold else FontWeight.Medium,
                color = textColor,
                maxLines = 1,
            )
            Text(
                text = count.toString(),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected || focused) MaintChampagne else OpsMuted.copy(alpha = 0.72f),
                maxLines = 1,
            )
        }
        Box(
            modifier = Modifier
                .width(if (selected || focused) 28.dp else 0.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (focused) FocusedContainer else MaintChampagne),
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun MaintenanceTaskWhisperRow(
    task: AdminTaskUi,
    busy: Boolean,
    onAction: () -> Unit,
) {
    var rowFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    val bgColor = when {
        task.isRunning -> MaintCardRunningBg
        rowFocused -> MaintCardFocusedBg
        else -> MaintCardBg
    }
    val borderColor = when {
        rowFocused -> MaintChampagne.copy(alpha = 0.42f)
        task.isRunning -> MaintChampagne.copy(alpha = 0.30f)
        else -> OpsBorderSubtle
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .onFocusChanged { rowFocused = it.hasFocus },
    ) {
        // 3dp Brushed Champagne Whisper bar when focused or actively running
        if (rowFocused || task.isRunning) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(vertical = 8.dp)
                    .width(3.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                    .background(MaintChampagne),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 15.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Text(
                        text = task.name,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SiloOnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (task.category.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .padding(horizontal = 6.dp, vertical = 1.5.dp),
                        ) {
                            Text(
                                text = task.category.uppercase(Locale.US),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.7.sp,
                                color = OpsMuted,
                                maxLines = 1,
                            )
                        }
                    }
                }
                if (task.description.isNotBlank()) {
                    Text(
                        text = task.description,
                        fontSize = 11.sp,
                        color = SiloOnSurface.copy(alpha = 0.68f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (task.isRunning) {
                    val pct = (task.progressFraction.coerceIn(0f, 1f) * 100f).roundToInt()
                    Row(
                        modifier = Modifier.padding(top = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(150.dp)
                                .height(3.5.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(Color.White.copy(alpha = 0.14f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(task.progressFraction.coerceIn(0.04f, 1f))
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(MaintChampagne),
                            )
                        }
                        Text(
                            text = if (pct > 0) "$pct%" else "…",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaintChampagne,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(MaintChampagne))
                            val elapsed = formatRelativeSince(task.startedAt)
                            Text(
                                text = buildString {
                                    append(if (task.isCancelling) "Cancelling" else "Running")
                                    if (elapsed != null) append(" · $elapsed")
                                },
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaintChampagne,
                                maxLines = 1,
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val dotColor = when {
                            task.lastFailed -> MaintRed
                            task.lastCompletedAt != null || task.lastStatus != null -> MaintEmerald
                            else -> OpsMuted
                        }
                        val statusText = remember(task) { formatLastExecutionSummary(task) }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(dotColor))
                            Text(
                                text = statusText,
                                fontSize = 10.5.sp,
                                color = if (task.lastFailed) MaintRedSoft else SiloOnSurface.copy(alpha = 0.66f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        val nextLabel = remember(task.manualOnly, task.nextRunAt) {
                            when {
                                task.manualOnly -> "Manual only"
                                !task.nextRunAt.isNullOrBlank() -> "Next: ${formatScheduledTime(task.nextRunAt)}"
                                else -> null
                            }
                        }
                        if (nextLabel != null) {
                            Text(text = "·", fontSize = 10.5.sp, color = Color.White.copy(alpha = 0.25f))
                            Text(
                                text = nextLabel,
                                fontSize = 10.5.sp,
                                color = OpsMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            MaintenancePillButton(
                label = when {
                    busy -> "…"
                    task.isCancelling -> "Cancelling"
                    task.isRunning -> "Cancel"
                    else -> "Run"
                },
                icon = if (task.isRunning) Icons.Filled.Close else Icons.Filled.PlayArrow,
                tone = if (task.isRunning) MaintenanceActionTone.Destructive else MaintenanceActionTone.Subtle,
                compact = true,
                enabled = !busy && !task.isCancelling,
                onClick = onAction,
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun MaintenancePillButton(
    label: String,
    icon: ImageVector,
    tone: MaintenanceActionTone,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    enabled: Boolean = true,
) {
    val pillShape = RoundedCornerShape(999.dp)
    val baseContainer = when (tone) {
        MaintenanceActionTone.Primary -> FocusedContainer
        MaintenanceActionTone.Destructive -> MaintRedBg
        MaintenanceActionTone.Subtle -> Color.White.copy(alpha = 0.07f)
    }
    val baseContent = when (tone) {
        MaintenanceActionTone.Primary -> FocusedContent
        MaintenanceActionTone.Destructive -> MaintRedSoft
        MaintenanceActionTone.Subtle -> FocusedContainer
    }
    val baseBorder = when (tone) {
        MaintenanceActionTone.Primary -> FocusedContainer
        MaintenanceActionTone.Destructive -> MaintRedBorder
        MaintenanceActionTone.Subtle -> Color.White.copy(alpha = 0.14f)
    }
    val focusedContainer = when (tone) {
        MaintenanceActionTone.Destructive -> Color(0xFFDC2626)
        else -> FocusedContainer
    }
    val focusedContent = when (tone) {
        MaintenanceActionTone.Destructive -> Color.White
        else -> FocusedContent
    }

    androidx.tv.material3.Surface(
        onClick = { if (enabled) onClick() },
        enabled = enabled,
        shape = ClickableSurfaceDefaults.shape(pillShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = baseContainer,
            contentColor = baseContent,
            focusedContainerColor = focusedContainer,
            focusedContentColor = focusedContent,
            disabledContainerColor = baseContainer.copy(alpha = 0.45f),
            disabledContentColor = baseContent.copy(alpha = 0.45f),
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, baseBorder), shape = pillShape),
            focusedBorder = Border(
                BorderStroke(1.5.dp, if (tone == MaintenanceActionTone.Destructive) MaintRedSoft else SiloPeach),
                shape = pillShape,
            ),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.03f),
        modifier = modifier.height(if (compact) 28.dp else 32.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 11.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(if (compact) 12.dp else 14.dp),
            )
            Text(
                text = label,
                fontSize = if (compact) 11.sp else 11.5.sp,
                fontWeight = if (tone == MaintenanceActionTone.Primary) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ServerRestartConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val cancelFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { cancelFocus.requestFocus() }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        val cardShape = RoundedCornerShape(18.dp)
        Column(
            modifier = Modifier
                .width(360.dp)
                .clip(cardShape)
                .background(Color(0xF5171411))
                .border(1.dp, Color.White.copy(alpha = 0.16f), cardShape)
                .padding(horizontal = 22.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "SERVER RESTART · CONFIRMATION",
                fontFamily = FontFamily.Monospace,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = MaintRed,
            )
            Text(
                text = "Restart Silo Server?",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = FocusedContainer,
            )
            Text(
                text = "Active streams and background maintenance tasks will briefly disconnect while the server restarts. Most devices reconnect automatically.",
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = SiloOnSurface.copy(alpha = 0.72f),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
            ) {
                MaintenancePillButton(
                    label = "Cancel",
                    icon = Icons.Filled.Close,
                    tone = MaintenanceActionTone.Subtle,
                    onClick = onDismiss,
                    modifier = Modifier.focusRequester(cancelFocus),
                )
                MaintenancePillButton(
                    label = "Restart Server",
                    icon = Icons.Filled.PowerSettingsNew,
                    tone = MaintenanceActionTone.Destructive,
                    onClick = onConfirm,
                )
            }
        }
    }
}

internal fun parseAdminTasksJson(raw: String): List<AdminTaskUi> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
        val root = SiloJson.parseToJsonElement(raw)
        val array = when (root) {
            is JsonArray -> root
            is JsonObject -> (root["items"] as? JsonArray) ?: (root["tasks"] as? JsonArray)
            else -> null
        } ?: return emptyList()

        array.mapNotNull { elem ->
            val obj = elem as? JsonObject ?: return@mapNotNull null
            val key = obj.str("key") ?: obj.str("id") ?: return@mapNotNull null
            val name = obj.str("name") ?: key
            val description = obj.str("description").orEmpty()
            val category = obj.str("category").orEmpty().ifBlank { "system" }
            val state = obj.str("state") ?: "idle"
            val rawProgress = obj.dbl("progress") ?: 0.0
            val progressFraction = if (rawProgress > 1.0) (rawProgress / 100.0).toFloat() else rawProgress.toFloat()
            val manualOnly = obj.bool("manual_only") ?: false
            val startedAt = obj.str("started_at")
            val nextRunAt = obj.str("next_run_at")
            val lastExec = obj["last_execution"] as? JsonObject
            AdminTaskUi(
                key = key,
                name = name,
                description = description,
                category = category,
                state = state,
                progressFraction = progressFraction.coerceIn(0f, 1f),
                manualOnly = manualOnly,
                startedAt = startedAt,
                nextRunAt = nextRunAt,
                lastStatus = lastExec?.str("status") ?: lastExec?.str("state"),
                lastCompletedAt = lastExec?.str("completed_at") ?: lastExec?.str("finished_at") ?: lastExec?.str("started_at"),
                lastDurationSeconds = lastExec?.dbl("duration_seconds")
                    ?: lastExec?.dbl("duration_ms")?.div(1000.0),
                lastError = lastExec?.str("error") ?: lastExec?.str("error_message"),
            )
        }
    }.getOrDefault(emptyList())
}

internal fun parseServerHealthSnapshot(
    statusBody: String?,
    resourcesBody: String?,
    backupsBody: String?,
): ServerHealthSnapshotUi {
    var health = "Healthy"
    var uptime: String? = null
    var restartRequired = false
    var restartReason: String? = null

    if (!statusBody.isNullOrBlank()) {
        runCatching {
            val obj = SiloJson.parseToJsonElement(statusBody) as? JsonObject ?: return@runCatching
            obj.str("health")?.takeIf { it.isNotBlank() }?.let { raw ->
                health = raw.replaceFirstChar { it.uppercaseChar() }
            }
            obj.str("started_at")?.let { started ->
                uptime = formatUptime(started)
            }
            restartRequired = obj.bool("restart_required") ?: false
            restartReason = obj.str("restart_required_reason")
        }
    }

    var cpuLabel: String? = null
    var ramLabel: String? = null
    var gpuLabel: String? = null

    if (!resourcesBody.isNullOrBlank()) {
        runCatching {
            val obj = SiloJson.parseToJsonElement(resourcesBody) as? JsonObject ?: return@runCatching
            val sys = obj["system"] as? JsonObject
            val cpuPct = sys?.dbl("cpu_percent")
                ?: sys?.dbl("cpu_usage_percent")
                ?: (sys?.get("cpu") as? JsonObject)?.dbl("usage_percent")
            if (cpuPct != null && cpuPct.isFinite()) {
                cpuLabel = "${cpuPct.roundToInt()}%"
            }

            val memObj = sys?.get("memory") as? JsonObject
            val usedBytes = memObj?.lng("used_bytes") ?: sys?.lng("memory_used_bytes")
            val totalBytes = memObj?.lng("total_bytes") ?: sys?.lng("memory_total_bytes")
            val memPct = memObj?.dbl("usage_percent") ?: sys?.dbl("memory_percent")
            ramLabel = when {
                usedBytes != null && totalBytes != null && totalBytes > 0 ->
                    String.format(Locale.US, "%.1f / %.0f GB", usedBytes / 1_073_741_824.0, totalBytes / 1_073_741_824.0)
                memPct != null && memPct.isFinite() -> "${memPct.roundToInt()}%"
                else -> null
            }

            val gpuObj = obj["gpu"] as? JsonObject
            if (gpuObj != null) {
                val util = gpuObj.dbl("utilization_percent") ?: gpuObj.dbl("usage_percent")
                val vendor = gpuObj.str("vendor") ?: gpuObj.str("name")
                gpuLabel = when {
                    util != null && util >= 1.0 -> "${util.roundToInt()}%"
                    !vendor.isNullOrBlank() -> "Idle"
                    else -> null
                }
            }
        }
    }

    var lastBackupLabel: String? = null
    if (!backupsBody.isNullOrBlank()) {
        runCatching {
            val root = SiloJson.parseToJsonElement(backupsBody)
            val arr = when (root) {
                is JsonArray -> root
                is JsonObject -> (root["items"] as? JsonArray) ?: (root["backups"] as? JsonArray)
                else -> null
            }
            val latest = arr?.firstOrNull() as? JsonObject
            val ts = latest?.str("created_at") ?: latest?.str("timestamp")
            if (!ts.isNullOrBlank()) {
                lastBackupLabel = formatRelativeAgo(ts) ?: "Available"
            }
        }
    }

    return ServerHealthSnapshotUi(
        health = health,
        uptimeLabel = uptime,
        cpuLabel = cpuLabel,
        ramLabel = ramLabel,
        gpuLabel = gpuLabel,
        lastBackupLabel = lastBackupLabel,
        restartRequired = restartRequired,
        restartReason = restartReason,
    )
}

private fun formatLastExecutionSummary(task: AdminTaskUi): String {
    if (task.lastFailed) {
        val ago = formatRelativeAgo(task.lastCompletedAt)
        val err = task.lastError?.trim()?.take(48)
        return buildString {
            append("Failed")
            if (ago != null) append(" $ago")
            if (!err.isNullOrBlank()) append(" · $err")
        }
    }
    val ago = formatRelativeAgo(task.lastCompletedAt)
    val dur = formatCompactDuration(task.lastDurationSeconds)
    return when {
        ago != null && dur != null -> "Ran $ago · $dur"
        ago != null -> "Ran $ago"
        dur != null -> "Last run · $dur"
        else -> "Never run"
    }
}

private fun formatCompactDuration(seconds: Double?): String? {
    if (seconds == null || !seconds.isFinite() || seconds < 0.0) return null
    val total = seconds.roundToInt()
    return when {
        total < 60 -> "${total}s"
        total < 3600 -> "${total / 60}m ${total % 60}s"
        else -> "${total / 3600}h ${(total % 3600) / 60}m"
    }
}

private fun formatUptime(iso: String): String? {
    val instant = runCatching { Instant.parse(iso) }.getOrNull() ?: return null
    val dur = Duration.between(instant, Instant.now())
    if (dur.isNegative) return null
    val days = dur.toDays()
    val hours = dur.toHours() % 24
    val mins = dur.toMinutes() % 60
    return when {
        days > 0 -> "${days}d ${hours}h"
        hours > 0 -> "${hours}h ${mins}m"
        else -> "${mins}m"
    }
}

private fun formatRelativeSince(iso: String?): String? {
    if (iso.isNullOrBlank()) return null
    val instant = runCatching { Instant.parse(iso) }.getOrNull() ?: return null
    val secs = Duration.between(instant, Instant.now()).seconds.coerceAtLeast(0L)
    return formatCompactDuration(secs.toDouble())
}

private fun formatRelativeAgo(iso: String?): String? {
    if (iso.isNullOrBlank()) return null
    val instant = runCatching { Instant.parse(iso) }.getOrNull() ?: return null
    val dur = Duration.between(instant, Instant.now())
    if (dur.isNegative) return "just now"
    val mins = dur.toMinutes()
    val hours = dur.toHours()
    val days = dur.toDays()
    return when {
        mins < 1 -> "just now"
        mins < 60 -> "${mins}m ago"
        hours < 24 -> "${hours}h ago"
        days == 1L -> "yesterday"
        else -> "${days}d ago"
    }
}

private fun formatScheduledTime(iso: String): String {
    val instant = runCatching { Instant.parse(iso) }.getOrNull() ?: return iso.take(16)
    val local = instant.atZone(ZoneId.systemDefault())
    return DateTimeFormatter.ofPattern("EEE HH:mm", Locale.getDefault()).format(local)
}

private fun JsonObject.str(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

private fun JsonObject.dbl(key: String): Double? =
    (this[key] as? JsonPrimitive)?.doubleOrNull

private fun JsonObject.lng(key: String): Long? =
    (this[key] as? JsonPrimitive)?.longOrNull

private fun JsonObject.bool(key: String): Boolean? =
    (this[key] as? JsonPrimitive)?.booleanOrNull
