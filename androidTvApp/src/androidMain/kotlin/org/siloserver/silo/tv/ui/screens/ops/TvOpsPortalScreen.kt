package org.siloserver.silo.tv.ui.screens.ops

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.siloserver.silo.network.ServerRegistry
import org.siloserver.silo.network.localroute.LocalRoutes
import org.siloserver.silo.tv.data.preferences.TvOpsLocalHostResolver
import org.siloserver.silo.tv.data.preferences.TvOpsPortalPreferences
import org.siloserver.silo.tv.data.preferences.resolveActiveOpsHost
import org.siloserver.silo.tv.ui.focus.TvContentInitialFocusMaxAttempts
import org.siloserver.silo.tv.ui.theme.DarkBackground
import org.siloserver.silo.tv.ui.theme.DarkSurface
import org.siloserver.silo.tv.ui.theme.DarkSurfaceElevated
import org.siloserver.silo.tv.ui.theme.DarkSurfaceVariant
import org.siloserver.silo.tv.ui.theme.FocusedContainer
import org.siloserver.silo.tv.ui.theme.FocusedContent
import org.siloserver.silo.tv.ui.theme.OpsBorderSubtle
import org.siloserver.silo.tv.ui.theme.SiloOnSurface
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.SiloSecondaryText
import org.siloserver.silo.tv.ui.theme.TvSkyline

private enum class OpsTab(val label: String) {
    OVERVIEW("Overview"),
    SABNZBD("SABnzbd"),
    SONARR("Sonarr"),
    RADARR("Radarr"),
    UPS("UPS Power"),
}

private val OpsCardBg = DarkSurface.copy(alpha = 0.92f)
private val OpsCardBorder = OpsBorderSubtle
private val OpsInnerBg = DarkBackground.copy(alpha = 0.82f)
private val OpsMuted = SiloSecondaryText
private val OpsGreen = Color(0xFF4ADE80)
private val OpsAmber = Color(0xFFE5D1B0)
private val OpsBlue = Color(0xFF60A5FA)
private val OpsGold = Color(0xFFF6C343)
private val OpsRed = Color(0xFFF87171)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvOpsPortalScreen(
    onOpenSettings: () -> Unit,
    onInitialContentFocus: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val opsPreferences: TvOpsPortalPreferences = koinInject()
    val serverRegistry: ServerRegistry = koinInject()
    val pluginClient: TvOpsPortalPluginClient = koinInject()
    val config by opsPreferences.config.collectAsState()
    val activeLocalRoute by LocalRoutes.state.active.collectAsState()
    val activeServerEntry by serverRegistry.activeEntry.collectAsState()
    val context = LocalContext.current

    val resolvedHost = remember(activeLocalRoute, activeServerEntry) {
        resolveActiveOpsHost(context, serverRegistry)
    }
    val host = resolvedHost.host

    var selectedTab by remember { mutableStateOf(OpsTab.OVERVIEW) }
    var sabSubHistory by remember { mutableStateOf(false) }
    var usingPlugin by remember { mutableStateOf(false) }
    var snapshot by remember { mutableStateOf<OpsSnapshot?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var actionBanner by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val scope = rememberCoroutineScope()
    val firstTabFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        for (attempt in 1..TvContentInitialFocusMaxAttempts) {
            withFrameNanos { }
            if (runCatching { firstTabFocusRequester.requestFocus() }.getOrDefault(false)) {
                onInitialContentFocus()
                break
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner, activeServerEntry?.id, host, config, refreshTick) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                if (snapshot == null) isLoading = true
                val pluginSnap = pluginClient.fetchSummary()
                if (pluginSnap != null) {
                    usingPlugin = true
                    snapshot = pluginSnap
                    isLoading = false
                } else {
                    usingPlugin = false
                    if (host.isNullOrBlank()) {
                        snapshot = null
                        isLoading = false
                        break
                    }
                    snapshot = TvOpsPortalClient.fetchSummary(host, config)
                    isLoading = false
                }
                delay(4000L)
            }
        }
    }

    LaunchedEffect(actionBanner) {
        if (actionBanner != null) {
            delay(3200L)
            actionBanner = null
        }
    }

    fun runAction(
        pluginBlock: suspend () -> OpsActionOutcome,
        directBlock: suspend (String) -> OpsActionOutcome,
    ) {
        scope.launch {
            val outcome = if (usingPlugin) {
                pluginBlock()
            } else {
                val currentHost = host
                if (currentHost.isNullOrBlank()) {
                    OpsActionOutcome(false, "No active server host")
                } else {
                    directBlock(currentHost)
                }
            }
            actionBanner = outcome.ok to outcome.message
            refreshTick++
        }
    }

    val sab = snapshot?.sabnzbd
    val sonarr = snapshot?.sonarr
    val radarr = snapshot?.radarr
    val ups = snapshot?.ups
    val enabledServices = listOfNotNull(
        sab?.takeIf { it.enabled },
        sonarr?.takeIf { it.enabled },
        radarr?.takeIf { it.enabled },
        ups?.takeIf { it.enabled },
    )
    val onlineCount = listOfNotNull(
        sab?.takeIf { it.enabled && it.online },
        sonarr?.takeIf { it.enabled && it.online },
        radarr?.takeIf { it.enabled && it.online },
        ups?.takeIf { it.enabled && it.online },
    ).size
    val totalEnabled = enabledServices.size

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        SiloPeach.copy(alpha = 0.14f),
                        DarkBackground,
                    ),
                    center = Offset(180f, 80f),
                    radius = 900f,
                ),
            )
            .padding(
                start = TvSkyline.safeAreaX,
                end = TvSkyline.safeAreaX,
                top = org.siloserver.silo.tv.ui.shell.TvTopMenuLayout.contentTopInset,
                bottom = 20.dp,
            ),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val hostTag = if (usingPlugin) {
                        "SILO PLUGIN (community.automation)"
                    } else {
                        when (resolvedHost.source) {
                            TvOpsLocalHostResolver.HostSource.ACTIVE_LOCAL_ROUTE -> "${host ?: "—"} (LOCAL ROUTE)"
                            TvOpsLocalHostResolver.HostSource.SAVED_LOCAL_ROUTE -> "${host ?: "—"} (SAVED LAN)"
                            TvOpsLocalHostResolver.HostSource.ACTIVE_SERVER_URL -> "${host ?: "—"} (SERVER HOST)"
                            TvOpsLocalHostResolver.HostSource.NONE -> "NO ACTIVE SERVER"
                        }
                    }
                    Text(
                        text = "ADMIN  ·  OPS PORTAL  ·  $hostTag",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        letterSpacing = 1.4.sp,
                        color = SiloPeach,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Ops Monitor",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = SiloOnSurface,
                        )
                        val badgeColor = when {
                            !usingPlugin && host == null -> OpsMuted
                            onlineCount == totalEnabled && totalEnabled > 0 -> OpsGreen
                            onlineCount > 0 -> OpsAmber
                            else -> OpsRed
                        }
                        val badgeText = when {
                            !usingPlugin && host == null -> "UNCONFIGURED"
                            totalEnabled == 0 -> "ALL DISABLED"
                            else -> "$onlineCount/$totalEnabled ONLINE"
                        }
                        OpsStatusPill(
                            text = badgeText,
                            accent = badgeColor,
                        )
                        snapshot?.timestampLabel?.let { updated ->
                            Text(
                                text = "SYNC $updated",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = OpsMuted,
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OpsPillButton(
                        label = "Refresh",
                        icon = Icons.Filled.Refresh,
                        onClick = { refreshTick++ },
                    )
                    OpsPillButton(
                        label = if (usingPlugin) "Server Settings" else "Ports & Keys",
                        icon = Icons.Filled.Settings,
                        onClick = onOpenSettings,
                    )
                }
            }

            // Segmented Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .focusGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OpsTab.entries.forEachIndexed { idx, tab ->
                    val countBadge = when (tab) {
                        OpsTab.OVERVIEW -> null
                        OpsTab.SABNZBD -> sab?.let {
                            if (!it.enabled) "OFF" else if (!it.online) "ERR" else if (it.paused) "PAUSED" else it.speedLabel
                        }
                        OpsTab.SONARR -> sonarr?.takeIf { it.enabled && it.online }?.seriesCount?.toString()
                        OpsTab.RADARR -> radarr?.takeIf { it.enabled && it.online }?.movieCount?.toString()
                        OpsTab.UPS -> ups?.takeIf { it.enabled && it.online }?.let { "${it.chargePct}%" }
                    }
                    val tabModifier = if (idx == 0) {
                        Modifier.focusRequester(firstTabFocusRequester)
                    } else {
                        Modifier
                    }
                    OpsTabPill(
                        label = tab.label,
                        badge = countBadge,
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        modifier = tabModifier,
                    )
                }
            }

            if (actionBanner != null) {
                val (ok, msg) = actionBanner!!
                val bannerColor = if (ok) OpsGreen else OpsRed
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(bannerColor.copy(alpha = 0.14f))
                        .border(1.dp, bannerColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = msg,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = bannerColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Body
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    isLoading && snapshot == null -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CircularProgressIndicator(color = SiloPeach, modifier = Modifier.size(34.dp))
                                Text(
                                    text = if (!host.isNullOrBlank()) "Connecting to $host…" else "Connecting to Silo Ops…",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    color = OpsMuted,
                                )
                            }
                        }
                    }
                    !usingPlugin && host.isNullOrBlank() -> {
                        OpsEmptyStateCard(
                            title = "No Active Silo Server",
                            subtitle = "Connect to a Silo server first. Ops Portal automatically uses its Automation plugin or local server IP.",
                            buttonLabel = "Open Server Settings",
                            onAction = onOpenSettings,
                        )
                    }
                    else -> {
                        val snap = snapshot
                        if (snap != null) {
                            when (selectedTab) {
                                OpsTab.OVERVIEW -> OpsOverviewTab(
                                    snapshot = snap,
                                    onSelectTab = { selectedTab = it },
                                    onToggleSabPause = { pause ->
                                        runAction(
                                            pluginBlock = { pluginClient.setSabPaused(pause) },
                                            directBlock = { h -> TvOpsPortalClient.setSabPaused(h, config, pause) },
                                        )
                                    },
                                    onSabSpeedLimit = { limit ->
                                        runAction(
                                            pluginBlock = { pluginClient.setSabSpeedLimit(limit) },
                                            directBlock = { h -> TvOpsPortalClient.setSabSpeedLimit(h, config, limit) },
                                        )
                                    },
                                    onOpenSettings = onOpenSettings,
                                    usingPlugin = usingPlugin,
                                )
                                OpsTab.SABNZBD -> OpsSabTab(
                                    sab = snap.sabnzbd,
                                    showHistory = sabSubHistory,
                                    onToggleSubView = { sabSubHistory = it },
                                    onTogglePause = { pause ->
                                        runAction(
                                            pluginBlock = { pluginClient.setSabPaused(pause) },
                                            directBlock = { h -> TvOpsPortalClient.setSabPaused(h, config, pause) },
                                        )
                                    },
                                    onSpeedLimit = { limit ->
                                        runAction(
                                            pluginBlock = { pluginClient.setSabSpeedLimit(limit) },
                                            directBlock = { h -> TvOpsPortalClient.setSabSpeedLimit(h, config, limit) },
                                        )
                                    },
                                    onOpenSettings = onOpenSettings,
                                )
                                OpsTab.SONARR -> OpsSonarrTab(
                                    sonarr = snap.sonarr,
                                    onRssSync = {
                                        runAction(
                                            pluginBlock = { pluginClient.triggerSonarrRssSync() },
                                            directBlock = { h -> TvOpsPortalClient.triggerSonarrRssSync(h, config) },
                                        )
                                    },
                                    onOpenSettings = onOpenSettings,
                                )
                                OpsTab.RADARR -> OpsRadarrTab(
                                    radarr = snap.radarr,
                                    onRssSync = {
                                        runAction(
                                            pluginBlock = { pluginClient.triggerRadarrRssSync() },
                                            directBlock = { h -> TvOpsPortalClient.triggerRadarrRssSync(h, config) },
                                        )
                                    },
                                    onSearchMovie = { movieId ->
                                        runAction(
                                            pluginBlock = { pluginClient.triggerRadarrMovieSearch(movieId) },
                                            directBlock = { h -> TvOpsPortalClient.triggerRadarrMovieSearch(h, config, movieId) },
                                        )
                                    },
                                    onOpenSettings = onOpenSettings,
                                )
                                OpsTab.UPS -> OpsUpsTab(
                                    ups = snap.ups,
                                    usingPlugin = usingPlugin,
                                    onOpenSettings = onOpenSettings,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OpsOverviewTab(
    snapshot: OpsSnapshot,
    onSelectTab: (OpsTab) -> Unit,
    onToggleSabPause: (Boolean) -> Unit,
    onSabSpeedLimit: (String) -> Unit,
    onOpenSettings: () -> Unit,
    usingPlugin: Boolean = false,
) {
    val sab = snapshot.sabnzbd
    val son = snapshot.sonarr
    val rad = snapshot.radarr
    val ups = snapshot.ups
    val disabledSubtitle = if (usingPlugin) "Configure in Silo plugin" else "Port set to 0"

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 4 KPI Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OpsKpiCard(
                title = "SABNZBD" + if (sab.version.isNotBlank()) " v${sab.version}" else "",
                value = when {
                    !sab.enabled -> "Disabled"
                    !sab.online -> sab.status
                    sab.paused -> "PAUSED"
                    else -> sab.speedLabel
                },
                endpoint = sab.endpoint,
                subtitle = when {
                    !sab.enabled -> disabledSubtitle
                    !sab.online -> sab.error ?: "Unreachable"
                    else -> "${sab.queueCount} queued · ${sab.diskFreeCompleteGb.roundToInt()} GB free"
                },
                accent = OpsAmber,
                online = sab.online,
                pct = if (!sab.online) 0 else if (sab.paused) 10 else (sab.speedMbps * 2).roundToInt().coerceIn(12, 100),
                onClick = { onSelectTab(OpsTab.SABNZBD) },
                modifier = Modifier.weight(1f),
            )
            OpsKpiCard(
                title = "SONARR" + if (son.version.isNotBlank()) " v${son.version.substringBeforeLast('.')}" else "",
                value = when {
                    !son.enabled -> "Disabled"
                    !son.online -> "Offline"
                    else -> "${son.seriesCount} Series"
                },
                endpoint = son.endpoint,
                subtitle = when {
                    !son.enabled -> disabledSubtitle
                    !son.online -> son.error ?: "Unreachable"
                    else -> "${son.continuingCount} airing · ${son.queueCount} queue"
                },
                accent = OpsBlue,
                online = son.online,
                pct = if (son.online) 88 else 0,
                onClick = { onSelectTab(OpsTab.SONARR) },
                modifier = Modifier.weight(1f),
            )
            OpsKpiCard(
                title = "RADARR" + if (rad.version.isNotBlank()) " v${rad.version.substringBeforeLast('.')}" else "",
                value = when {
                    !rad.enabled -> "Disabled"
                    !rad.online -> "Offline"
                    else -> "${rad.movieCount} Movies"
                },
                endpoint = rad.endpoint,
                subtitle = when {
                    !rad.enabled -> disabledSubtitle
                    !rad.online -> rad.error ?: "Unreachable"
                    else -> "${rad.hasFileCount} on disk · ${rad.missingCount} missing"
                },
                accent = OpsGold,
                online = rad.online,
                pct = if (rad.online && rad.movieCount > 0) ((rad.hasFileCount * 100f) / rad.movieCount).roundToInt() else 0,
                onClick = { onSelectTab(OpsTab.RADARR) },
                modifier = Modifier.weight(1f),
            )
            OpsKpiCard(
                title = "UPS POWER",
                value = when {
                    !ups.enabled -> "Disabled"
                    !ups.online -> "Offline"
                    else -> "${ups.chargePct}% · ${ups.watts}W"
                },
                endpoint = ups.endpoint,
                subtitle = when {
                    !ups.enabled -> disabledSubtitle
                    !ups.online -> ups.error ?: "Unreachable"
                    else -> "${ups.statusLabel} · ${ups.runtimeFormatted}"
                },
                accent = if (ups.onBattery) OpsAmber else OpsGreen,
                online = ups.online,
                pct = if (ups.online) ups.chargePct else 0,
                onClick = { onSelectTab(OpsTab.UPS) },
                modifier = Modifier.weight(1f),
            )
        }

        // Lower 2 columns: Pipeline + Activity
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Left: SABnzbd Live Pipeline
            Box(
                modifier = Modifier
                    .weight(1.15f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(OpsCardBg)
                    .border(1.dp, OpsCardBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "SABNZBD LIVE PIPELINE · ${sab.queueCount} ACTIVE",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                            color = SiloOnSurface,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (sab.online) {
                                OpsPillButton(
                                    label = if (sab.paused) "Resume" else "Pause",
                                    icon = if (sab.paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                    primary = sab.paused,
                                    onClick = { onToggleSabPause(!sab.paused) },
                                )
                            }
                            OpsPillButton(
                                label = "Full Queue",
                                onClick = { onSelectTab(OpsTab.SABNZBD) },
                            )
                        }
                    }

                    if (sab.online && sab.speedHistory.size >= 2) {
                        OpsSparkline(
                            points = sab.speedHistory,
                            lineColor = if (sab.paused) OpsAmber else OpsGreen,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp),
                        )
                    }

                    if (!sab.enabled || !sab.online) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = sab.error ?: "SABnzbd is not reachable at ${sab.endpoint}",
                                    fontSize = 14.sp,
                                    color = OpsMuted,
                                    textAlign = TextAlign.Center,
                                )
                                OpsPillButton(
                                    label = "Configure Port & API Key",
                                    icon = Icons.Filled.Settings,
                                    primary = true,
                                    onClick = onOpenSettings,
                                )
                            }
                        }
                    } else if (sab.queue.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = if (sab.paused) "SABnzbd Queue Paused" else "SABnzbd Idle · Queue Empty",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SiloOnSurface,
                                )
                                Text(
                                    text = "${sab.diskFreeCompleteGb} GB free of ${sab.diskTotalCompleteGb} GB · Ready for Sonarr & Radarr grabs",
                                    fontSize = 12.sp,
                                    color = OpsMuted,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(sab.queue.take(5), key = { it.id }, contentType = { "ops-queue-row" }) { slot ->
                                OpsQueueRow(
                                    title = slot.title,
                                    meta = "${slot.category} · ${slot.sizeLeft} left · ${slot.timeLeft}",
                                    pct = slot.pct,
                                    accent = OpsAmber,
                                )
                            }
                        }
                    }

                    if (sab.online) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "THROTTLE",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.5.sp,
                                color = OpsMuted,
                                modifier = Modifier.padding(end = 4.dp),
                            )
                            val limitIsMax = sab.speedLimit.isBlank() || sab.speedLimit == "0" || sab.speedLimit == "100"
                            OpsPillButton(
                                label = "Max",
                                primary = limitIsMax,
                                onClick = { onSabSpeedLimit("0") },
                            )
                            OpsPillButton(
                                label = "50M",
                                primary = sab.speedLimit == "50M",
                                onClick = { onSabSpeedLimit("50M") },
                            )
                            OpsPillButton(
                                label = "20M",
                                primary = sab.speedLimit == "20M",
                                onClick = { onSabSpeedLimit("20M") },
                            )
                        }
                    }
                }
            }

            // Right: Recent Events
            Box(
                modifier = Modifier
                    .weight(0.85f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(OpsCardBg)
                    .border(1.dp, OpsCardBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "RECENT EVENTS",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        color = SiloOnSurface,
                    )
                    if (snapshot.events.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Configure ports & API keys in Settings → Server to stream live events.",
                                fontSize = 13.sp,
                                color = OpsMuted,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            items(snapshot.events, contentType = { "ops-event-row" }) { ev ->
                                val badgeCol = when (ev.service) {
                                    "SONARR" -> OpsBlue
                                    "RADARR" -> OpsGold
                                    "SABNZBD" -> OpsAmber
                                    else -> OpsGreen
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(OpsInnerBg)
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OpsStatusPill(text = ev.service, accent = badgeCol)
                                    Text(
                                        text = ev.message,
                                        fontSize = 12.sp,
                                        color = SiloOnSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = ev.time,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 9.5.sp,
                                        color = OpsMuted,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OpsSabTab(
    sab: SabStatus,
    showHistory: Boolean,
    onToggleSubView: (Boolean) -> Unit,
    onTogglePause: (Boolean) -> Unit,
    onSpeedLimit: (String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    if (!sab.enabled || !sab.online) {
        OpsEmptyStateCard(
            title = if (!sab.enabled) "SABnzbd Disabled" else "SABnzbd Offline",
            subtitle = "${sab.error ?: "Unable to connect"} (${sab.endpoint})",
            buttonLabel = "Configure SABnzbd in Settings",
            onAction = onOpenSettings,
        )
        return
    }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Controls & Sparkline card
        Box(
            modifier = Modifier
                .width(290.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(16.dp))
                .background(OpsCardBg)
                .border(1.dp, OpsCardBorder, RoundedCornerShape(16.dp))
                .padding(14.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "SABNZBD ${if (sab.version.isNotBlank()) "v${sab.version} · " else ""}${sab.status.uppercase(Locale.US)}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = OpsMuted,
                )
                Text(
                    text = if (sab.paused) "PAUSED" else sab.speedLabel,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    color = if (sab.paused) OpsAmber else SiloOnSurface,
                )
                OpsSparkline(
                    points = sab.speedHistory,
                    lineColor = OpsAmber,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                )
                Text(
                    text = "${sab.sizeLeft} left · ETA ${sab.timeLeft}\nDisk: ${sab.diskFreeCompleteGb} / ${sab.diskTotalCompleteGb} GB free",
                    fontSize = 12.sp,
                    color = SiloSecondaryText,
                    lineHeight = 17.sp,
                )
                OpsPillButton(
                    label = if (sab.paused) "Resume Queue" else "Pause Queue",
                    icon = if (sab.paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    primary = true,
                    onClick = { onTogglePause(!sab.paused) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OpsPillButton(
                        label = "Max",
                        onClick = { onSpeedLimit("0") },
                        modifier = Modifier.weight(1f),
                    )
                    OpsPillButton(
                        label = "75M",
                        onClick = { onSpeedLimit("75M") },
                        modifier = Modifier.weight(1f),
                    )
                    OpsPillButton(
                        label = "35M",
                        onClick = { onSpeedLimit("35M") },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Queue / History list
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(16.dp))
                .background(OpsCardBg)
                .border(1.dp, OpsCardBorder, RoundedCornerShape(16.dp))
                .padding(14.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OpsTabPill(
                            label = "Queue",
                            badge = sab.queueCount.toString(),
                            selected = !showHistory,
                            onClick = { onToggleSubView(false) },
                        )
                        OpsTabPill(
                            label = "History",
                            badge = sab.history.size.toString(),
                            selected = showHistory,
                            onClick = { onToggleSubView(true) },
                        )
                    }
                    Text(
                        text = sab.endpoint,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = OpsMuted,
                    )
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!showHistory) {
                        if (sab.queue.isEmpty()) {
                            item {
                                Text(
                                    text = "No active downloads in queue.",
                                    fontSize = 14.sp,
                                    color = OpsMuted,
                                    modifier = Modifier.padding(top = 24.dp),
                                )
                            }
                        } else {
                            items(sab.queue, key = { it.id }) { slot ->
                                OpsQueueRow(
                                    title = slot.title,
                                    meta = "${slot.category} · ${slot.sizeLeft} / ${slot.size} · ${slot.timeLeft}",
                                    pct = slot.pct,
                                    accent = OpsAmber,
                                )
                            }
                        }
                    } else {
                        items(sab.history, key = { it.id }) { hist ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(OpsInnerBg)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OpsStatusPill(
                                    text = if (hist.ok) "DONE" else "FAIL",
                                    accent = if (hist.ok) OpsGreen else OpsRed,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = hist.title,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SiloOnSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${hist.category} · ${hist.size}" +
                                            if (hist.failMessage.isNotBlank()) " · ${hist.failMessage}" else "",
                                        fontSize = 11.sp,
                                        color = if (hist.ok) OpsMuted else OpsRed,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OpsSonarrTab(
    sonarr: SonarrStatus,
    onRssSync: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    if (!sonarr.enabled || !sonarr.online) {
        OpsEmptyStateCard(
            title = if (!sonarr.enabled) "Sonarr Disabled" else "Sonarr Offline",
            subtitle = "${sonarr.error ?: "Unable to connect"} (${sonarr.endpoint})",
            buttonLabel = "Configure Sonarr in Settings",
            onAction = onOpenSettings,
        )
        return
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(OpsCardBg)
                .border(1.dp, OpsCardBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "SONARR v${sonarr.version}  ·  ${sonarr.seriesCount} Series  ·  ${sonarr.monitoredCount} Monitored  ·  ${sonarr.episodeFileCount} Episode Files",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = SiloOnSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            OpsPillButton(
                label = "RSS Sync",
                icon = Icons.Filled.Sync,
                primary = true,
                onClick = onRssSync,
            )
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Queue + Health
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(OpsCardBg)
                    .border(1.dp, OpsCardBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp),
            ) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Text(
                            text = "QUEUE (${sonarr.queueCount})",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = OpsBlue,
                        )
                    }
                    if (sonarr.queue.isEmpty()) {
                        item {
                            Text(
                                text = "Sonarr queue is empty.",
                                fontSize = 13.sp,
                                color = OpsMuted,
                            )
                        }
                    } else {
                        items(sonarr.queue, key = { it.id }) { q ->
                            OpsQueueRow(
                                title = q.primaryTitle,
                                meta = "${q.secondaryLine} · ${q.quality} · ${q.status}",
                                pct = q.pct,
                                accent = if (q.warning) OpsAmber else OpsBlue,
                            )
                        }
                    }
                    if (sonarr.healthWarnings.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "HEALTH WARNINGS",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = OpsAmber,
                            )
                        }
                        items(sonarr.healthWarnings) { warn ->
                            Text(
                                text = "• $warn",
                                fontSize = 12.sp,
                                color = OpsAmber,
                            )
                        }
                    }
                }
            }

            // Upcoming Airings (14d)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(OpsCardBg)
                    .border(1.dp, OpsCardBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp),
            ) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Text(
                            text = "UPCOMING AIRINGS (14 DAYS)",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = OpsMuted,
                        )
                    }
                    if (sonarr.upcoming.isEmpty()) {
                        item {
                            Text(
                                text = "No upcoming episodes scheduled.",
                                fontSize = 13.sp,
                                color = OpsMuted,
                            )
                        }
                    } else {
                        items(sonarr.upcoming) { ep ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(OpsInnerBg)
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ep.show,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SiloOnSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = ep.episode,
                                        fontSize = 11.5.sp,
                                        color = OpsMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                OpsStatusPill(
                                    text = if (ep.hasFile) "ON DISK" else ep.airDate.take(10),
                                    accent = if (ep.hasFile) OpsGreen else OpsBlue,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OpsRadarrTab(
    radarr: RadarrStatus,
    onRssSync: () -> Unit,
    onSearchMovie: (Int) -> Unit,
    onOpenSettings: () -> Unit,
) {
    if (!radarr.enabled || !radarr.online) {
        OpsEmptyStateCard(
            title = if (!radarr.enabled) "Radarr Disabled" else "Radarr Offline",
            subtitle = "${radarr.error ?: "Unable to connect"} (${radarr.endpoint})",
            buttonLabel = "Configure Radarr in Settings",
            onAction = onOpenSettings,
        )
        return
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(OpsCardBg)
                .border(1.dp, OpsCardBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "RADARR v${radarr.version}  ·  ${radarr.movieCount} Movies  ·  ${radarr.hasFileCount} On Disk  ·  ${radarr.missingCount} Missing",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = SiloOnSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            OpsPillButton(
                label = "RSS Sync",
                icon = Icons.Filled.Sync,
                primary = true,
                onClick = onRssSync,
            )
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Queue
            Box(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(OpsCardBg)
                    .border(1.dp, OpsCardBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp),
            ) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Text(
                            text = "QUEUE (${radarr.queueCount})",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = OpsGold,
                        )
                    }
                    if (radarr.queue.isEmpty()) {
                        item {
                            Text(
                                text = "Radarr queue is empty.",
                                fontSize = 13.sp,
                                color = OpsMuted,
                            )
                        }
                    } else {
                        items(radarr.queue, key = { it.id }) { q ->
                            OpsQueueRow(
                                title = q.primaryTitle,
                                meta = "${q.secondaryLine} · ${q.quality} · ${q.status}",
                                pct = q.pct,
                                accent = OpsGold,
                            )
                        }
                    }
                    if (radarr.healthWarnings.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "HEALTH WARNINGS",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = OpsAmber,
                            )
                        }
                        items(radarr.healthWarnings) { warn ->
                            Text(text = "• $warn", fontSize = 12.sp, color = OpsAmber)
                        }
                    }
                }
            }

            // Missing & Wanted with manual Search action
            Box(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(OpsCardBg)
                    .border(1.dp, OpsCardBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp),
            ) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Text(
                            text = "MISSING & WANTED (${radarr.missingCount})",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = OpsMuted,
                        )
                    }
                    if (radarr.wanted.isEmpty()) {
                        item {
                            Text(
                                text = "All monitored movies are on disk.",
                                fontSize = 13.sp,
                                color = OpsGreen,
                            )
                        }
                    } else {
                        items(radarr.wanted, key = { it.id }) { movie ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(OpsInnerBg)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (movie.year > 0) "${movie.title} (${movie.year})" else movie.title,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SiloOnSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${movie.status}${if (movie.isAvailable) " · Available" else ""}",
                                        fontSize = 11.sp,
                                        color = OpsMuted,
                                    )
                                }
                                OpsPillButton(
                                    label = "Search",
                                    icon = Icons.Filled.Search,
                                    onClick = { onSearchMovie(movie.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OpsUpsTab(
    ups: UpsStatus,
    usingPlugin: Boolean = false,
    onOpenSettings: () -> Unit,
) {
    if (!ups.enabled || !ups.online) {
        OpsEmptyStateCard(
            title = when {
                !ups.enabled && usingPlugin -> "UPS (NUT) Not Configured"
                !ups.enabled -> "UPS Monitor Disabled"
                else -> "UPS Unreachable"
            },
            subtitle = if (usingPlugin) {
                ups.error ?: "Configure UPS (NUT) in Silo Web Admin → Settings → Plugins → Automation dashboards"
            } else {
                "${ups.error ?: "Unable to query NUT"} (${ups.endpoint})"
            },
            buttonLabel = if (usingPlugin) "Server Settings" else "Configure UPS Port in Settings",
            onAction = onOpenSettings,
        )
        return
    }

    val statusColor = if (ups.onBattery) OpsAmber else OpsGreen
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(OpsCardBg)
                .border(1.dp, OpsCardBorder, RoundedCornerShape(16.dp))
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            OpsArcGauge(
                pct = ups.chargePct,
                valueLabel = "${ups.chargePct}%",
                subLabel = "BATTERY",
                arcColor = statusColor,
            )
            OpsArcGauge(
                pct = ups.loadPct,
                valueLabel = "${ups.watts}W",
                subLabel = "${ups.loadPct}% OF ${ups.nominalWatts}W",
                arcColor = SiloPeach,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "${ups.manufacturer} ${ups.model}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = SiloOnSurface,
                    )
                    OpsStatusPill(text = ups.statusLabel, accent = statusColor)
                }
                Text(
                    text = "Estimated runtime: ${ups.runtimeFormatted}  ·  ${ups.driver}",
                    fontSize = 13.5.sp,
                    color = SiloSecondaryText,
                )
                Text(
                    text = "Endpoint: ${ups.endpoint}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = OpsMuted,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OpsUpsDetailTile(
                label = "MAINS INPUT / OUTPUT",
                value = String.format(Locale.US, "%.1f V / %.1f V", ups.inputVoltage, ups.outputVoltage),
                sub = String.format(Locale.US, "Nominal %.0f V AC", ups.nominalVoltage),
                modifier = Modifier.weight(1f),
            )
            OpsUpsDetailTile(
                label = "BATTERY BUS",
                value = String.format(Locale.US, "%.1f V", ups.batteryVoltage),
                sub = "${ups.batteryType} · Nominal ${String.format(Locale.US, "%.0f", ups.batteryVoltageNominal)} V",
                modifier = Modifier.weight(1f),
            )
            OpsUpsDetailTile(
                label = "SHUTDOWN FLOOR",
                value = "${ups.lowChargePct}% / ${ups.lowRuntimeSec / 60}m",
                sub = "Status code: ${ups.statusCode}",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun OpsUpsDetailTile(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(OpsCardBg)
            .border(1.dp, OpsCardBorder, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 9.5.sp,
            color = OpsMuted,
        )
        Text(
            text = value,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = SiloOnSurface,
        )
        Text(
            text = sub,
            fontSize = 12.sp,
            color = SiloSecondaryText,
        )
    }
}

@Composable
private fun OpsArcGauge(
    pct: Int,
    valueLabel: String,
    subLabel: String,
    arcColor: Color,
    size: Dp = 108.dp,
) {
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 8.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = Color.White.copy(alpha = 0.10f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx),
            )
            drawArc(
                color = arcColor,
                startAngle = -90f,
                sweepAngle = 360f * (pct.coerceIn(0, 100) / 100f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = valueLabel,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                color = SiloOnSurface,
            )
            Text(
                text = subLabel,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                color = OpsMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun OpsSparkline(
    points: List<Double>,
    lineColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.drawWithCache {
            val arr = if (points.size >= 2) points else listOf(0.0, 0.0)
            val maxVal = maxOf(10.0, arr.maxOrNull() ?: 10.0)
            val strokePath = Path()
            val fillPath = Path()
            arr.forEachIndexed { idx, value ->
                val x = (idx.toFloat() / (arr.size - 1)) * size.width
                val y = size.height - 4f - ((value.toFloat() / maxVal.toFloat()) * (size.height - 8f))
                if (idx == 0) {
                    strokePath.moveTo(x, y)
                    fillPath.moveTo(x, size.height)
                    fillPath.lineTo(x, y)
                } else {
                    strokePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(size.width, size.height)
            fillPath.close()
            val areaBrush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent),
                startY = 0f,
                endY = size.height,
            )
            val stroke = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            onDrawBehind {
                drawPath(path = fillPath, brush = areaBrush)
                drawPath(path = strokePath, color = lineColor, style = stroke)
            }
        },
    )
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun OpsKpiCard(
    title: String,
    value: String,
    endpoint: String,
    subtitle: String,
    accent: Color,
    online: Boolean,
    pct: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = OpsCardBg,
            contentColor = SiloOnSurface,
            focusedContainerColor = DarkSurfaceElevated,
            focusedContentColor = SiloOnSurface,
            pressedContainerColor = DarkSurfaceElevated,
            pressedContentColor = SiloOnSurface,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, OpsCardBorder), shape = shape),
            focusedBorder = Border(BorderStroke(1.75.dp, FocusedContainer), shape = shape),
            pressedBorder = Border(BorderStroke(1.75.dp, SiloPeach), shape = shape),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
        modifier = modifier.height(106.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.5.sp,
                    color = OpsMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (online) accent else OpsRed),
                )
            }
            Text(
                text = value,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                color = SiloOnSurface,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = endpoint,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.5.sp,
                    color = SiloPeach.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    fontSize = 10.5.sp,
                    color = OpsMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(Color.White.copy(alpha = 0.10f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((pct.coerceIn(0, 100) / 100f))
                            .fillMaxHeight()
                            .background(accent),
                    )
                }
            }
        }
    }
}

@Composable
private fun OpsQueueRow(
    title: String,
    meta: String,
    pct: Int,
    accent: Color,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(OpsInnerBg)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = SiloOnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "$pct%",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        Text(
            text = meta,
            fontSize = 11.sp,
            color = OpsMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(Color.White.copy(alpha = 0.12f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((pct.coerceIn(0, 100) / 100f))
                    .fillMaxHeight()
                    .background(accent),
            )
        }
    }
}

@Composable
private fun OpsEmptyStateCard(
    title: String,
    subtitle: String,
    buttonLabel: String,
    onAction: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(16.dp))
            .background(OpsCardBg)
            .border(1.dp, OpsCardBorder, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = SiloOnSurface,
            )
            Text(
                text = subtitle,
                fontSize = 14.sp,
                color = SiloSecondaryText,
                textAlign = TextAlign.Center,
            )
            OpsPillButton(
                label = buttonLabel,
                icon = Icons.Filled.Settings,
                primary = true,
                onClick = onAction,
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun OpsTabPill(
    label: String,
    badge: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = org.siloserver.silo.tv.ui.theme.SiloOpsButtonShape
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = if (selected) SiloOnSurface else SiloSecondaryText,
            focusedContainerColor = FocusedContainer,
            focusedContentColor = FocusedContent,
            pressedContainerColor = FocusedContainer,
            pressedContentColor = FocusedContent,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border.None,
            focusedBorder = Border(BorderStroke(1.dp, FocusedContainer), shape = shape),
            pressedBorder = Border(BorderStroke(1.dp, SiloPeach), shape = shape),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
        modifier = modifier.height(34.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            ) {
                Text(
                    text = label,
                    fontSize = 12.5.sp,
                    lineHeight = 14.sp,
                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                )
                if (!badge.isNullOrBlank()) {
                    Text(
                        text = badge,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.5.sp,
                        lineHeight = 11.sp,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .height(2.dp)
                    .width(if (selected && !isFocused) 24.dp else 0.dp)
                    .background(SiloPeach),
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun OpsPillButton(
    label: String,
    icon: ImageVector? = null,
    primary: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = org.siloserver.silo.tv.ui.theme.SiloOpsCompactButtonShape
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (primary) FocusedContainer else DarkSurfaceVariant,
            contentColor = if (primary) FocusedContent else SiloOnSurface,
            focusedContainerColor = FocusedContainer,
            focusedContentColor = FocusedContent,
            pressedContainerColor = FocusedContainer,
            pressedContentColor = FocusedContent,
        ),
        border = ClickableSurfaceDefaults.border(
            border = if (primary) Border.None else Border(BorderStroke(1.dp, OpsCardBorder), shape = shape),
            focusedBorder = Border(BorderStroke(1.dp, FocusedContainer), shape = shape),
            pressedBorder = Border(BorderStroke(1.dp, SiloPeach), shape = shape),
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
        modifier = modifier.height(32.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = label,
                fontSize = 12.sp,
                lineHeight = 14.sp,
                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun OpsStatusPill(
    text: String,
    accent: Color,
) {
    val shape = org.siloserver.silo.tv.ui.theme.SiloOpsCompactButtonShape
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(shape)
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent.copy(alpha = 0.42f), shape)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
            color = accent,
            maxLines = 1,
        )
    }
}
