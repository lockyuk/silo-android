package org.siloserver.silo.network.apiv2

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import org.siloserver.silo.network.SiloJson
import org.siloserver.silo.network.TokenManager

data class AutomationPluginState(
    val installed: Boolean,
    val installId: String? = null,
    val apiBase: String? = null,
)

data class AutomationPluginHttpResult(
    val ok: Boolean,
    val statusCode: Int,
    val bodyText: String,
    val errorMessage: String? = null,
)

/**
 * Authenticated Ktor transport for Silo's server-side `community.automation`
 * plugin (`/api/v2/plugin-content/plugins/{installId}/api/...`). Mirrors
 * [FanartPluginV2Api] so TLS pinning, local routes, token refresh, and
 * `silo_plugin_access` cookies are handled uniformly in `shared`.
 */
class AutomationPluginV2Api(
    private val client: HttpClient,
    private val tokenManager: TokenManager,
) {
    private val mutex = Mutex()
    private var cachedServerKey: String? = null
    private var cachedState: AutomationPluginState? = null
    private var pluginLaunchCookie: String? = null

    fun clearCache() {
        cachedServerKey = null
        cachedState = null
        pluginLaunchCookie = null
    }

    suspend fun activeServerKey(): String? =
        runCatching { tokenManager.getServerUrl()?.trim()?.trimEnd('/')?.takeIf { it.isNotEmpty() } }.getOrNull()

    suspend fun checkInstalled(forceRefresh: Boolean = false): AutomationPluginState {
        val serverKey = activeServerKey() ?: return AutomationPluginState(installed = false)
        mutex.withLock {
            if (!forceRefresh && cachedServerKey == serverKey && cachedState != null) {
                return cachedState!!
            }
        }

        val adminList = fetchJson("/api/v2/admin/plugins/installations")
        val userList = if (adminList == null) fetchJson("/api/v2/settings/plugins") else null
        val discovered = adminList?.let(::findAutomationPlugin)
            ?: userList?.let(::findAutomationPlugin)
            ?: AutomationPluginState(installed = false)

        mutex.withLock {
            if (cachedServerKey != serverKey) {
                pluginLaunchCookie = null
            }
            cachedServerKey = serverKey
            cachedState = discovered
        }
        return discovered
    }

    suspend fun get(
        apiBase: String,
        subPath: String,
        query: Map<String, String> = emptyMap(),
    ): AutomationPluginHttpResult {
        val urlPath = normalizePluginPath(apiBase, subPath)
        var cookie = ensurePluginLaunchCookie(forceRefresh = false)
        var resp = client.get(urlPath) {
            query.forEach { (k, v) -> parameter(k, v) }
            if (!cookie.isNullOrBlank()) header(HttpHeaders.Cookie, cookie)
        }
        if (resp.status == HttpStatusCode.Unauthorized || resp.status == HttpStatusCode.Forbidden) {
            cookie = ensurePluginLaunchCookie(forceRefresh = true)
            if (!cookie.isNullOrBlank()) {
                resp = client.get(urlPath) {
                    query.forEach { (k, v) -> parameter(k, v) }
                    header(HttpHeaders.Cookie, cookie)
                }
            }
        }
        return toResult(resp)
    }

    suspend fun post(
        apiBase: String,
        subPath: String,
        query: Map<String, String> = emptyMap(),
        jsonBody: JsonObject? = null,
    ): AutomationPluginHttpResult {
        val urlPath = normalizePluginPath(apiBase, subPath)
        var cookie = ensurePluginLaunchCookie(forceRefresh = false)
        var resp = client.post(urlPath) {
            query.forEach { (k, v) -> parameter(k, v) }
            if (jsonBody != null) {
                contentType(ContentType.Application.Json)
                setBody(jsonBody)
            }
            if (!cookie.isNullOrBlank()) header(HttpHeaders.Cookie, cookie)
        }
        if (resp.status == HttpStatusCode.Unauthorized || resp.status == HttpStatusCode.Forbidden) {
            cookie = ensurePluginLaunchCookie(forceRefresh = true)
            if (!cookie.isNullOrBlank()) {
                resp = client.post(urlPath) {
                    query.forEach { (k, v) -> parameter(k, v) }
                    if (jsonBody != null) {
                        contentType(ContentType.Application.Json)
                        setBody(jsonBody)
                    }
                    header(HttpHeaders.Cookie, cookie)
                }
            }
        }
        return toResult(resp)
    }

    private suspend fun toResult(resp: HttpResponse): AutomationPluginHttpResult {
        val raw = runCatching { resp.bodyAsText() }.getOrElse { "" }
        val errMsg = if (resp.status.isSuccess()) {
            null
        } else {
            runCatching {
                val obj = SiloJson.parseToJsonElement(raw) as? JsonObject
                (obj?.get("error") as? JsonPrimitive)?.contentOrNull
                    ?: (obj?.get("detail") as? JsonPrimitive)?.contentOrNull
                    ?: (obj?.get("title") as? JsonPrimitive)?.contentOrNull
            }.getOrNull()
        }
        return AutomationPluginHttpResult(
            ok = resp.status.isSuccess(),
            statusCode = resp.status.value,
            bodyText = raw,
            errorMessage = errMsg,
        )
    }

    private suspend fun ensurePluginLaunchCookie(forceRefresh: Boolean): String? {
        if (!forceRefresh) {
            mutex.withLock {
                pluginLaunchCookie?.let { return it }
            }
        }
        val minted = try {
            val resp = client.post("/api/v2/auth/plugin-launch")
            if (resp.status.isSuccess()) {
                resp.headers.getAll(HttpHeaders.SetCookie)
                    ?.firstNotNullOfOrNull { raw ->
                        val pair = raw.substringBefore(';').trim()
                        pair.takeIf { it.startsWith("silo_plugin_access=", ignoreCase = true) }
                    }
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        if (!minted.isNullOrBlank()) {
            mutex.withLock { pluginLaunchCookie = minted }
        }
        return minted
    }

    private suspend fun fetchJson(path: String): JsonElement? = try {
        val resp = client.get(path)
        if (resp.status.isSuccess()) {
            SiloJson.parseToJsonElement(resp.bodyAsText())
        } else {
            null
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    private fun findAutomationPlugin(root: JsonElement): AutomationPluginState? {
        val list: JsonArray = when (root) {
            is JsonArray -> root
            is JsonObject -> (root["items"] ?: root["installations"] ?: root["plugins"])?.jsonArray ?: return null
            else -> return null
        }
        for (el in list) {
            val obj = el as? JsonObject ?: continue
            val pluginId = (obj["plugin_id"] ?: obj["pluginId"])?.jsonPrimitive?.contentOrNull?.trim()
            if (!pluginId.equals(AUTOMATION_PLUGIN_ID, ignoreCase = true)) continue
            val enabled = obj["enabled"]?.jsonPrimitive?.contentOrNull
            if (enabled != null && enabled.equals("false", ignoreCase = true)) continue
            val id = obj["id"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() } ?: continue
            val routes = obj["routes"] as? JsonArray ?: continue
            val apiRoutePath = routes.firstNotNullOfOrNull { r ->
                val rPath = (r as? JsonObject)?.get("path")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (rPath == "/api" || rPath == "/api/*" || rPath.startsWith("/api/")) rPath else null
            } ?: "/api/*"
            val normalizedApi = apiRoutePath.removeSuffix("/*").trimEnd('/')
            val apiBase = "/api/v2/plugin-content/plugins/${id.encodeURLPathPart()}$normalizedApi"
            return AutomationPluginState(installed = true, installId = id, apiBase = apiBase)
        }
        return null
    }

    private fun normalizePluginPath(apiBase: String, subPath: String): String {
        val base = apiBase.trimEnd('/')
        val rel = if (subPath.startsWith("/")) subPath else "/$subPath"
        return base + rel
    }

    private companion object {
        private const val AUTOMATION_PLUGIN_ID = "community.automation"
    }
}
