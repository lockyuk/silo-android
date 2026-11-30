package org.siloserver.silo.tv.ui.screens.requests

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.LruCache
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.siloserver.silo.common.ui.components.ThumbhashImage
import org.siloserver.silo.network.SiloOkHttp
import org.siloserver.silo.tv.ui.theme.DarkBackground
import org.siloserver.silo.tv.ui.theme.OpsAmber
import org.siloserver.silo.tv.ui.theme.OpsBorderIdle
import org.siloserver.silo.tv.ui.theme.OpsGreen
import org.siloserver.silo.tv.ui.theme.OpsSurfaceTranslucent
import org.siloserver.silo.tv.ui.theme.SiloOnPeach
import org.siloserver.silo.tv.ui.theme.SiloOpsAlignedPlatformStyle
import org.siloserver.silo.tv.ui.theme.SiloOpsButtonShape
import org.siloserver.silo.tv.ui.theme.SiloPeach
import org.siloserver.silo.tv.ui.theme.SiloPeachBright
import java.util.Locale

data class WatchProviderOffer(
    val displayName: String,
    val shortName: String,
    val iconUrl: String,
    val isIncluded: Boolean,
    val badgeText: String,
    val verb: String,
    val androidTvIntentUri: String?,
    val webUrl: String?,
    val installed: Boolean,
)

object TvWatchProvidersClient {
    private val json = Json { ignoreUnknownKeys = true }
    private val cache = LruCache<String, List<WatchProviderOffer>>(96)
    private const val JUSTWATCH_ENDPOINT = "https://apis.justwatch.com/graphql"
    private const val QUERY = """
        query GetSearchTitles(${'$'}country: Country!, ${'$'}language: Language!, ${'$'}filter: TitleFilter!, ${'$'}first: Int!) {
          popularTitles(country: ${'$'}country, filter: ${'$'}filter, first: ${'$'}first) {
            edges {
              node {
                objectType
                content(country: ${'$'}country, language: ${'$'}language) {
                  title
                  originalReleaseYear
                  externalIds { tmdbId }
                }
                offers(country: ${'$'}country, platform: WEB) {
                  monetizationType
                  presentationType
                  standardWebURL
                  deeplinkURL(platform: ANDROID_TV)
                  package {
                    clearName
                    technicalName
                    icon(profile: S100, format: PNG)
                  }
                }
              }
            }
          }
        }
    """

    suspend fun fetchOffers(
        context: Context,
        title: String,
        mediaType: String,
        tmdbId: Int,
        year: Int?,
    ): List<WatchProviderOffer> {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return emptyList()
        val country = Locale.getDefault().country.takeIf { it.length == 2 }?.uppercase(Locale.US) ?: "GB"
        val cacheKey = "$country:$mediaType:$tmdbId:$cleanTitle"
        cache.get(cacheKey)?.let { return it }

        val offers = withContext(Dispatchers.IO) {
            runCatching {
                val payload = buildJsonObject {
                    put("operationName", "GetSearchTitles")
                    put("query", QUERY)
                    putJsonObject("variables") {
                        put("country", country)
                        put("language", "en")
                        put("first", 6)
                        putJsonObject("filter") {
                            put("searchQuery", cleanTitle)
                        }
                    }
                }.toString()

                val req = Request.Builder()
                    .url(JUSTWATCH_ENDPOINT)
                    .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .header("User-Agent", "Mozilla/5.0")
                    .build()

                val body = SiloOkHttp.imageClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching emptyList()
                    resp.body?.string().orEmpty()
                }
                if (body.isBlank()) return@runCatching emptyList()

                val root = json.parseToJsonElement(body).jsonObject
                val edges = root["data"]?.jsonObject
                    ?.get("popularTitles")?.jsonObject
                    ?.get("edges")?.jsonArray
                    ?: return@runCatching emptyList()

                val isSeries = mediaType.equals("tv", ignoreCase = true) ||
                    mediaType.equals("series", ignoreCase = true)
                val targetObjectType = if (isSeries) "SHOW" else "MOVIE"

                val matchedNode: JsonObject? = edges.mapNotNull { it.jsonObject["node"]?.jsonObject }.firstOrNull { node ->
                    val extTmdb = node["content"]?.jsonObject?.get("externalIds")?.jsonObject?.get("tmdbId")?.jsonPrimitive?.contentOrNull
                    tmdbId > 0 && extTmdb == tmdbId.toString() &&
                        node["objectType"]?.jsonPrimitive?.contentOrNull.equals(targetObjectType, ignoreCase = true)
                } ?: edges.mapNotNull { it.jsonObject["node"]?.jsonObject }.firstOrNull { node ->
                    val content = node["content"]?.jsonObject
                    val nodeTitle = content?.get("title")?.jsonPrimitive?.contentOrNull.orEmpty()
                    val nodeYear = content?.get("originalReleaseYear")?.jsonPrimitive?.contentOrNull?.toIntOrNull()
                    nodeTitle.equals(cleanTitle, ignoreCase = true) &&
                        (year == null || nodeYear == null || kotlin.math.abs(nodeYear - year) <= 1)
                }

                val rawOffers = matchedNode?.get("offers")?.jsonArray ?: return@runCatching emptyList()
                val pm = context.packageManager
                val dedup = LinkedHashMap<String, WatchProviderOffer>()

                rawOffers.forEach { el ->
                    val obj = el.jsonObject
                    val mon = obj["monetizationType"]?.jsonPrimitive?.contentOrNull.orEmpty().uppercase(Locale.US)
                    if (mon !in setOf("FLATRATE", "FREE", "ADS", "RENT", "BUY")) return@forEach
                    val pkgObj = obj["package"]?.jsonObject ?: return@forEach
                    val rawName = pkgObj["clearName"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    if (rawName.isEmpty()) return@forEach
                    val normName = normalizeProviderName(rawName)
                    val iconPath = pkgObj["icon"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    if (iconPath.isBlank()) return@forEach
                    val iconUrl = if (iconPath.startsWith("http")) iconPath else "https://images.justwatch.com$iconPath"
                    val atvUri = obj["deeplinkURL"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    val webUrl = obj["standardWebURL"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    if (atvUri == null && webUrl == null) return@forEach

                    val isIncluded = mon == "FLATRATE" || mon == "FREE" || mon == "ADS"
                    val quality = when (obj["presentationType"]?.jsonPrimitive?.contentOrNull?.uppercase(Locale.US)) {
                        "_4K", "4K" -> "4K"
                        "HD" -> "HD"
                        else -> ""
                    }
                    val badge = when {
                        mon == "FREE" -> "FREE"
                        mon == "ADS" -> "FREE · ADS"
                        isIncluded && quality == "4K" -> "INCLUDED · 4K"
                        isIncluded -> "INCLUDED"
                        mon == "RENT" && quality.isNotEmpty() -> "RENT · $quality"
                        mon == "RENT" -> "RENT"
                        quality.isNotEmpty() -> "BUY · $quality"
                        else -> "BUY"
                    }
                    val verb = when {
                        isIncluded -> "Watch on"
                        mon == "RENT" -> "Rent on"
                        else -> "Buy on"
                    }
                    val installed = isProviderInstalled(pm, normName, atvUri)
                    val existing = dedup[normName]
                    if (existing == null || (isIncluded && !existing.isIncluded) || (isIncluded == existing.isIncluded && quality == "4K" && !existing.badgeText.contains("4K"))) {
                        dedup[normName] = WatchProviderOffer(
                            displayName = normName,
                            shortName = normName,
                            iconUrl = iconUrl,
                            isIncluded = isIncluded,
                            badgeText = badge,
                            verb = verb,
                            androidTvIntentUri = atvUri,
                            webUrl = webUrl,
                            installed = installed,
                        )
                    }
                }

                val all = dedup.values.sortedWith(
                    compareByDescending<WatchProviderOffer> { it.isIncluded }
                        .thenByDescending { it.installed }
                        .thenBy { providerPriority(it.displayName) },
                )
                val included = all.filter { it.isIncluded }
                if (included.size >= 3) included.take(4) else all.take(4)
            }.getOrDefault(emptyList())
        }

        if (offers.isNotEmpty()) {
            cache.put(cacheKey, offers)
        }
        return offers
    }

    private fun normalizeProviderName(raw: String): String = when {
        raw.startsWith("Netflix", ignoreCase = true) -> "Netflix"
        raw.startsWith("Disney", ignoreCase = true) -> "Disney+"
        raw.startsWith("Amazon Prime", ignoreCase = true) -> "Prime Video"
        raw.startsWith("Amazon Video", ignoreCase = true) -> "Prime Video"
        raw.startsWith("Apple TV", ignoreCase = true) -> "Apple TV"
        raw.startsWith("BBC iPlayer", ignoreCase = true) -> "BBC iPlayer"
        raw.startsWith("Paramount", ignoreCase = true) -> "Paramount+"
        raw.startsWith("ITVX", ignoreCase = true) -> "ITVX"
        raw.startsWith("NOW", ignoreCase = true) -> "NOW"
        else -> raw
    }

    private fun providerPriority(name: String): Int = when (name) {
        "Netflix" -> 0
        "Disney+" -> 1
        "Prime Video" -> 2
        "Apple TV" -> 3
        "BBC iPlayer" -> 4
        "NOW" -> 5
        "Paramount+" -> 6
        "ITVX" -> 7
        else -> 10
    }

    private fun candidatePackages(name: String): List<String> = when (name) {
        "Netflix" -> listOf("com.netflix.ninja")
        "Disney+" -> listOf("com.disney.disneyplus")
        "Prime Video" -> listOf("com.amazon.avod", "com.amazon.amazonvideo.livingroom")
        "Apple TV" -> listOf("com.apple.atve.androidtv.appletv", "com.apple.atve.amazon.appletv")
        "BBC iPlayer" -> listOf("com.nvidia.bbciplayer", "uk.co.bbc.iplayer.tv")
        "Rakuten TV" -> listOf("tv.wuaki.apptv")
        else -> emptyList()
    }

    private fun isPackageInstalled(pm: PackageManager, pkg: String): Boolean =
        runCatching { pm.getPackageInfo(pkg, 0); true }.getOrDefault(false)

    private fun isProviderInstalled(pm: PackageManager, name: String, atvUri: String?): Boolean {
        if (candidatePackages(name).any { isPackageInstalled(pm, it) }) return true
        val parsedPkg = atvUri?.let {
            runCatching { Intent.parseUri(it, Intent.URI_INTENT_SCHEME).`package` }.getOrNull()
        }
        return !parsedPkg.isNullOrBlank() && isPackageInstalled(pm, parsedPkg)
    }

    fun launchOffer(context: Context, offer: WatchProviderOffer) {
        val pm = context.packageManager
        // 1. Try native ANDROID_TV intent:// deep link (remapping Prime Video on Fire TV)
        offer.androidTvIntentUri?.let { uriStr ->
            val ok = runCatching {
                val intent = Intent.parseUri(uriStr, Intent.URI_INTENT_SCHEME).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (intent.`package` == "com.amazon.amazonvideo.livingroom" &&
                    !isPackageInstalled(pm, "com.amazon.amazonvideo.livingroom")
                ) {
                    if (isPackageInstalled(pm, "com.amazon.avod")) {
                        intent.setPackage("com.amazon.avod")
                    } else {
                        intent.setPackage(null)
                    }
                }
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (ok) return
        }
        // 2. Fallback to standardWebURL
        offer.webUrl?.let { web ->
            val ok = runCatching {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(web)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (ok) return
        }
        // 3. Fallback to launching the installed provider app directly
        candidatePackages(offer.displayName).firstOrNull { isPackageInstalled(pm, it) }?.let { pkg ->
            runCatching {
                val launch = pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launch)
                }
            }
        }
    }
}

/**
 * Style B inline streaming service pills:
 * - Unfocused: compact circular obsidian-glass official provider icon with
 *   green (Included) / amber (Rent/Buy) rim dot.
 * - Focused: smoothly slides open horizontally (the ONLY button animation) into
 *   a solid Warm Peach (`SiloPeach`) single top-right 45° cut-corner button
 *   matching `+ Request` and `▶ Trailer` identically.
 */
@Composable
internal fun TvWatchProvidersRow(
    offers: List<WatchProviderOffer>,
    onLaunch: (WatchProviderOffer) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (offers.isEmpty()) return
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Subtle 1dp vertical hairline separator after Trailer
        Box(
            modifier = Modifier
                .padding(horizontal = 2.dp)
                .width(1.dp)
                .height(22.dp)
                .background(Color.White.copy(alpha = 0.22f)),
        )
        offers.forEach { offer ->
            WatchProviderSlideButton(
                offer = offer,
                onClick = { onLaunch(offer) },
            )
        }
    }
}

@Composable
private fun WatchProviderSlideButton(
    offer: WatchProviderOffer,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    var isFocused by remember { mutableStateOf(false) }

    val shape = if (isFocused) SiloOpsButtonShape else CircleShape
    val bg = if (isFocused) SiloPeach else OpsSurfaceTranslucent
    val borderColor = if (isFocused) SiloPeachBright else OpsBorderIdle

    Box(
        modifier = Modifier
            .height(38.dp)
            .clip(shape)
            .background(bg, shape)
            .border(1.dp, borderColor, shape)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(
                start = 5.dp,
                end = if (isFocused) 14.dp else 5.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Official circular JustWatch provider icon + rim status dot when collapsed
            Box(modifier = Modifier.size(28.dp)) {
                ThumbhashImage(
                    url = offer.iconUrl,
                    thumbhash = null,
                    contentDescription = offer.displayName,
                    contentScale = ContentScale.Crop,
                    decodeSizePx = 96,
                    crossfadeMillis = 0,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                )
                if (!isFocused) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(DarkBackground)
                            .padding(1.5.dp)
                            .clip(CircleShape)
                            .background(if (offer.isIncluded) OpsGreen else OpsAmber),
                    )
                }
            }

            // ONLY allowed button animation: smooth horizontal slide-open detail on focus
            AnimatedVisibility(
                visible = isFocused,
                enter = expandHorizontally(animationSpec = tween(160)),
                exit = shrinkHorizontally(animationSpec = tween(120)),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Text(
                        text = "${offer.verb} ${offer.displayName}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            platformStyle = SiloOpsAlignedPlatformStyle,
                        ),
                        color = SiloOnPeach,
                        maxLines = 1,
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(SiloOnPeach.copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = offer.badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                platformStyle = SiloOpsAlignedPlatformStyle,
                            ),
                            color = SiloOnPeach,
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = "↗",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            platformStyle = SiloOpsAlignedPlatformStyle,
                        ),
                        color = SiloOnPeach,
                    )
                }
            }
        }
    }
}
