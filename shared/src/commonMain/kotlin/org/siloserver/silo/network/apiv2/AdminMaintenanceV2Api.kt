package org.siloserver.silo.network.apiv2

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.siloserver.silo.network.SiloJson
import org.siloserver.silo.network.TokenManager

data class AdminMaintenanceHttpResult(
    val ok: Boolean,
    val statusCode: Int,
    val bodyText: String,
    val errorMessage: String? = null,
)

/**
 * Silo Server v2 administrative maintenance endpoints used by the TV Settings
 * Server Maintenance pane (admin-only).
 */
class AdminMaintenanceV2Api(
    private val client: HttpClient,
    private val tokenManager: TokenManager,
) {
    suspend fun activeServerUrl(): String? =
        runCatching { tokenManager.getServerUrl()?.trim()?.trimEnd('/')?.takeIf { it.isNotEmpty() } }.getOrNull()

    suspend fun listTasks(): AdminMaintenanceHttpResult = getPath("/api/v2/admin/tasks")

    suspend fun runTask(taskKey: String): AdminMaintenanceHttpResult =
        postPath("/api/v2/admin/tasks/$taskKey/run")

    suspend fun cancelTask(taskKey: String): AdminMaintenanceHttpResult =
        postPath("/api/v2/admin/tasks/$taskKey/cancel")

    suspend fun scanAllLibraries(): AdminMaintenanceHttpResult = postPath("/api/v2/scan")

    suspend fun cancelScan(): AdminMaintenanceHttpResult = postPath("/api/v2/scan/cancel")

    suspend fun listBackups(): AdminMaintenanceHttpResult = getPath("/api/v2/admin/backups")

    suspend fun createBackup(): AdminMaintenanceHttpResult = postPath("/api/v2/admin/backups")

    suspend fun getServerStatus(): AdminMaintenanceHttpResult = getPath("/api/v2/admin/server/status")

    suspend fun restartServer(): AdminMaintenanceHttpResult = postPath("/api/v2/admin/server/restart")

    suspend fun getSystemResources(): AdminMaintenanceHttpResult = getPath("/api/v2/admin/system/resources")

    private suspend fun getPath(path: String): AdminMaintenanceHttpResult =
        wrapResponse(client.get(path))

    private suspend fun postPath(path: String): AdminMaintenanceHttpResult =
        wrapResponse(
            client.post(path) {
                contentType(ContentType.Application.Json)
                setBody("{}")
            },
        )

    private suspend fun wrapResponse(resp: HttpResponse): AdminMaintenanceHttpResult {
        val raw = runCatching { resp.bodyAsText() }.getOrElse { "" }
        return AdminMaintenanceHttpResult(
            ok = resp.status.isSuccess(),
            statusCode = resp.status.value,
            bodyText = raw,
            errorMessage = if (resp.status.isSuccess()) null else parseError(raw),
        )
    }

    private fun parseError(raw: String): String? {
        if (raw.isBlank()) return null
        return runCatching {
            val obj = SiloJson.parseToJsonElement(raw) as? JsonObject ?: return null
            (obj["error"] as? JsonPrimitive)?.contentOrNull
                ?: (obj["detail"] as? JsonPrimitive)?.contentOrNull
                ?: (obj["message"] as? JsonPrimitive)?.contentOrNull
                ?: (obj["title"] as? JsonPrimitive)?.contentOrNull
        }.getOrNull()
    }
}
