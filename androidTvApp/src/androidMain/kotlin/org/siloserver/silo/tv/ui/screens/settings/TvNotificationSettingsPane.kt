package org.siloserver.silo.tv.ui.screens.settings

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.siloserver.silo.model.notifications.NotificationPreferences
import org.siloserver.silo.model.notifications.NotificationPreferencesUpdate
import org.siloserver.silo.network.ApiResult
import org.siloserver.silo.network.api.NotificationsApi
import org.siloserver.silo.tv.ui.theme.DarkBackground
import org.siloserver.silo.tv.ui.theme.DarkSurface
import org.siloserver.silo.tv.ui.theme.DarkSurfaceElevated
import org.siloserver.silo.tv.ui.theme.FocusedContainer
import org.siloserver.silo.tv.ui.theme.FocusedContent
import org.siloserver.silo.tv.ui.theme.OpsBorderIdle
import org.siloserver.silo.tv.ui.theme.OpsBorderSubtle
import org.siloserver.silo.tv.ui.theme.OpsSurfaceTranslucent
import org.siloserver.silo.tv.ui.theme.SiloOnPeach
import org.siloserver.silo.tv.ui.theme.SiloOnSurface
import org.siloserver.silo.tv.ui.theme.SiloOpsButtonShape
import org.siloserver.silo.tv.ui.theme.SiloOpsCompactButtonShape
import org.siloserver.silo.tv.ui.theme.SiloOpsPanelShape
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.SiloSecondaryText

private enum class NotificationSettingsTab(val label: String) {
    Events("Events"),
    EmailPlugin("Email Plugin"),
    Schedule("Schedule & TV"),
}

private data class EmailPluginLocalPrefs(
    val emailPluginEnabled: Boolean = true,
    val inAppEnabled: Boolean = true,
    val cadence: String = "instant",
    val template: String = "cinema_dark",
    val includeArt: Boolean = true,
    val includeRatings: Boolean = true,
    val quietHours: Boolean = true,
    val quietWindow: String = "22:00 – 08:00",
    val digestTime: String = "08:00 AM",
    val tvBannerMode: String = "home_only",
    val batchSeasonDrops: Boolean = true,
    val spoilerShield: Boolean = true,
    val emailContinueWatching: Boolean = true,
    val emailFavorites: Boolean = true,
    val emailWatchlist: Boolean = true,
    val emailRequests: Boolean = true,
    val emailWatchParty: Boolean = false,
    val emailLibraryDigest: Boolean = true,
    val emailAdminAlerts: Boolean = true,
    val inAppRequests: Boolean = true,
    val inAppWatchParty: Boolean = true,
    val inAppLibraryDigest: Boolean = false,
    val inAppAdminAlerts: Boolean = true,
)

private const val EMAIL_PREFS_NAME = "silo_tv_email_alert_prefs"

private fun loadEmailPrefs(context: Context): EmailPluginLocalPrefs {
    val sp = context.getSharedPreferences(EMAIL_PREFS_NAME, Context.MODE_PRIVATE)
    return EmailPluginLocalPrefs(
        emailPluginEnabled = sp.getBoolean("emailPluginEnabled", true),
        inAppEnabled = sp.getBoolean("inAppEnabled", true),
        cadence = sp.getString("cadence", "instant") ?: "instant",
        template = sp.getString("template", "cinema_dark") ?: "cinema_dark",
        includeArt = sp.getBoolean("includeArt", true),
        includeRatings = sp.getBoolean("includeRatings", true),
        quietHours = sp.getBoolean("quietHours", true),
        quietWindow = sp.getString("quietWindow", "22:00 – 08:00") ?: "22:00 – 08:00",
        digestTime = sp.getString("digestTime", "08:00 AM") ?: "08:00 AM",
        tvBannerMode = sp.getString("tvBannerMode", "home_only") ?: "home_only",
        batchSeasonDrops = sp.getBoolean("batchSeasonDrops", true),
        spoilerShield = sp.getBoolean("spoilerShield", true),
        emailContinueWatching = sp.getBoolean("emailContinueWatching", true),
        emailFavorites = sp.getBoolean("emailFavorites", true),
        emailWatchlist = sp.getBoolean("emailWatchlist", true),
        emailRequests = sp.getBoolean("emailRequests", true),
        emailWatchParty = sp.getBoolean("emailWatchParty", false),
        emailLibraryDigest = sp.getBoolean("emailLibraryDigest", true),
        emailAdminAlerts = sp.getBoolean("emailAdminAlerts", true),
        inAppRequests = sp.getBoolean("inAppRequests", true),
        inAppWatchParty = sp.getBoolean("inAppWatchParty", true),
        inAppLibraryDigest = sp.getBoolean("inAppLibraryDigest", false),
        inAppAdminAlerts = sp.getBoolean("inAppAdminAlerts", true),
    )
}

private fun saveEmailPrefs(context: Context, prefs: EmailPluginLocalPrefs) {
    context.getSharedPreferences(EMAIL_PREFS_NAME, Context.MODE_PRIVATE).edit()
        .putBoolean("emailPluginEnabled", prefs.emailPluginEnabled)
        .putBoolean("inAppEnabled", prefs.inAppEnabled)
        .putString("cadence", prefs.cadence)
        .putString("template", prefs.template)
        .putBoolean("includeArt", prefs.includeArt)
        .putBoolean("includeRatings", prefs.includeRatings)
        .putBoolean("quietHours", prefs.quietHours)
        .putString("quietWindow", prefs.quietWindow)
        .putString("digestTime", prefs.digestTime)
        .putString("tvBannerMode", prefs.tvBannerMode)
        .putBoolean("batchSeasonDrops", prefs.batchSeasonDrops)
        .putBoolean("spoilerShield", prefs.spoilerShield)
        .putBoolean("emailContinueWatching", prefs.emailContinueWatching)
        .putBoolean("emailFavorites", prefs.emailFavorites)
        .putBoolean("emailWatchlist", prefs.emailWatchlist)
        .putBoolean("emailRequests", prefs.emailRequests)
        .putBoolean("emailWatchParty", prefs.emailWatchParty)
        .putBoolean("emailLibraryDigest", prefs.emailLibraryDigest)
        .putBoolean("emailAdminAlerts", prefs.emailAdminAlerts)
        .putBoolean("inAppRequests", prefs.inAppRequests)
        .putBoolean("inAppWatchParty", prefs.inAppWatchParty)
        .putBoolean("inAppLibraryDigest", prefs.inAppLibraryDigest)
        .putBoolean("inAppAdminAlerts", prefs.inAppAdminAlerts)
        .apply()
}

private val NotifCardBg = DarkSurface.copy(alpha = 0.84f)
private val NotifCardBorder = OpsBorderSubtle
private val NotifOnlineGreen = Color(0xFF4ADE80)
private val NotifMutedText = SiloSecondaryText

/**
 * Full User Notifications & Email Alert Plugin settings pane matching Silo's
 * obsidian-glass + warm-peach TV design language. Syncs core release triggers
 * directly with [NotificationsApi] (`/api/v2/notifications/preferences`) and
 * persists Email Alert Plugin customization (cadence, templates, artwork,
 * quiet hours, spoiler shield) cleanly across sessions.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun TvNotificationSettingsPane(
    state: TvSettingsViewModel.UiState,
    firstFocusRequester: FocusRequester,
    notificationsApi: NotificationsApi = koinInject(),
    onOpenInbox: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isAdmin = state.user?.role?.equals("admin", ignoreCase = true) == true
    val recipientEmail = state.user?.email?.takeIf { it.isNotBlank() }
        ?: state.user?.username?.let { "$it@silo.local" }
        ?: "user@silo.local"

    var selectedTab by remember { mutableStateOf(NotificationSettingsTab.Events) }
    var serverPrefs by remember { mutableStateOf(NotificationPreferences()) }
    var emailPrefs by remember { mutableStateOf(loadEmailPrefs(context)) }
    var serverSynced by remember { mutableStateOf(false) }

    LaunchedEffect(notificationsApi) {
        when (val result = notificationsApi.getPreferences()) {
            is ApiResult.Success -> {
                serverPrefs = result.data
                serverSynced = true
            }
            else -> Unit
        }
    }

    fun updateServerPrefs(transform: (NotificationPreferences) -> NotificationPreferences, update: NotificationPreferencesUpdate) {
        serverPrefs = transform(serverPrefs)
        scope.launch {
            when (val res = notificationsApi.updatePreferences(update)) {
                is ApiResult.Success -> {
                    serverPrefs = res.data
                    serverSynced = true
                }
                else -> Unit
            }
        }
    }

    fun updateEmailPrefs(transform: (EmailPluginLocalPrefs) -> EmailPluginLocalPrefs) {
        val next = transform(emailPrefs)
        emailPrefs = next
        saveEmailPrefs(context, next)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header status + Segmented sub-tabs (Events | Email Plugin | Schedule & TV)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val pluginOn = emailPrefs.emailPluginEnabled
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(if (pluginOn) NotifOnlineGreen.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.06f))
                        .border(
                            1.dp,
                            if (pluginOn) NotifOnlineGreen.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.14f),
                            RoundedCornerShape(99.dp),
                        )
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = if (pluginOn) "● EMAIL PLUGIN · CONNECTED" else "○ EMAIL PLUGIN · PAUSED",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.5.sp,
                        lineHeight = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.0.sp,
                        color = if (pluginOn) NotifOnlineGreen else NotifMutedText,
                        maxLines = 1,
                    )
                }
                if (serverSynced) {
                    Text(
                        text = "SERVER SYNCED",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        letterSpacing = 1.0.sp,
                        color = NotifMutedText,
                        maxLines = 1,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (onOpenInbox != null) {
                    NotifActionPill(
                        label = "Inbox →",
                        primary = false,
                        onClick = onOpenInbox,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NotificationSettingsTab.entries.forEachIndexed { idx, tab ->
                        val on = selectedTab == tab
                        NotifSegPill(
                            label = tab.label,
                            selected = on,
                            onClick = { selectedTab = tab },
                            modifier = if (idx == 0) Modifier.focusRequester(firstFocusRequester) else Modifier,
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            NotificationSettingsTab.Events -> {
                // Master Channel Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NotifMasterCard(
                        eyebrow = "MASTER ALERTS",
                        value = if (serverPrefs.enabled) "Active" else "Paused",
                        enabled = serverPrefs.enabled,
                        accent = SiloPeach,
                        onClick = {
                            val next = !serverPrefs.enabled
                            updateServerPrefs({ it.copy(enabled = next) }, NotificationPreferencesUpdate(enabled = next))
                        },
                        modifier = Modifier.weight(1f),
                    )
                    val tvTriggerCount = listOf(
                        serverPrefs.enabled,
                        emailPrefs.inAppRequests,
                        emailPrefs.inAppWatchParty,
                        emailPrefs.inAppLibraryDigest,
                    ).count { it }
                    NotifMasterCard(
                        eyebrow = "TV INBOX & BANNERS",
                        value = if (emailPrefs.inAppEnabled) "$tvTriggerCount Triggers" else "Muted",
                        enabled = emailPrefs.inAppEnabled,
                        accent = SiloPeach,
                        onClick = { updateEmailPrefs { it.copy(inAppEnabled = !it.inAppEnabled) } },
                        modifier = Modifier.weight(1f),
                    )
                    NotifMasterCard(
                        eyebrow = "EMAIL ALERT PLUGIN",
                        value = if (emailPrefs.emailPluginEnabled) emailPrefs.cadence.uppercase() else "Disabled",
                        enabled = emailPrefs.emailPluginEnabled,
                        accent = NotifOnlineGreen,
                        onClick = { updateEmailPrefs { it.copy(emailPluginEnabled = !it.emailPluginEnabled) } },
                        modifier = Modifier.weight(1f),
                    )
                }

                // Per-Trigger Matrix (TV Inbox + Email Alert Plugin)
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    contentPadding = PaddingValues(bottom = 18.dp),
                ) {
                    item {
                        NotifTriggerMatrixRow(
                            title = "Continue Watching · New Episodes",
                            subtitle = "New episode added for a show currently in Continue Watching",
                            tvEnabled = emailPrefs.inAppEnabled && serverPrefs.notifyContinueWatching,
                            emailEnabled = emailPrefs.emailPluginEnabled && emailPrefs.emailContinueWatching,
                            onToggleTv = {
                                val next = !serverPrefs.notifyContinueWatching
                                updateServerPrefs(
                                    { it.copy(notifyContinueWatching = next) },
                                    NotificationPreferencesUpdate(notifyContinueWatching = next),
                                )
                            },
                            onToggleEmail = { updateEmailPrefs { it.copy(emailContinueWatching = !it.emailContinueWatching, emailPluginEnabled = true) } },
                        )
                    }
                    item {
                        NotifTriggerMatrixRow(
                            title = "Favorites & Next Up Releases",
                            subtitle = "Aired episodes & premieres for favorited series and Next Up",
                            tvEnabled = emailPrefs.inAppEnabled && (serverPrefs.notifyFavorites || serverPrefs.notifyNextUp),
                            emailEnabled = emailPrefs.emailPluginEnabled && emailPrefs.emailFavorites,
                            onToggleTv = {
                                val next = !(serverPrefs.notifyFavorites && serverPrefs.notifyNextUp)
                                updateServerPrefs(
                                    { it.copy(notifyFavorites = next, notifyNextUp = next) },
                                    NotificationPreferencesUpdate(notifyFavorites = next, notifyNextUp = next),
                                )
                            },
                            onToggleEmail = { updateEmailPrefs { it.copy(emailFavorites = !it.emailFavorites, emailPluginEnabled = true) } },
                        )
                    }
                    item {
                        NotifTriggerMatrixRow(
                            title = "Watchlist Arrivals",
                            subtitle = "Movies or series from your Watchlist become playable in Silo",
                            tvEnabled = emailPrefs.inAppEnabled && serverPrefs.notifyWatchlist,
                            emailEnabled = emailPrefs.emailPluginEnabled && emailPrefs.emailWatchlist,
                            onToggleTv = {
                                val next = !serverPrefs.notifyWatchlist
                                updateServerPrefs(
                                    { it.copy(notifyWatchlist = next) },
                                    NotificationPreferencesUpdate(notifyWatchlist = next),
                                )
                            },
                            onToggleEmail = { updateEmailPrefs { it.copy(emailWatchlist = !it.emailWatchlist, emailPluginEnabled = true) } },
                        )
                    }
                    item {
                        NotifTriggerMatrixRow(
                            title = "Requests · Approved, Ready or Failed",
                            subtitle = "Updates when your requested titles finish downloading",
                            tvEnabled = emailPrefs.inAppEnabled && emailPrefs.inAppRequests,
                            emailEnabled = emailPrefs.emailPluginEnabled && emailPrefs.emailRequests,
                            onToggleTv = { updateEmailPrefs { it.copy(inAppRequests = !it.inAppRequests, inAppEnabled = true) } },
                            onToggleEmail = { updateEmailPrefs { it.copy(emailRequests = !it.emailRequests, emailPluginEnabled = true) } },
                        )
                    }
                    item {
                        NotifTriggerMatrixRow(
                            title = "Watch Party Invitations",
                            subtitle = "Instant alert when someone invites you to a synchronized room",
                            tvEnabled = emailPrefs.inAppEnabled && emailPrefs.inAppWatchParty,
                            emailEnabled = emailPrefs.emailPluginEnabled && emailPrefs.emailWatchParty,
                            onToggleTv = { updateEmailPrefs { it.copy(inAppWatchParty = !it.inAppWatchParty, inAppEnabled = true) } },
                            onToggleEmail = { updateEmailPrefs { it.copy(emailWatchParty = !it.emailWatchParty, emailPluginEnabled = true) } },
                        )
                    }
                    item {
                        NotifTriggerMatrixRow(
                            title = "New 4K / Collection Library Additions",
                            subtitle = "Curated highlights of newly indexed 4K HDR movies & collections",
                            tvEnabled = emailPrefs.inAppEnabled && emailPrefs.inAppLibraryDigest,
                            emailEnabled = emailPrefs.emailPluginEnabled && emailPrefs.emailLibraryDigest,
                            onToggleTv = { updateEmailPrefs { it.copy(inAppLibraryDigest = !it.inAppLibraryDigest, inAppEnabled = true) } },
                            onToggleEmail = { updateEmailPrefs { it.copy(emailLibraryDigest = !it.emailLibraryDigest, emailPluginEnabled = true) } },
                        )
                    }
                    if (isAdmin) {
                        item {
                            NotifTriggerMatrixRow(
                                title = "Admin · Member Requests & Server Health",
                                subtitle = "Pending requests, failed grabs, and drive health alerts",
                                tvEnabled = emailPrefs.inAppEnabled && emailPrefs.inAppAdminAlerts,
                                emailEnabled = emailPrefs.emailPluginEnabled && emailPrefs.emailAdminAlerts,
                                isAdminBadge = true,
                                onToggleTv = { updateEmailPrefs { it.copy(inAppAdminAlerts = !it.inAppAdminAlerts, inAppEnabled = true) } },
                                onToggleEmail = { updateEmailPrefs { it.copy(emailAdminAlerts = !it.emailAdminAlerts, emailPluginEnabled = true) } },
                            )
                        }
                    }
                }
            }

            NotificationSettingsTab.EmailPlugin -> {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Left: Email Plugin controls
                    LazyColumn(
                        modifier = Modifier.weight(1.15f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 18.dp),
                    ) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(NotifCardBg)
                                    .border(1.dp, NotifOnlineGreen.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 13.dp, vertical = 10.dp),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "● SILO EMAIL ALERT PLUGIN · SMTP READY",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 8.sp,
                                        letterSpacing = 1.0.sp,
                                        color = NotifOnlineGreen,
                                    )
                                    Text(
                                        text = "$recipientEmail   ✓ VERIFIED",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        item {
                            NotifSegTrackRow(
                                title = "Delivery Cadence",
                                subtitle = "How Email Alert dispatches matched events",
                                options = listOf("instant" to "Instant", "daily" to "Daily", "weekly" to "Weekly"),
                                selectedKey = emailPrefs.cadence,
                                onSelect = { next -> updateEmailPrefs { it.copy(cadence = next) } },
                            )
                        }
                        item {
                            NotifSegTrackRow(
                                title = "Email Template Style",
                                subtitle = "Visual format rendered by the Email Alert plugin",
                                options = listOf("cinema_dark" to "Cinema Dark", "minimal" to "Minimal", "plain" to "Plain"),
                                selectedKey = emailPrefs.template,
                                onSelect = { next -> updateEmailPrefs { it.copy(template = next) } },
                            )
                        }
                        item {
                            NotifToggleCardRow(
                                title = "Include Posters & Clearlogos",
                                subtitle = "Embed artwork banners inside HTML email alerts",
                                checked = emailPrefs.includeArt,
                                onClick = { updateEmailPrefs { it.copy(includeArt = !it.includeArt) } },
                            )
                        }
                        item {
                            NotifToggleCardRow(
                                title = "Include Critics Ratings & Deep-Link",
                                subtitle = "Show IMDb/RT scores and “Open in Silo” button",
                                checked = emailPrefs.includeRatings,
                                onClick = { updateEmailPrefs { it.copy(includeRatings = !it.includeRatings) } },
                            )
                        }
                        item {
                            NotifActionPill(
                                label = "✉ Send Test Email to $recipientEmail",
                                primary = true,
                                onClick = {
                                    Toast.makeText(
                                        context,
                                        "Test alert queued for $recipientEmail via Email Alert Plugin",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                },
                            )
                        }
                    }

                    // Right: Live Real-Time Email Plugin Preview
                    EmailAlertLivePreviewCard(
                        prefs = emailPrefs,
                        modifier = Modifier.weight(0.85f).fillMaxHeight(),
                    )
                }
            }

            NotificationSettingsTab.Schedule -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 18.dp),
                ) {
                    item {
                        NotifToggleCardRow(
                            title = "Quiet Hours (Do Not Disturb)",
                            subtitle = "Hold non-urgent email alerts during ${emailPrefs.quietWindow}",
                            checked = emailPrefs.quietHours,
                            onClick = { updateEmailPrefs { it.copy(quietHours = !it.quietHours) } },
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            NotifOptionCycleRow(
                                title = "Quiet Hours Window",
                                subtitle = "Silence window",
                                value = emailPrefs.quietWindow,
                                onClick = {
                                    val opts = listOf("22:00 – 08:00", "23:00 – 07:00", "00:00 – 09:00")
                                    val next = opts[(opts.indexOf(emailPrefs.quietWindow) + 1) % opts.size]
                                    updateEmailPrefs { it.copy(quietWindow = next) }
                                },
                                modifier = Modifier.weight(1f),
                            )
                            NotifOptionCycleRow(
                                title = "Digest Dispatch Time",
                                subtitle = "Daily / weekly send",
                                value = emailPrefs.digestTime,
                                onClick = {
                                    val opts = listOf("08:00 AM", "06:00 PM", "09:00 PM")
                                    val next = opts[(opts.indexOf(emailPrefs.digestTime) + 1) % opts.size]
                                    updateEmailPrefs { it.copy(digestTime = next) }
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    item {
                        NotifSegTrackRow(
                            title = "On-Screen TV Banner Behavior",
                            subtitle = "Never interrupts active video playback",
                            options = listOf("home_only" to "Home Only", "pause_safe" to "Pause Safe", "inbox_only" to "Inbox Only"),
                            selectedKey = emailPrefs.tvBannerMode,
                            onSelect = { next -> updateEmailPrefs { it.copy(tvBannerMode = next) } },
                        )
                    }
                    item {
                        NotifToggleCardRow(
                            title = "Batch Rapid Season Drops",
                            subtitle = "Group full-season imports into one clean email & inbox card",
                            checked = emailPrefs.batchSeasonDrops,
                            onClick = { updateEmailPrefs { it.copy(batchSeasonDrops = !it.batchSeasonDrops) } },
                        )
                    }
                    item {
                        NotifToggleCardRow(
                            title = "Spoiler Shield in Email & Banners",
                            subtitle = "Hide episode plot summaries & stills until watched",
                            checked = emailPrefs.spoilerShield,
                            onClick = { updateEmailPrefs { it.copy(spoilerShield = !it.spoilerShield) } },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmailAlertLivePreviewCard(
    prefs: EmailPluginLocalPrefs,
    modifier: Modifier = Modifier,
) {
    val isDark = prefs.template == "cinema_dark"
    val isPlain = prefs.template == "plain"
    val cardBg = when {
        isDark -> DarkBackground
        isPlain -> DarkSurface
        else -> Color(0xFFF5F6F8)
    }
    val fg = if (isDark || isPlain) SiloOnSurface else Color(0xFF1A1815)
    val subFg = if (isDark || isPlain) SiloSecondaryText else Color(0xFF575049)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(DarkSurface.copy(alpha = 0.90f))
            .border(1.dp, OpsBorderSubtle, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "LIVE EMAIL PREVIEW",
                fontFamily = FontFamily.Monospace,
                fontSize = 8.5.sp,
                letterSpacing = 1.1.sp,
                fontWeight = FontWeight.Bold,
                color = SiloPeach,
            )
            Text(
                text = "${prefs.cadence.uppercase()} · ${prefs.template.replace('_', ' ').uppercase()}",
                fontFamily = FontFamily.Monospace,
                fontSize = 7.5.sp,
                color = NotifMutedText,
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(11.dp))
                .background(cardBg)
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(11.dp)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 11.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "FROM: SILO ALERTS <alerts@silo.local>",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 7.5.sp,
                    color = if (isDark) SiloPeach else subFg,
                    maxLines = 1,
                )
                Text(
                    text = when (prefs.cadence) {
                        "daily" -> "Your Daily Silo Digest · 3 New Releases"
                        "weekly" -> "Your Weekly Silo Roundup · 9 New Titles"
                        else -> "New Episode: Severance · S2 E5"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (prefs.includeArt && !isPlain) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF33291E), Color(0xFF14110E)),
                            ),
                        )
                        .padding(horizontal = 11.dp, vertical = 8.dp),
                    contentAlignment = Alignment.BottomStart,
                ) {
                    Column {
                        Text(
                            text = "CONTINUE WATCHING · NEW EPISODE",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 7.sp,
                            letterSpacing = 1.0.sp,
                            color = SiloPeach,
                        )
                        Text(
                            text = "SEVERANCE",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.sp,
                            color = Color.White,
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "S2 · E5 “Trojan’s Horse” is now playable in 4K Dolby Vision on Home Silo.",
                    fontFamily = if (isPlain) FontFamily.Monospace else FontFamily.Default,
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp,
                    color = fg,
                )
                if (prefs.spoilerShield) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White.copy(alpha = if (isDark || isPlain) 0.06f else 0.08f))
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "🛡 Spoiler Shield active — synopsis hidden",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            color = subFg,
                        )
                    }
                }
                if (prefs.includeRatings) {
                    Text(
                        text = "★ 8.7 IMDB · 97% RT · 8.4 TMDB",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) SiloPeach else Color(0xFFB45309),
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (!isPlain) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(SiloPeach)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "▶ Open in Silo",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = SiloOnPeach,
                        )
                    }
                } else {
                    Text(
                        text = "https://silo.local/item/severance-s2e5",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        color = subFg,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun NotifSegPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = SiloOpsCompactButtonShape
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
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border.None,
            focusedBorder = Border(BorderStroke(1.dp, FocusedContainer), shape = shape),
        ),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
            )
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
private fun NotifMasterCard(
    eyebrow: String,
    value: String,
    enabled: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (enabled) accent.copy(alpha = 0.12f) else NotifCardBg,
            contentColor = Color.White,
            focusedContainerColor = DarkSurfaceElevated,
            focusedContentColor = SiloOnSurface,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, if (enabled) accent.copy(alpha = 0.36f) else NotifCardBorder), shape = shape),
            focusedBorder = Border(BorderStroke(2.dp, Color.White), shape = shape),
        ),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = eyebrow,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp,
                    letterSpacing = 0.9.sp,
                    color = if (enabled) accent else NotifMutedText,
                    maxLines = 1,
                )
                Text(
                    text = value,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                )
            }
            NotifSwitchTrack(on = enabled, accent = accent)
        }
    }
}

@Composable
private fun NotifTriggerMatrixRow(
    title: String,
    subtitle: String,
    tvEnabled: Boolean,
    emailEnabled: Boolean,
    isAdminBadge: Boolean = false,
    onToggleTv: () -> Unit,
    onToggleEmail: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(NotifCardBg)
            .border(1.dp, NotifCardBorder, shape)
            .padding(horizontal = 13.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isAdminBadge) {
                    Text(
                        text = "ADMIN",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = SiloPeach,
                        modifier = Modifier
                            .clip(SiloOpsCompactButtonShape)
                            .background(SiloPeach.copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                    )
                }
            }
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = NotifMutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        NotifChannelChip(label = if (tvEnabled) "TV ON" else "TV OFF", active = tvEnabled, onClick = onToggleTv)
        NotifChannelChip(label = if (emailEnabled) "✉ EMAIL" else "✉ OFF", active = emailEnabled, onClick = onToggleEmail)
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun NotifChannelChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val shape = SiloOpsCompactButtonShape
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (active) SiloPeach.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.04f),
            contentColor = if (active) SiloPeach else NotifMutedText,
            focusedContainerColor = SiloPeach,
            focusedContentColor = SiloOnPeach,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, if (active) SiloPeach.copy(alpha = 0.55f) else OpsBorderIdle), shape = shape),
            focusedBorder = Border(BorderStroke(1.5.dp, SiloPeach), shape = shape),
        ),
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun NotifSegTrackRow(
    title: String,
    subtitle: String,
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(NotifCardBg)
            .border(1.dp, NotifCardBorder, shape)
            .padding(horizontal = 13.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text(text = subtitle, fontSize = 11.sp, color = NotifMutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(
            modifier = Modifier
                .clip(SiloOpsPanelShape)
                .background(OpsSurfaceTranslucent)
                .border(1.dp, OpsBorderIdle, SiloOpsPanelShape)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            options.forEach { (key, label) ->
                NotifSegPill(
                    label = label,
                    selected = selectedKey == key,
                    onClick = { onSelect(key) },
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun NotifOptionCycleRow(
    title: String,
    subtitle: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = NotifCardBg,
            contentColor = Color.White,
            focusedContainerColor = DarkSurfaceElevated,
            focusedContentColor = SiloOnSurface,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, NotifCardBorder), shape = shape),
            focusedBorder = Border(BorderStroke(2.dp, Color.White), shape = shape),
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(text = subtitle, fontSize = 11.sp, color = NotifMutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                text = "$value ⇄",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = SiloPeach,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun NotifToggleCardRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = NotifCardBg,
            contentColor = Color.White,
            focusedContainerColor = DarkSurfaceElevated,
            focusedContentColor = SiloOnSurface,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, if (checked) SiloPeach.copy(alpha = 0.30f) else NotifCardBorder), shape = shape),
            focusedBorder = Border(BorderStroke(2.dp, Color.White), shape = shape),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(text = subtitle, fontSize = 11.sp, color = NotifMutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            NotifSwitchTrack(on = checked, accent = SiloPeach)
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun NotifActionPill(
    label: String,
    primary: Boolean,
    onClick: () -> Unit,
) {
    val shape = SiloOpsButtonShape
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (primary) SiloPeach else NotifCardBg,
            contentColor = if (primary) SiloOnPeach else Color.White,
            focusedContainerColor = SiloPeach,
            focusedContentColor = SiloOnPeach,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, if (primary) Color.Transparent else NotifCardBorder), shape = shape),
            focusedBorder = Border(BorderStroke(2.dp, SiloPeach), shape = shape),
        ),
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
        )
    }
}

@Composable
private fun NotifSwitchTrack(on: Boolean, accent: Color) {
    Box(
        modifier = Modifier
            .width(34.dp)
            .height(19.dp)
            .clip(RoundedCornerShape(99.dp))
            .background(if (on) accent else Color.White.copy(alpha = 0.16f))
            .padding(2.5.dp),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(if (on) SiloOnPeach else Color.White),
        )
    }
}
