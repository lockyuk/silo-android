package org.siloserver.silo.tv.data.preferences

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.siloserver.silo.network.ServerRegistry
import org.siloserver.silo.network.httpOrigin
import org.siloserver.silo.network.localroute.LocalRoute
import org.siloserver.silo.network.localroute.LocalRouteRecord
import org.siloserver.silo.network.localroute.LocalRoutes
import org.siloserver.silo.network.localroute.SharedPreferencesLocalRouteStore

/**
 * Port and API-key settings for the admin-only TV Ops Portal.
 * The host/IP is derived automatically from the connected Silo server's local
 * route or saved address so there is no separate server IP field to maintain.
 */
data class TvOpsPortalConfig(
    val sabnzbdPort: Int = DEFAULT_SABNZBD_PORT,
    val sabnzbdApiKey: String = "",
    val sonarrPort: Int = DEFAULT_SONARR_PORT,
    val sonarrApiKey: String = "",
    val radarrPort: Int = DEFAULT_RADARR_PORT,
    val radarrApiKey: String = "",
    val upsPort: Int = DEFAULT_UPS_PORT,
) {
    companion object {
        const val DEFAULT_SABNZBD_PORT = 8080
        const val DEFAULT_SONARR_PORT = 8989
        const val DEFAULT_RADARR_PORT = 7878
        const val DEFAULT_UPS_PORT = 3493
    }
}

class TvOpsPortalPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    private val _config = MutableStateFlow(loadConfig())
    val config: StateFlow<TvOpsPortalConfig> = _config.asStateFlow()

    fun update(transform: (TvOpsPortalConfig) -> TvOpsPortalConfig) {
        val raw = transform(_config.value)
        val sanitized = TvOpsPortalConfig(
            sabnzbdPort = raw.sabnzbdPort.coerceIn(0, 65535),
            sabnzbdApiKey = raw.sabnzbdApiKey.trim(),
            sonarrPort = raw.sonarrPort.coerceIn(0, 65535),
            sonarrApiKey = raw.sonarrApiKey.trim(),
            radarrPort = raw.radarrPort.coerceIn(0, 65535),
            radarrApiKey = raw.radarrApiKey.trim(),
            upsPort = raw.upsPort.coerceIn(0, 65535),
        )
        prefs.edit()
            .putInt(KEY_SABNZBD_PORT, sanitized.sabnzbdPort)
            .putString(KEY_SABNZBD_API_KEY, sanitized.sabnzbdApiKey)
            .putInt(KEY_SONARR_PORT, sanitized.sonarrPort)
            .putString(KEY_SONARR_API_KEY, sanitized.sonarrApiKey)
            .putInt(KEY_RADARR_PORT, sanitized.radarrPort)
            .putString(KEY_RADARR_API_KEY, sanitized.radarrApiKey)
            .putInt(KEY_UPS_PORT, sanitized.upsPort)
            .apply()
        _config.value = sanitized
    }

    private fun loadConfig(): TvOpsPortalConfig = TvOpsPortalConfig(
        sabnzbdPort = prefs.getInt(KEY_SABNZBD_PORT, TvOpsPortalConfig.DEFAULT_SABNZBD_PORT)
            .coerceIn(0, 65535),
        sabnzbdApiKey = prefs.getString(KEY_SABNZBD_API_KEY, "").orEmpty().trim(),
        sonarrPort = prefs.getInt(KEY_SONARR_PORT, TvOpsPortalConfig.DEFAULT_SONARR_PORT)
            .coerceIn(0, 65535),
        sonarrApiKey = prefs.getString(KEY_SONARR_API_KEY, "").orEmpty().trim(),
        radarrPort = prefs.getInt(KEY_RADARR_PORT, TvOpsPortalConfig.DEFAULT_RADARR_PORT)
            .coerceIn(0, 65535),
        radarrApiKey = prefs.getString(KEY_RADARR_API_KEY, "").orEmpty().trim(),
        upsPort = prefs.getInt(KEY_UPS_PORT, TvOpsPortalConfig.DEFAULT_UPS_PORT)
            .coerceIn(0, 65535),
    )

    companion object {
        private const val PREFS_NAME = "silo_tv_ops_portal_prefs"
        private const val KEY_SABNZBD_PORT = "sabnzbd_port"
        private const val KEY_SABNZBD_API_KEY = "sabnzbd_api_key"
        private const val KEY_SONARR_PORT = "sonarr_port"
        private const val KEY_SONARR_API_KEY = "sonarr_api_key"
        private const val KEY_RADARR_PORT = "radarr_port"
        private const val KEY_RADARR_API_KEY = "radarr_api_key"
        private const val KEY_UPS_PORT = "ups_port"
    }
}

fun maskOpsApiKey(key: String): String {
    val trimmed = key.trim()
    return when {
        trimmed.isEmpty() -> "Not set"
        trimmed.length <= 4 -> "••••"
        else -> "••••${trimmed.takeLast(4)}"
    }
}

object TvOpsLocalHostResolver {
    enum class HostSource {
        ACTIVE_LOCAL_ROUTE,
        SAVED_LOCAL_ROUTE,
        ACTIVE_SERVER_URL,
        NONE,
    }

    data class ResolvedOpsHost(
        val host: String?,
        val source: HostSource,
    )

    fun resolve(
        activeLocalRoute: LocalRoute?,
        savedLocalRecord: LocalRouteRecord?,
        activeServerUrl: String?,
    ): ResolvedOpsHost {
        activeLocalRoute?.localOrigin?.host?.takeIf { it.isNotBlank() }?.let { host ->
            return ResolvedOpsHost(host = host, source = HostSource.ACTIVE_LOCAL_ROUTE)
        }
        savedLocalRecord?.lastLocalOrigin?.let(::httpOrigin)?.host?.takeIf { it.isNotBlank() }?.let { host ->
            return ResolvedOpsHost(host = host, source = HostSource.SAVED_LOCAL_ROUTE)
        }
        savedLocalRecord?.localUrl?.let(::httpOrigin)?.host?.takeIf { it.isNotBlank() }?.let { host ->
            return ResolvedOpsHost(host = host, source = HostSource.SAVED_LOCAL_ROUTE)
        }
        activeServerUrl?.let(::httpOrigin)?.host?.takeIf { it.isNotBlank() }?.let { host ->
            return ResolvedOpsHost(host = host, source = HostSource.ACTIVE_SERVER_URL)
        }
        return ResolvedOpsHost(host = null, source = HostSource.NONE)
    }
}

fun resolveActiveOpsHost(
    context: Context,
    serverRegistry: ServerRegistry,
): TvOpsLocalHostResolver.ResolvedOpsHost {
    val activeEntry = serverRegistry.activeEntry.value
    val activeRoute = LocalRoutes.state.active.value
    val savedRecord = activeEntry?.id?.let { entryId ->
        SharedPreferencesLocalRouteStore(context.applicationContext).load(entryId)
    }
    return TvOpsLocalHostResolver.resolve(
        activeLocalRoute = activeRoute,
        savedLocalRecord = savedRecord,
        activeServerUrl = activeEntry?.url,
    )
}
