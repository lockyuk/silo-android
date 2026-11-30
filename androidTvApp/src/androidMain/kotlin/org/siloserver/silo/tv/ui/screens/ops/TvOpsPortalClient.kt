package org.siloserver.silo.tv.ui.screens.ops

import androidx.compose.runtime.Immutable
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.siloserver.silo.tv.data.preferences.TvOpsPortalConfig

@Immutable
data class SabSlot(
    val id: String,
    val title: String,
    val category: String,
    val status: String,
    val pct: Int,
    val size: String,
    val sizeLeft: String,
    val timeLeft: String,
)

@Immutable
data class SabHistoryItem(
    val id: String,
    val title: String,
    val category: String,
    val status: String,
    val ok: Boolean,
    val size: String,
    val failMessage: String,
)

@Immutable
data class SabStatus(
    val enabled: Boolean = true,
    val online: Boolean = false,
    val endpoint: String = "",
    val error: String? = null,
    val version: String = "",
    val status: String = "Connecting…",
    val paused: Boolean = false,
    val speedMbps: Double = 0.0,
    val speedLabel: String = "0.0 MB/s",
    val speedLimit: String = "",
    val sizeLeft: String = "0 B",
    val timeLeft: String = "0:00:00",
    val diskFreeCompleteGb: Double = 0.0,
    val diskTotalCompleteGb: Double = 0.0,
    val queueCount: Int = 0,
    val speedHistory: List<Double> = List(16) { 0.0 },
    val queue: List<SabSlot> = emptyList(),
    val history: List<SabHistoryItem> = emptyList(),
)

@Immutable
data class ArrQueueItem(
    val id: Int,
    val primaryTitle: String,
    val secondaryLine: String,
    val quality: String,
    val indexer: String,
    val pct: Int,
    val status: String,
    val timeLeft: String,
    val warning: Boolean = false,
)

@Immutable
data class SonarrUpcomingItem(
    val show: String,
    val episode: String,
    val airDate: String,
    val hasFile: Boolean,
)

@Immutable
data class ArrRecentItem(
    val eventType: String,
    val primaryTitle: String,
    val secondaryLine: String,
    val date: String,
)

@Immutable
data class SonarrStatus(
    val enabled: Boolean = true,
    val online: Boolean = false,
    val endpoint: String = "",
    val error: String? = null,
    val version: String = "",
    val seriesCount: Int = 0,
    val monitoredCount: Int = 0,
    val continuingCount: Int = 0,
    val episodeFileCount: Int = 0,
    val queueCount: Int = 0,
    val healthWarnings: List<String> = emptyList(),
    val queue: List<ArrQueueItem> = emptyList(),
    val upcoming: List<SonarrUpcomingItem> = emptyList(),
    val recent: List<ArrRecentItem> = emptyList(),
)

@Immutable
data class RadarrWantedItem(
    val id: Int,
    val title: String,
    val year: Int,
    val status: String,
    val isAvailable: Boolean,
)

@Immutable
data class RadarrStatus(
    val enabled: Boolean = true,
    val online: Boolean = false,
    val endpoint: String = "",
    val error: String? = null,
    val version: String = "",
    val movieCount: Int = 0,
    val monitoredCount: Int = 0,
    val hasFileCount: Int = 0,
    val missingCount: Int = 0,
    val queueCount: Int = 0,
    val healthWarnings: List<String> = emptyList(),
    val queue: List<ArrQueueItem> = emptyList(),
    val wanted: List<RadarrWantedItem> = emptyList(),
    val recent: List<ArrRecentItem> = emptyList(),
)

@Immutable
data class UpsStatus(
    val enabled: Boolean = true,
    val online: Boolean = false,
    val endpoint: String = "",
    val error: String? = null,
    val manufacturer: String = "UPS",
    val model: String = "Connecting…",
    val driver: String = "",
    val statusCode: String = "",
    val statusLabel: String = "CONNECTING",
    val onBattery: Boolean = false,
    val chargePct: Int = 0,
    val loadPct: Int = 0,
    val watts: Int = 0,
    val nominalWatts: Int = 0,
    val runtimeFormatted: String = "—",
    val inputVoltage: Double = 0.0,
    val outputVoltage: Double = 0.0,
    val nominalVoltage: Double = 230.0,
    val batteryVoltage: Double = 0.0,
    val batteryVoltageNominal: Double = 12.0,
    val batteryType: String = "PbAcid",
    val lowChargePct: Int = 15,
    val lowRuntimeSec: Int = 300,
)

@Immutable
data class OpsEvent(
    val service: String,
    val isWarn: Boolean,
    val isOk: Boolean,
    val message: String,
    val time: String,
)

@Immutable
data class OpsSnapshot(
    val host: String,
    val timestampLabel: String,
    val sabnzbd: SabStatus,
    val sonarr: SonarrStatus,
    val radarr: RadarrStatus,
    val ups: UpsStatus,
    val events: List<OpsEvent>,
)

data class OpsActionOutcome(
    val ok: Boolean,
    val message: String,
)

object TvOpsPortalClient {
    private const val HTTP_TIMEOUT_MS = 3500
    private const val NUT_TIMEOUT_MS = 2500

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.US)
        .withZone(ZoneId.systemDefault())
    private val utcIsoFormatter = DateTimeFormatter.ISO_INSTANT

    private data class CacheEntry(val savedAtMs: Long, val value: Any)
    private val cacheLock = Any()
    private val slowCache = HashMap<String, CacheEntry>()
    private val sabSpeedHistory = ArrayDeque<Double>(16).apply {
        repeat(16) { add(0.0) }
    }

    suspend fun fetchUpsOnly(host: String, config: TvOpsPortalConfig): UpsStatus =
        withContext(Dispatchers.IO) { fetchUps(host, config) }

    internal fun formatTimestampNow(): String = timeFormatter.format(Instant.now())

    internal fun utcCalendarWindow14Days(): Pair<String, String> {
        val now = Instant.now()
        return utcIsoFormatter.format(now) to utcIsoFormatter.format(now.plus(14, ChronoUnit.DAYS))
    }

    suspend fun fetchSummary(host: String, config: TvOpsPortalConfig): OpsSnapshot =
        withContext(Dispatchers.IO) {
            coroutineScope {
                val sabDeferred = async { fetchSab(host, config) }
                val sonarrDeferred = async { fetchSonarr(host, config) }
                val radarrDeferred = async { fetchRadarr(host, config) }
                val upsDeferred = async { fetchUps(host, config) }

                val sab = sabDeferred.await()
                val sonarr = sonarrDeferred.await()
                val radarr = radarrDeferred.await()
                val ups = upsDeferred.await()

                OpsSnapshot(
                    host = host,
                    timestampLabel = formatTimestampNow(),
                    sabnzbd = sab,
                    sonarr = sonarr,
                    radarr = radarr,
                    ups = ups,
                    events = buildOpsEvents(sab, sonarr, radarr, ups),
                )
            }
        }

    suspend fun setSabPaused(
        host: String,
        config: TvOpsPortalConfig,
        pause: Boolean,
    ): OpsActionOutcome = withContext(Dispatchers.IO) {
        if (config.sabnzbdPort <= 0) {
            return@withContext OpsActionOutcome(false, "SABnzbd is disabled (port 0)")
        }
        val key = config.sabnzbdApiKey.trim()
        if (key.isEmpty()) {
            return@withContext OpsActionOutcome(false, "Add SABnzbd API key in Settings → Server")
        }
        val mode = if (pause) "pause" else "resume"
        runCatching {
            val encodedKey = URLEncoder.encode(key, StandardCharsets.UTF_8.name())
            httpGetJson("http://$host:${config.sabnzbdPort}/api?mode=$mode&output=json&apikey=$encodedKey")
            OpsActionOutcome(true, if (pause) "SABnzbd queue paused" else "SABnzbd queue resumed")
        }.getOrElse { err ->
            OpsActionOutcome(false, err.message ?: "Failed to update SABnzbd queue")
        }
    }

    suspend fun setSabSpeedLimit(
        host: String,
        config: TvOpsPortalConfig,
        limit: String,
    ): OpsActionOutcome = withContext(Dispatchers.IO) {
        if (config.sabnzbdPort <= 0) {
            return@withContext OpsActionOutcome(false, "SABnzbd is disabled (port 0)")
        }
        val key = config.sabnzbdApiKey.trim()
        if (key.isEmpty()) {
            return@withContext OpsActionOutcome(false, "Add SABnzbd API key in Settings → Server")
        }
        runCatching {
            val encodedKey = URLEncoder.encode(key, StandardCharsets.UTF_8.name())
            val encodedLimit = URLEncoder.encode(limit, StandardCharsets.UTF_8.name())
            httpGetJson(
                "http://$host:${config.sabnzbdPort}/api?mode=config&name=speedlimit&value=$encodedLimit&output=json&apikey=$encodedKey",
            )
            val label = if (limit == "0" || limit.isBlank()) "Unlimited" else limit
            OpsActionOutcome(true, "SABnzbd speed limit set to $label")
        }.getOrElse { err ->
            OpsActionOutcome(false, err.message ?: "Failed to set SABnzbd speed limit")
        }
    }

    suspend fun triggerSonarrRssSync(
        host: String,
        config: TvOpsPortalConfig,
    ): OpsActionOutcome = withContext(Dispatchers.IO) {
        if (config.sonarrPort <= 0) {
            return@withContext OpsActionOutcome(false, "Sonarr is disabled (port 0)")
        }
        val key = config.sonarrApiKey.trim()
        if (key.isEmpty()) {
            return@withContext OpsActionOutcome(false, "Add Sonarr API key in Settings → Server")
        }
        runCatching {
            httpPostJson(
                url = "http://$host:${config.sonarrPort}/api/v3/command",
                headers = mapOf("X-Api-Key" to key),
                body = """{"name":"RssSync"}""",
            )
            OpsActionOutcome(true, "Sonarr RSS sync queued")
        }.getOrElse { err ->
            OpsActionOutcome(false, err.message ?: "Sonarr RSS sync failed")
        }
    }

    suspend fun triggerRadarrRssSync(
        host: String,
        config: TvOpsPortalConfig,
    ): OpsActionOutcome = withContext(Dispatchers.IO) {
        if (config.radarrPort <= 0) {
            return@withContext OpsActionOutcome(false, "Radarr is disabled (port 0)")
        }
        val key = config.radarrApiKey.trim()
        if (key.isEmpty()) {
            return@withContext OpsActionOutcome(false, "Add Radarr API key in Settings → Server")
        }
        runCatching {
            httpPostJson(
                url = "http://$host:${config.radarrPort}/api/v3/command",
                headers = mapOf("X-Api-Key" to key),
                body = """{"name":"RssSync"}""",
            )
            OpsActionOutcome(true, "Radarr RSS sync queued")
        }.getOrElse { err ->
            OpsActionOutcome(false, err.message ?: "Radarr RSS sync failed")
        }
    }

    suspend fun triggerRadarrMovieSearch(
        host: String,
        config: TvOpsPortalConfig,
        movieId: Int,
    ): OpsActionOutcome = withContext(Dispatchers.IO) {
        if (config.radarrPort <= 0) {
            return@withContext OpsActionOutcome(false, "Radarr is disabled (port 0)")
        }
        val key = config.radarrApiKey.trim()
        if (key.isEmpty()) {
            return@withContext OpsActionOutcome(false, "Add Radarr API key in Settings → Server")
        }
        runCatching {
            httpPostJson(
                url = "http://$host:${config.radarrPort}/api/v3/command",
                headers = mapOf("X-Api-Key" to key),
                body = """{"name":"MoviesSearch","movieIds":[$movieId]}""",
            )
            OpsActionOutcome(true, "Radarr movie search started")
        }.getOrElse { err ->
            OpsActionOutcome(false, err.message ?: "Radarr movie search failed")
        }
    }

    private fun fetchSab(host: String, config: TvOpsPortalConfig): SabStatus {
        val port = config.sabnzbdPort
        if (port <= 0) {
            return SabStatus(enabled = false, endpoint = "Disabled", status = "Disabled")
        }
        val baseUrl = "http://$host:$port"
        val key = config.sabnzbdApiKey.trim()
        if (key.isEmpty()) {
            return SabStatus(
                enabled = true,
                online = false,
                endpoint = baseUrl,
                status = "Key needed",
                error = "Add SABnzbd API key in Settings → Server",
            )
        }
        return runCatching {
            val encodedKey = URLEncoder.encode(key, StandardCharsets.UTF_8.name())
            val qRoot = httpGetJson("$baseUrl/api?mode=queue&output=json&apikey=$encodedKey").asObj()
            if (qRoot.bool("status") == false && !qRoot.str("error").isNullOrBlank()) {
                return SabStatus(
                    enabled = true,
                    online = false,
                    endpoint = baseUrl,
                    status = "Auth error",
                    error = qRoot.str("error"),
                )
            }
            val hRoot = httpGetJson("$baseUrl/api?mode=history&limit=10&output=json&apikey=$encodedKey").asObj()
            parseSabStatus(endpoint = baseUrl, qRoot = qRoot, hRoot = hRoot)
        }.getOrElse { err ->
            SabStatus(
                enabled = true,
                online = false,
                endpoint = baseUrl,
                status = "Offline",
                error = err.message ?: err::class.simpleName ?: "Connection failed",
            )
        }
    }

    internal fun parseSabStatus(
        endpoint: String,
        qRoot: JsonObject,
        hRoot: JsonObject,
    ): SabStatus {
        if (qRoot.bool("status") == false && !qRoot.str("error").isNullOrBlank()) {
            return SabStatus(
                enabled = true,
                online = false,
                endpoint = endpoint,
                status = "Auth error",
                error = qRoot.str("error"),
            )
        }
        val q = qRoot["queue"].asObj()
        val h = hRoot["history"].asObj()

        val kbPerSec = q.num("kbpersec")
        val mbPerSec = ((kbPerSec / 1024.0) * 100.0).roundToInt() / 100.0
        val historyPoints = synchronized(sabSpeedHistory) {
            if (sabSpeedHistory.size >= 16) sabSpeedHistory.removeFirst()
            sabSpeedHistory.addLast(mbPerSec)
            sabSpeedHistory.toList()
        }

        val slots = q["slots"].asArr().take(12).map { el ->
            val s = el.asObj()
            SabSlot(
                id = s.str("nzo_id").orEmpty(),
                title = s.str("filename").orEmpty(),
                category = s.str("cat").orEmpty().ifBlank { "default" }.uppercase(Locale.US),
                status = s.str("status").orEmpty(),
                pct = s.num("percentage").roundToInt().coerceIn(0, 100),
                size = s.str("size").orEmpty(),
                sizeLeft = s.str("sizeleft").orEmpty(),
                timeLeft = s.str("timeleft").orEmpty(),
            )
        }

        val historyItems = h["slots"].asArr().take(8).map { el ->
            val s = el.asObj()
            val st = s.str("status").orEmpty()
            SabHistoryItem(
                id = s.str("nzo_id").orEmpty(),
                title = s.str("name").orEmpty(),
                category = s.str("category").orEmpty().ifBlank { "default" }.uppercase(Locale.US),
                status = st,
                ok = st.equals("Completed", ignoreCase = true),
                size = s.str("size").orEmpty(),
                failMessage = s.str("fail_message").orEmpty(),
            )
        }

        val speedLabel = if (mbPerSec >= 0.1) {
            String.format(Locale.US, "%.1f MB/s", mbPerSec)
        } else {
            "0.0 MB/s"
        }

        return SabStatus(
            enabled = true,
            online = true,
            endpoint = endpoint,
            version = q.str("version").orEmpty(),
            status = q.str("status").orEmpty().ifBlank { "Idle" },
            paused = q.bool("paused") ?: false,
            speedMbps = mbPerSec,
            speedLabel = speedLabel,
            speedLimit = q.str("speedlimit").orEmpty(),
            sizeLeft = q.str("sizeleft").orEmpty().ifBlank { "0 B" },
            timeLeft = q.str("timeleft").orEmpty().ifBlank { "0:00:00" },
            diskFreeCompleteGb = (q.num("diskspace2") * 10.0).roundToInt() / 10.0,
            diskTotalCompleteGb = (q.num("diskspacetotal2") * 10.0).roundToInt() / 10.0,
            queueCount = q.int("noofslots_total", slots.size),
            speedHistory = historyPoints,
            queue = slots,
            history = historyItems,
        )
    }

    internal data class SonarrSeriesStats(
        val total: Int,
        val monitored: Int,
        val continuing: Int,
        val episodeFiles: Int,
    )

    internal fun parseSonarrSeriesStats(arr: JsonArray): SonarrSeriesStats {
        var monitored = 0
        var continuing = 0
        var epFiles = 0
        arr.forEach { el ->
            val o = el.asObj()
            if (o.bool("monitored") == true) monitored++
            if (o.str("status").equals("continuing", ignoreCase = true)) continuing++
            epFiles += o["statistics"].asObj().int("episodeFileCount", 0)
        }
        return SonarrSeriesStats(arr.size, monitored, continuing, epFiles)
    }

    private fun fetchSonarr(host: String, config: TvOpsPortalConfig): SonarrStatus {
        val port = config.sonarrPort
        if (port <= 0) {
            return SonarrStatus(enabled = false, endpoint = "Disabled")
        }
        val baseUrl = "http://$host:$port"
        val key = config.sonarrApiKey.trim()
        if (key.isEmpty()) {
            return SonarrStatus(
                enabled = true,
                online = false,
                endpoint = baseUrl,
                error = "Add Sonarr API key in Settings → Server",
            )
        }
        val headers = mapOf("X-Api-Key" to key)
        val cachePrefix = "sonarr:$host:$port:${key.hashCode()}"
        return runCatching {
            val statusObj = cached("$cachePrefix:status", 60_000L) {
                httpGetJson("$baseUrl/api/v3/system/status", headers).asObj()
            }
            val stats = cached("$cachePrefix:series", 30_000L) {
                parseSonarrSeriesStats(httpGetJson("$baseUrl/api/v3/series", headers, timeoutMs = 5500).asArr())
            }
            val queueRaw = httpGetJson(
                "$baseUrl/api/v3/queue?pageSize=12&includeSeries=true&includeEpisode=true",
                headers,
            ).asObj()
            val healthArr = cached("$cachePrefix:health", 20_000L) {
                httpGetJson("$baseUrl/api/v3/health", headers).asArr()
            }
            val (start, end) = utcCalendarWindow14Days()
            val calArr = cached("$cachePrefix:cal", 60_000L) {
                httpGetJson(
                    "$baseUrl/api/v3/calendar?start=$start&end=$end&includeSeries=true",
                    headers,
                ).asArr()
            }
            val histObj = cached("$cachePrefix:hist", 15_000L) {
                httpGetJson(
                    "$baseUrl/api/v3/history?pageSize=8&sortKey=date&sortDirection=descending&includeSeries=true&includeEpisode=true",
                    headers,
                ).asObj()
            }
            parseSonarrStatus(baseUrl, statusObj, stats, queueRaw, healthArr, calArr, histObj)
        }.getOrElse { err ->
            SonarrStatus(
                enabled = true,
                online = false,
                endpoint = baseUrl,
                error = err.message ?: err::class.simpleName ?: "Connection failed",
            )
        }
    }

    internal fun parseSonarrStatus(
        endpoint: String,
        statusObj: JsonObject,
        stats: SonarrSeriesStats,
        queueRaw: JsonObject,
        healthArr: JsonArray,
        calArr: JsonArray,
        histObj: JsonObject,
    ): SonarrStatus {
        val queue = queueRaw["records"].asArr().map { el ->
            val rec = el.asObj()
            val size = rec.num("size")
            val left = rec.num("sizeleft")
            val pct = if (size > 0.0) (((size - left) / size) * 100.0).roundToInt() else 0
            val ser = rec["series"].asObj()
            val ep = rec["episode"].asObj()
            val sNum = ep.intOrNull("seasonNumber")
            val eNum = ep.intOrNull("episodeNumber")
            val epCode = if (sNum != null && eNum != null) {
                String.format(Locale.US, "S%02dE%02d", sNum, eNum)
            } else {
                ""
            }
            val epTitle = ep.str("title") ?: rec.str("title").orEmpty()
            val warn = rec.str("trackedDownloadStatus").orEmpty().lowercase(Locale.US) in setOf("warning", "error")
            ArrQueueItem(
                id = rec.int("id", 0),
                primaryTitle = ser.str("title") ?: rec.str("title") ?: "Unknown",
                secondaryLine = listOf(epCode, epTitle).filter { it.isNotBlank() }.joinToString(" · "),
                quality = rec["quality"].asObj()["quality"].asObj().str("name").orEmpty(),
                indexer = rec.str("indexer") ?: rec.str("downloadClient").orEmpty(),
                pct = pct.coerceIn(0, 100),
                status = rec.str("trackedDownloadState") ?: rec.str("status") ?: "Queued",
                timeLeft = rec.str("timeleft").orEmpty(),
                warning = warn,
            )
        }

        val upcoming = calArr.take(8).map { el ->
            val ep = el.asObj()
            val ser = ep["series"].asObj()
            val sNum = ep.int("seasonNumber", 0)
            val eNum = ep.int("episodeNumber", 0)
            val code = String.format(Locale.US, "S%02dE%02d", sNum, eNum)
            val epTitle = ep.str("title").orEmpty()
            SonarrUpcomingItem(
                show = ser.str("title") ?: "Unknown",
                episode = listOf(code, epTitle).filter { it.isNotBlank() }.joinToString(" · "),
                airDate = ep.str("airDateUtc") ?: ep.str("airDate").orEmpty(),
                hasFile = ep.bool("hasFile") ?: false,
            )
        }

        val recent = histObj["records"].asArr().take(6).map { el ->
            val rec = el.asObj()
            val ser = rec["series"].asObj()
            val ep = rec["episode"].asObj()
            val sNum = ep.intOrNull("seasonNumber")
            val eNum = ep.intOrNull("episodeNumber")
            val code = if (sNum != null && eNum != null) {
                String.format(Locale.US, "S%02dE%02d", sNum, eNum)
            } else {
                ""
            }
            ArrRecentItem(
                eventType = rec.str("eventType").orEmpty(),
                primaryTitle = ser.str("title").orEmpty().ifBlank { rec.str("sourceTitle").orEmpty() },
                secondaryLine = code.ifBlank { rec.str("sourceTitle").orEmpty() },
                date = rec.str("date").orEmpty(),
            )
        }

        return SonarrStatus(
            enabled = true,
            online = true,
            endpoint = endpoint,
            version = statusObj.str("version").orEmpty(),
            seriesCount = stats.total,
            monitoredCount = stats.monitored,
            continuingCount = stats.continuing,
            episodeFileCount = stats.episodeFiles,
            queueCount = queueRaw.int("totalRecords", queue.size),
            healthWarnings = healthArr.take(5).mapNotNull { it.asObj().str("message")?.takeIf(String::isNotBlank) },
            queue = queue,
            upcoming = upcoming,
            recent = recent,
        )
    }

    internal data class RadarrMovieStats(
        val total: Int,
        val monitored: Int,
        val hasFile: Int,
        val missing: Int,
        val wanted: List<RadarrWantedItem>,
    )

    internal fun parseRadarrMovieStats(arr: JsonArray): RadarrMovieStats {
        var monitored = 0
        var hasFile = 0
        val missing = ArrayList<Pair<String, RadarrWantedItem>>()
        arr.forEach { el ->
            val o = el.asObj()
            val mon = o.bool("monitored") == true
            val has = o.bool("hasFile") == true
            if (mon) monitored++
            if (has) hasFile++
            if (mon && !has) {
                val rawStatus = (o.str("status") ?: "monitored")
                    .replace("inCinemas", "In Cinemas")
                    .replace("released", "Released")
                    .replace("announced", "Announced")
                missing += (o.str("added").orEmpty()) to RadarrWantedItem(
                    id = o.int("id", 0),
                    title = o.str("title").orEmpty(),
                    year = o.int("year", 0),
                    status = rawStatus,
                    isAvailable = o.bool("isAvailable") ?: false,
                )
            }
        }
        val wanted = missing.sortedByDescending { it.first }.take(8).map { it.second }
        return RadarrMovieStats(
            total = arr.size,
            monitored = monitored,
            hasFile = hasFile,
            missing = missing.size,
            wanted = wanted,
        )
    }

    private fun fetchRadarr(host: String, config: TvOpsPortalConfig): RadarrStatus {
        val port = config.radarrPort
        if (port <= 0) {
            return RadarrStatus(enabled = false, endpoint = "Disabled")
        }
        val baseUrl = "http://$host:$port"
        val key = config.radarrApiKey.trim()
        if (key.isEmpty()) {
            return RadarrStatus(
                enabled = true,
                online = false,
                endpoint = baseUrl,
                error = "Add Radarr API key in Settings → Server",
            )
        }
        val headers = mapOf("X-Api-Key" to key)
        val cachePrefix = "radarr:$host:$port:${key.hashCode()}"
        return runCatching {
            val statusObj = cached("$cachePrefix:status", 60_000L) {
                httpGetJson("$baseUrl/api/v3/system/status", headers).asObj()
            }
            val movieStats = cached("$cachePrefix:movies", 30_000L) {
                parseRadarrMovieStats(httpGetJson("$baseUrl/api/v3/movie", headers, timeoutMs = 5500).asArr())
            }
            val queueRaw = httpGetJson(
                "$baseUrl/api/v3/queue?pageSize=12&includeMovie=true",
                headers,
            ).asObj()
            val healthArr = cached("$cachePrefix:health", 20_000L) {
                httpGetJson("$baseUrl/api/v3/health", headers).asArr()
            }
            val histObj = cached("$cachePrefix:hist", 15_000L) {
                httpGetJson(
                    "$baseUrl/api/v3/history?pageSize=8&sortKey=date&sortDirection=descending&includeMovie=true",
                    headers,
                ).asObj()
            }
            parseRadarrStatus(baseUrl, statusObj, movieStats, queueRaw, healthArr, histObj)
        }.getOrElse { err ->
            RadarrStatus(
                enabled = true,
                online = false,
                endpoint = baseUrl,
                error = err.message ?: err::class.simpleName ?: "Connection failed",
            )
        }
    }

    internal fun parseRadarrStatus(
        endpoint: String,
        statusObj: JsonObject,
        movieStats: RadarrMovieStats,
        queueRaw: JsonObject,
        healthArr: JsonArray,
        histObj: JsonObject,
    ): RadarrStatus {
        val queue = queueRaw["records"].asArr().map { el ->
            val rec = el.asObj()
            val size = rec.num("size")
            val left = rec.num("sizeleft")
            val pct = if (size > 0.0) (((size - left) / size) * 100.0).roundToInt() else 0
            val mov = rec["movie"].asObj()
            val year = mov.int("year", 0)
            ArrQueueItem(
                id = rec.int("id", 0),
                primaryTitle = mov.str("title") ?: rec.str("title") ?: "Unknown",
                secondaryLine = if (year > 0) year.toString() else "",
                quality = rec["quality"].asObj()["quality"].asObj().str("name").orEmpty(),
                indexer = rec.str("indexer") ?: rec.str("downloadClient").orEmpty(),
                pct = pct.coerceIn(0, 100),
                status = rec.str("trackedDownloadState") ?: rec.str("status") ?: "Queued",
                timeLeft = rec.str("timeleft").orEmpty(),
            )
        }

        val recent = histObj["records"].asArr().take(6).map { el ->
            val rec = el.asObj()
            val mov = rec["movie"].asObj()
            val year = mov.int("year", 0)
            ArrRecentItem(
                eventType = rec.str("eventType").orEmpty(),
                primaryTitle = mov.str("title") ?: rec.str("sourceTitle").orEmpty(),
                secondaryLine = if (year > 0) year.toString() else "",
                date = rec.str("date").orEmpty(),
            )
        }

        return RadarrStatus(
            enabled = true,
            online = true,
            endpoint = endpoint,
            version = statusObj.str("version").orEmpty(),
            movieCount = movieStats.total,
            monitoredCount = movieStats.monitored,
            hasFileCount = movieStats.hasFile,
            missingCount = movieStats.missing,
            queueCount = queueRaw.int("totalRecords", queue.size),
            healthWarnings = healthArr.take(5).mapNotNull { it.asObj().str("message")?.takeIf(String::isNotBlank) },
            queue = queue,
            wanted = movieStats.wanted,
            recent = recent,
        )
    }

    internal fun parseUpsJson(endpoint: String, obj: JsonObject): UpsStatus = UpsStatus(
        enabled = true,
        online = obj.bool("online") ?: true,
        endpoint = endpoint,
        manufacturer = obj.str("manufacturer").orEmpty().ifBlank { "UPS" },
        model = obj.str("model").orEmpty(),
        driver = obj.str("driver").orEmpty(),
        statusCode = obj.str("statusCode").orEmpty(),
        statusLabel = obj.str("statusLabel").orEmpty().ifBlank { "ONLINE" },
        onBattery = obj.bool("onBattery") ?: false,
        chargePct = obj.int("chargePct", 0),
        loadPct = obj.int("loadPct", 0),
        watts = obj.int("watts", 0),
        nominalWatts = obj.int("nominalWatts", 0),
        runtimeFormatted = obj.str("runtimeFormatted").orEmpty().ifBlank { "—" },
        inputVoltage = obj.num("inputVoltage"),
        outputVoltage = obj.num("outputVoltage"),
        nominalVoltage = obj.num("nominalVoltage").let { if (it <= 0.0) 230.0 else it },
        batteryVoltage = obj.num("batteryVoltage"),
        batteryVoltageNominal = obj.num("batteryVoltageNominal").let { if (it <= 0.0) 12.0 else it },
        batteryType = obj.str("batteryType").orEmpty().ifBlank { "PbAcid" },
        lowChargePct = obj.int("lowChargePct", 15),
        lowRuntimeSec = obj.int("lowRuntimeSec", 300),
    )

    private fun fetchUps(host: String, config: TvOpsPortalConfig): UpsStatus {
        val port = config.upsPort
        if (port <= 0) {
            return UpsStatus(enabled = false, endpoint = "Disabled", statusLabel = "DISABLED")
        }
        val endpoint = "$host:$port (NUT)"
        return runCatching {
            val upsListRaw = nutQuery(host, port, "LIST UPS")
            val upsName = upsListRaw.lineSequence()
                .firstOrNull { it.startsWith("UPS ") }
                ?.split(' ', limit = 3)
                ?.getOrNull(1)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: return UpsStatus(
                    enabled = true,
                    online = false,
                    endpoint = endpoint,
                    statusLabel = "NO UPS",
                    error = "No UPS registered in NUT",
                )

            val varsRaw = nutQuery(host, port, "LIST VAR $upsName")
            val prefix = "VAR $upsName "
            val vars = HashMap<String, String>()
            varsRaw.lineSequence().forEach { line ->
                if (line.startsWith(prefix)) {
                    val rest = line.removePrefix(prefix)
                    val spaceIdx = rest.indexOf(' ')
                    if (spaceIdx > 0) {
                        val k = rest.substring(0, spaceIdx).trim()
                        val v = rest.substring(spaceIdx + 1).trim().trim('"')
                        vars[k] = v
                    }
                }
            }

            val charge = (vars["battery.charge"]?.toDoubleOrNull() ?: 0.0).roundToInt()
            val loadPct = (vars["ups.load"]?.toDoubleOrNull() ?: 0.0).roundToInt()
            val nominalWatts = (vars["ups.realpower.nominal"]?.toDoubleOrNull() ?: 0.0).roundToInt()
            val currentWatts = if (nominalWatts > 0) ((nominalWatts * loadPct) / 100.0).roundToInt() else 0
            val runtimeSec = (vars["battery.runtime"]?.toDoubleOrNull() ?: 0.0).roundToInt()
            val statusCode = vars["ups.status"]?.trim().orEmpty().ifEmpty { "UNKNOWN" }
            val tokens = statusCode.split(' ').toSet()
            val onBattery = "OB" in tokens
            val lowBatt = "LB" in tokens
            val statusLabel = when {
                onBattery -> "ON BATTERY"
                lowBatt -> "LOW BATTERY"
                else -> "ONLINE · MAINS"
            }

            UpsStatus(
                enabled = true,
                online = true,
                endpoint = endpoint,
                manufacturer = vars["device.mfr"] ?: vars["ups.mfr"] ?: "UPS",
                model = vars["device.model"] ?: vars["ups.model"] ?: upsName,
                driver = "NUT ${vars["driver.version"].orEmpty()} · ${vars["driver.name"] ?: "usbhid-ups"}".trim(),
                statusCode = statusCode,
                statusLabel = statusLabel,
                onBattery = onBattery,
                chargePct = charge,
                loadPct = loadPct,
                watts = currentWatts,
                nominalWatts = nominalWatts,
                runtimeFormatted = "${runtimeSec / 60}m ${String.format(Locale.US, "%02d", runtimeSec % 60)}s",
                inputVoltage = vars["input.voltage"]?.toDoubleOrNull() ?: 0.0,
                outputVoltage = vars["output.voltage"]?.toDoubleOrNull() ?: 0.0,
                nominalVoltage = vars["input.voltage.nominal"]?.toDoubleOrNull() ?: 230.0,
                batteryVoltage = vars["battery.voltage"]?.toDoubleOrNull() ?: 0.0,
                batteryVoltageNominal = vars["battery.voltage.nominal"]?.toDoubleOrNull() ?: 12.0,
                batteryType = vars["battery.type"]?.ifBlank { "PbAcid" } ?: "PbAcid",
                lowChargePct = (vars["battery.charge.low"]?.toDoubleOrNull() ?: 15.0).roundToInt(),
                lowRuntimeSec = (vars["battery.runtime.low"]?.toDoubleOrNull() ?: 300.0).roundToInt(),
            )
        }.getOrElse { err ->
            UpsStatus(
                enabled = true,
                online = false,
                endpoint = endpoint,
                statusLabel = "OFFLINE",
                error = err.message ?: err::class.simpleName ?: "NUT unreachable",
            )
        }
    }

    internal fun buildOpsEvents(
        sab: SabStatus,
        sonarr: SonarrStatus,
        radarr: RadarrStatus,
        ups: UpsStatus,
    ): List<OpsEvent> {
        val list = ArrayList<OpsEvent>()
        if (ups.online) {
            list += OpsEvent(
                service = "UPS",
                isWarn = ups.onBattery,
                isOk = !ups.onBattery,
                message = "${ups.manufacturer} ${ups.model} ${ups.statusLabel} · ${ups.chargePct}% · ${ups.watts}W (${ups.loadPct}%) · ${ups.inputVoltage.roundToInt()}V",
                time = "LIVE",
            )
        }
        if (sab.online) {
            list += OpsEvent(
                service = "SABNZBD",
                isWarn = false,
                isOk = !sab.paused,
                message = "${sab.status} · ${sab.speedLabel} · ${sab.queueCount} queued · ${sab.diskFreeCompleteGb.roundToInt()} GB free",
                time = "LIVE",
            )
        }
        sonarr.recent.take(4).forEach { r ->
            val label = r.eventType
                .replace("downloadFolderImported", "Imported")
                .replace("episodeFileDeleted", "Replaced")
                .replace("episodeFileRenamed", "Renamed")
                .replace("grabbed", "Grabbed")
            list += OpsEvent(
                service = "SONARR",
                isWarn = false,
                isOk = label.contains("import", ignoreCase = true),
                message = "$label: ${r.primaryTitle} ${r.secondaryLine}".trim(),
                time = r.date.take(16).replace('T', ' '),
            )
        }
        radarr.recent.take(4).forEach { r ->
            val label = r.eventType
                .replace("downloadFolderImported", "Imported")
                .replace("movieFileDeleted", "Replaced")
                .replace("movieFileRenamed", "Renamed")
                .replace("grabbed", "Grabbed")
            val yr = if (r.secondaryLine.isNotBlank()) " (${r.secondaryLine})" else ""
            list += OpsEvent(
                service = "RADARR",
                isWarn = false,
                isOk = label.contains("import", ignoreCase = true),
                message = "$label: ${r.primaryTitle}$yr".trim(),
                time = r.date.take(16).replace('T', ' '),
            )
        }
        return list.take(10)
    }

    private fun nutQuery(host: String, port: Int, command: String): String {
        Socket().use { socket ->
            socket.connect(InetSocketAddress(host, port), NUT_TIMEOUT_MS)
            socket.soTimeout = NUT_TIMEOUT_MS
            val out = socket.getOutputStream()
            out.write("$command\nLOGOUT\n".toByteArray(StandardCharsets.US_ASCII))
            out.flush()
            return socket.getInputStream().bufferedReader(StandardCharsets.UTF_8).readText()
        }
    }

    private fun httpGetJson(
        url: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int = HTTP_TIMEOUT_MS,
    ): JsonElement {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("Accept", "application/json")
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val raw = stream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            if (raw.isBlank()) JsonObject(emptyMap()) else json.parseToJsonElement(raw)
        } finally {
            conn.disconnect()
        }
    }

    private fun httpPostJson(
        url: String,
        headers: Map<String, String> = emptyMap(),
        body: String,
        timeoutMs: Int = HTTP_TIMEOUT_MS,
    ): JsonElement {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Content-Type", "application/json")
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        return try {
            conn.outputStream.use { it.write(body.toByteArray(StandardCharsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val raw = stream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            if (raw.isBlank()) JsonObject(emptyMap()) else json.parseToJsonElement(raw)
        } finally {
            conn.disconnect()
        }
    }

    @Suppress("UNCHECKED_CAST")
    internal fun <T : Any> cached(key: String, ttlMs: Long, loader: () -> T): T {
        val now = System.currentTimeMillis()
        synchronized(cacheLock) {
            val hit = slowCache[key]
            if (hit != null && now - hit.savedAtMs < ttlMs) {
                return hit.value as T
            }
        }
        val fresh = loader()
        synchronized(cacheLock) {
            slowCache[key] = CacheEntry(now, fresh)
        }
        return fresh
    }
}

internal fun JsonElement?.asObj(): JsonObject = (this as? JsonObject) ?: JsonObject(emptyMap())
internal fun JsonElement?.asArr(): JsonArray = (this as? JsonArray) ?: JsonArray(emptyList())

internal fun JsonObject.str(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull

internal fun JsonObject.bool(key: String): Boolean? =
    (this[key] as? JsonPrimitive)?.booleanOrNull
        ?: (this[key] as? JsonPrimitive)?.contentOrNull?.toBooleanStrictOrNull()

internal fun JsonObject.num(key: String): Double {
    val prim = this[key] as? JsonPrimitive ?: return 0.0
    return prim.doubleOrNull ?: prim.contentOrNull?.toDoubleOrNull() ?: 0.0
}

internal fun JsonObject.int(key: String, default: Int = 0): Int {
    val prim = this[key] as? JsonPrimitive ?: return default
    return prim.intOrNull ?: prim.contentOrNull?.toDoubleOrNull()?.roundToInt() ?: default
}

internal fun JsonObject.intOrNull(key: String): Int? {
    val prim = this[key] as? JsonPrimitive ?: return null
    return prim.intOrNull ?: prim.contentOrNull?.toIntOrNull()
}
