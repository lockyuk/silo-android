package org.siloserver.silo.network.apiv2

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.siloserver.silo.network.SiloJson
import org.siloserver.silo.network.TokenManager

data class AdminRequestsHttpResult(
    val ok: Boolean,
    val statusCode: Int,
    val bodyText: String,
    val errorMessage: String? = null,
)

class AdminRequestsV2Api(
    private val client: HttpClient,
    private val tokenManager: TokenManager,
) {
    suspend fun activeServerUrl(): String? =
        runCatching { tokenManager.getServerUrl()?.trim()?.trimEnd('/')?.takeIf { it.isNotEmpty() } }.getOrNull()

    suspend fun listAdminRequests(): AdminRequestsHttpResult {
        val resp = client.get("/api/v2/admin/requests")
        val raw = runCatching { resp.bodyAsText() }.getOrElse { "" }
        return AdminRequestsHttpResult(
            ok = resp.status.isSuccess(),
            statusCode = resp.status.value,
            bodyText = raw,
            errorMessage = if (resp.status.isSuccess()) null else parseError(raw),
        )
    }

    suspend fun performAction(requestId: String, action: String): AdminRequestsHttpResult {
        val resp = client.post("/api/v2/admin/requests/$requestId/$action") {
            contentType(ContentType.Application.Json)
            setBody("{}")
        }
        val raw = runCatching { resp.bodyAsText() }.getOrElse { "" }
        return AdminRequestsHttpResult(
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
