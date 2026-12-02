package org.siloserver.silo.tv.ui.screens.ops

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import org.siloserver.silo.network.SiloJson
import org.siloserver.silo.network.apiv2.AutomationPluginHttpResult
import org.siloserver.silo.network.apiv2.AutomationPluginV2Api
import org.siloserver.silo.tv.data.preferences.TvOpsPortalConfig

/**
 * TV client wrapper around [AutomationPluginV2Api] that maps `community.automation`
 * responses into [OpsSnapshot] models shared with direct local mode.
 */
class TvOpsPortalPluginClient(
    private val api: AutomationPluginV2Api,
) {
    data class PluginState(
        val installed: Boolean,
        val installId: String? = null,
        val apiBase: String? = null,
    )

    fun clearCache() = api.clearCache()

    suspend fun checkInstalled(forceRefresh: Boolean = false): PluginState {
        val st = api.checkInstalled(forceRefresh)
        return PluginState(
            installed = st.installed,
            installId = st.installId,
            apiBase = st.apiBase,
        )
    }

    suspend fun fetchSummary(
        directFallbackHost: String?,
        directFallbackConfig: TvOpsPortalConfig,
    ): OpsSnapshot? {
        val state = checkInstalled()
        if (!state.installed || state.apiBase.isNullOrBlank()) return null
        val apiBase = state.apiBase
        val serverKey = api.activeServerKey().orEmpty()

        val statusObj = runCatching {
            val res = api.get(apiBase, "/status")
            if (!res.ok) return null
            SiloJson.parseToJsonElement(res.bodyText).asObj()
        }.getOrElse { e ->
            if (e is CancellationException) throw e
            return null
        }

        val sabEnabled = statusObj.bool("sabnzbd") == true
        val sonarrEnabled = statusObj.bool("sonarr") == true
        val radarrEnabled = statusObj.bool("radarr") == true
        val upsPluginEnabled = statusObj.bool("ups") == true

        return coroutineScope {
            val sabDeferred = async {
                if (!sabEnabled) {
                    SabStatus(
                        enabled = false,
                        endpoint = "Silo plugin · SABnzbd",
                        status = "Not configured",
                        error = "Configure SABnzbd in Silo Web Admin → Settings → Plugins → Automation dashboards",
                    )
                } else {
                    fetchPluginSab(apiBase)
                }
            }
            val sonarrDeferred = async {
                if (!sonarrEnabled) {
                    SonarrStatus(
                        enabled = false,
                        endpoint = "Silo plugin · Sonarr",
                        error = "Configure Sonarr in Silo Web Admin → Settings → Plugins → Automation dashboards",
                    )
                } else {
                    fetchPluginSonarr(serverKey, apiBase)
                }
            }
            val radarrDeferred = async {
                if (!radarrEnabled) {
                    RadarrStatus(
                        enabled = false,
                        endpoint = "Silo plugin · Radarr",
                        error = "Configure Radarr in Silo Web Admin → Settings → Plugins → Automation dashboards",
                    )
                } else {
                    fetchPluginRadarr(serverKey, apiBase)
                }
            }
            val upsDeferred = async {
                when {
                    upsPluginEnabled -> {
                        val pluginUps = fetchPluginUps(apiBase)
                        if (!pluginUps.online &&
                            !directFallbackHost.isNullOrBlank() &&
                            directFallbackConfig.upsPort > 0
                        ) {
                            val directUps = TvOpsPortalClient.fetchUpsOnly(
                                directFallbackHost,
                                directFallbackConfig,
                            )
                            if (directUps.online) directUps else pluginUps
                        } else {
                            pluginUps
                        }
                    }
                    !directFallbackHost.isNullOrBlank() && directFallbackConfig.upsPort > 0 ->
                        TvOpsPortalClient.fetchUpsOnly(directFallbackHost, directFallbackConfig)
                    else -> UpsStatus(
                        enabled = false,
                        endpoint = "Silo plugin · UPS",
                        statusLabel = "NOT CONFIGURED",
                        error = "Configure UPS (NUT) in Automation dashboards or Settings → Server",
                    )
                }
            }

            val sab = sabDeferred.await()
            val sonarr = sonarrDeferred.await()
            val radarr = radarrDeferred.await()
            val ups = upsDeferred.await()

            OpsSnapshot(
                host = "Silo plugin",
                timestampLabel = TvOpsPortalClient.formatTimestampNow(),
                sabnzbd = sab,
                sonarr = sonarr,
                radarr = radarr,
                ups = ups,
                events = TvOpsPortalClient.buildOpsEvents(sab, sonarr, radarr, ups),
            )
        }
    }

    suspend fun setSabPaused(pause: Boolean): OpsActionOutcome {
        val state = checkInstalled()
        val apiBase = state.apiBase ?: return OpsActionOutcome(false, "Automation plugin unavailable")
        val action = if (pause) "pause" else "resume"
        return runPostAction(
            successMessage = if (pause) "SABnzbd queue paused" else "SABnzbd queue resumed",
            failureFallback = "Failed to update SABnzbd queue",
        ) {
            api.post(apiBase, "/sabnzbd/$action")
        }
    }

    suspend fun setSabSpeedLimit(limit: String): OpsActionOutcome {
        val state = checkInstalled()
        val apiBase = state.apiBase ?: return OpsActionOutcome(false, "Automation plugin unavailable")
        val label = if (limit == "0" || limit.isBlank()) "Unlimited" else limit
        return runPostAction(
            successMessage = "SABnzbd speed limit set to $label",
            failureFallback = "Failed to set SABnzbd speed limit",
        ) {
            api.post(apiBase, "/sabnzbd/speedlimit", query = mapOf("value" to limit))
        }
    }

    suspend fun triggerSonarrRssSync(): OpsActionOutcome {
        val state = checkInstalled()
        val apiBase = state.apiBase ?: return OpsActionOutcome(false, "Automation plugin unavailable")
        return runPostAction(
            successMessage = "Sonarr RSS sync queued",
            failureFallback = "Sonarr RSS sync failed",
        ) {
            api.post(apiBase, "/sonarr/command", jsonBody = buildJsonObject { put("name", "RssSync") })
        }
    }

    suspend fun triggerRadarrRssSync(): OpsActionOutcome {
        val state = checkInstalled()
        val apiBase = state.apiBase ?: return OpsActionOutcome(false, "Automation plugin unavailable")
        return runPostAction(
            successMessage = "Radarr RSS sync queued",
            failureFallback = "Radarr RSS sync failed",
        ) {
            api.post(apiBase, "/radarr/command", jsonBody = buildJsonObject { put("name", "RssSync") })
        }
    }

    suspend fun triggerRadarrMovieSearch(movieId: Int): OpsActionOutcome {
        val state = checkInstalled()
        val apiBase = state.apiBase ?: return OpsActionOutcome(false, "Automation plugin unavailable")
        return runPostAction(
            successMessage = "Radarr movie search started",
            failureFallback = "Radarr movie search failed",
        ) {
            api.post(
                apiBase = apiBase,
                subPath = "/radarr/command",
                jsonBody = buildJsonObject {
                    put("name", "MoviesSearch")
                    putJsonArray("movieIds") { add(movieId) }
                },
            )
        }
    }

    private suspend fun runPostAction(
        successMessage: String,
        failureFallback: String,
        call: suspend () -> AutomationPluginHttpResult,
    ): OpsActionOutcome = runCatching {
        val res = call()
        if (res.ok) {
            OpsActionOutcome(true, successMessage)
        } else {
            OpsActionOutcome(false, res.errorMessage ?: "HTTP ${res.statusCode}")
        }
    }.getOrElse { e ->
        if (e is CancellationException) throw e
        OpsActionOutcome(false, e.message ?: failureFallback)
    }

    private suspend fun fetchPluginSab(apiBase: String): SabStatus {
        val endpoint = "Silo plugin · SABnzbd"
        return runCatching {
            val qRes = api.get(apiBase, "/sabnzbd/queue")
            if (!qRes.ok) {
                return SabStatus(
                    enabled = true,
                    online = false,
                    endpoint = endpoint,
                    status = "Error",
                    error = qRes.errorMessage ?: "HTTP ${qRes.statusCode}",
                )
            }
            val qRoot = SiloJson.parseToJsonElement(qRes.bodyText).asObj()
            val hRes = api.get(apiBase, "/sabnzbd/history", mapOf("limit" to "10"))
            val hRoot = if (hRes.ok && hRes.bodyText.isNotBlank()) {
                SiloJson.parseToJsonElement(hRes.bodyText).asObj()
            } else {
                JsonObject(emptyMap())
            }
            TvOpsPortalClient.parseSabStatus(endpoint = endpoint, qRoot = qRoot, hRoot = hRoot)
        }.getOrElse { e ->
            if (e is CancellationException) throw e
            SabStatus(
                enabled = true,
                online = false,
                endpoint = endpoint,
                status = "Offline",
                error = e.message ?: "Connection failed",
            )
        }
    }

    private suspend fun fetchPluginSonarr(serverKey: String, apiBase: String): SonarrStatus {
        val endpoint = "Silo plugin · Sonarr"
        val cachePrefix = "plugin-sonarr:$serverKey:$apiBase"
        return runCatching {
            val statusObj = cachedSuspend("$cachePrefix:status", 60_000L) {
                pluginGetJson(apiBase, "/sonarr/system/status").asObj()
            }
            val stats = cachedSuspend("$cachePrefix:series", 30_000L) {
                TvOpsPortalClient.parseSonarrSeriesStats(pluginGetJson(apiBase, "/sonarr/series").asArr())
            }
            val queueRaw = pluginGetJson(
                apiBase,
                "/sonarr/queue",
                mapOf("pageSize" to "12", "includeSeries" to "true", "includeEpisode" to "true"),
            ).asObj()
            val healthArr = cachedSuspend("$cachePrefix:health", 20_000L) {
                pluginGetJson(apiBase, "/sonarr/health").asArr()
            }
            val (start, end) = TvOpsPortalClient.utcCalendarWindow14Days()
            val calArr = cachedSuspend("$cachePrefix:cal", 60_000L) {
                pluginGetJson(
                    apiBase,
                    "/sonarr/calendar",
                    mapOf("start" to start, "end" to end, "includeSeries" to "true"),
                ).asArr()
            }
            val histObj = cachedSuspend("$cachePrefix:hist", 15_000L) {
                pluginGetJson(
                    apiBase,
                    "/sonarr/history",
                    mapOf(
                        "pageSize" to "8",
                        "sortKey" to "date",
                        "sortDirection" to "descending",
                        "includeSeries" to "true",
                        "includeEpisode" to "true",
                    ),
                ).asObj()
            }
            TvOpsPortalClient.parseSonarrStatus(endpoint, statusObj, stats, queueRaw, healthArr, calArr, histObj)
        }.getOrElse { e ->
            if (e is CancellationException) throw e
            SonarrStatus(
                enabled = true,
                online = false,
                endpoint = endpoint,
                error = e.message ?: "Connection failed",
            )
        }
    }

    private suspend fun fetchPluginRadarr(serverKey: String, apiBase: String): RadarrStatus {
        val endpoint = "Silo plugin · Radarr"
        val cachePrefix = "plugin-radarr:$serverKey:$apiBase"
        return runCatching {
            val statusObj = cachedSuspend("$cachePrefix:status", 60_000L) {
                pluginGetJson(apiBase, "/radarr/system/status").asObj()
            }
            val movieStats = cachedSuspend("$cachePrefix:movies", 30_000L) {
                TvOpsPortalClient.parseRadarrMovieStats(pluginGetJson(apiBase, "/radarr/movie").asArr())
            }
            val queueRaw = pluginGetJson(
                apiBase,
                "/radarr/queue",
                mapOf("pageSize" to "12", "includeMovie" to "true"),
            ).asObj()
            val healthArr = cachedSuspend("$cachePrefix:health", 20_000L) {
                pluginGetJson(apiBase, "/radarr/health").asArr()
            }
            val histObj = cachedSuspend("$cachePrefix:hist", 15_000L) {
                pluginGetJson(
                    apiBase,
                    "/radarr/history",
                    mapOf(
                        "pageSize" to "8",
                        "sortKey" to "date",
                        "sortDirection" to "descending",
                        "includeMovie" to "true",
                    ),
                ).asObj()
            }
            TvOpsPortalClient.parseRadarrStatus(endpoint, statusObj, movieStats, queueRaw, healthArr, histObj)
        }.getOrElse { e ->
            if (e is CancellationException) throw e
            RadarrStatus(
                enabled = true,
                online = false,
                endpoint = endpoint,
                error = e.message ?: "Connection failed",
            )
        }
    }

    private suspend fun fetchPluginUps(apiBase: String): UpsStatus {
        val endpoint = "Silo plugin · UPS"
        return runCatching {
            val res = api.get(apiBase, "/ups")
            if (!res.ok) {
                return UpsStatus(
                    enabled = true,
                    online = false,
                    endpoint = endpoint,
                    statusLabel = "OFFLINE",
                    error = res.errorMessage ?: "HTTP ${res.statusCode}",
                )
            }
            val obj = SiloJson.parseToJsonElement(res.bodyText).asObj()
            TvOpsPortalClient.parseUpsJson(endpoint, obj)
        }.getOrElse { e ->
            if (e is CancellationException) throw e
            UpsStatus(
                enabled = true,
                online = false,
                endpoint = endpoint,
                statusLabel = "OFFLINE",
                error = e.message ?: "UPS unreachable",
            )
        }
    }

    private suspend fun pluginGetJson(
        apiBase: String,
        subPath: String,
        query: Map<String, String> = emptyMap(),
    ): JsonElement {
        val res = api.get(apiBase, subPath, query)
        if (!res.ok) {
            throw IllegalStateException(res.errorMessage ?: "HTTP ${res.statusCode}")
        }
        return if (res.bodyText.isBlank()) JsonObject(emptyMap()) else SiloJson.parseToJsonElement(res.bodyText)
    }

    private data class SuspendCacheEntry(val savedAtMs: Long, val value: Any)
    private val cacheMutex = Mutex()
    private val suspendCache = HashMap<String, SuspendCacheEntry>()

    @Suppress("UNCHECKED_CAST")
    private suspend fun <T : Any> cachedSuspend(key: String, ttlMs: Long, loader: suspend () -> T): T {
        val now = System.currentTimeMillis()
        cacheMutex.withLock {
            val hit = suspendCache[key]
            if (hit != null && now - hit.savedAtMs < ttlMs) {
                return hit.value as T
            }
        }
        val fresh = loader()
        cacheMutex.withLock {
            suspendCache[key] = SuspendCacheEntry(now, fresh)
        }
        return fresh
    }
}
