package org.siloserver.silo.network.apiv2

import io.ktor.client.HttpClient
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.readRawBytes
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.siloserver.silo.model.catalog.DisplayRating
import org.siloserver.silo.model.request.RequestAvailability
import org.siloserver.silo.model.request.RequestCastMember
import org.siloserver.silo.model.request.RequestCrewMember
import org.siloserver.silo.model.request.RequestMediaDetail
import org.siloserver.silo.model.request.RequestMediaResult
import org.siloserver.silo.model.request.RequestMediaType
import org.siloserver.silo.model.request.RequestReason
import org.siloserver.silo.model.request.RequestState
import org.siloserver.silo.model.request.RequestVideo
import org.siloserver.silo.network.SiloJson
import org.siloserver.silo.network.TokenManager

/**
 * Resolved fanart.tv clearlogo returned by Silo's installed `community.fanart-tv`
 * plugin over Silo API v2 (`/api/v2/plugin-content/plugins/{installId}/api/...`).
 *
 * When the plugin streams image bytes (`v0.2.1+`), [imageBytes] carries the
 * decoded PNG/JPEG payload fetched with the viewer's Silo auth so unauthenticated
 * image loaders (such as Coil's image client) can render it directly without
 * carrying Silo credentials. [fallbackUrl] carries the upstream `logo_url`.
 */
data class FanartPluginLogo(
    val cacheKey: String,
    val imageBytes: ByteArray? = null,
    val fallbackUrl: String? = null,
) {
    val hasArtwork: Boolean get() = (imageBytes != null && imageBytes.isNotEmpty()) || !fallbackUrl.isNullOrBlank()

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FanartPluginLogo) return false
        return cacheKey == other.cacheKey &&
            fallbackUrl == other.fallbackUrl &&
            (imageBytes?.size ?: -1) == (other.imageBytes?.size ?: -1)
    }

    override fun hashCode(): Int {
        var result = cacheKey.hashCode()
        result = 31 * result + (fallbackUrl?.hashCode() ?: 0)
        result = 31 * result + (imageBytes?.size ?: -1)
        return result
    }
}

data class PluginPersonCreditRole(
    val text: String,
    val episodes: Int = 0,
    val isCrew: Boolean = false,
)

data class PluginPersonCreditItem(
    val tmdbId: Int,
    val mediaType: String,
    val title: String,
    val date: String,
    val year: Int,
    val posterPath: String?,
    val backdropPath: String?,
    val overview: String,
    val voteAverage: Double?,
    val voteCount: Int,
    val popularity: Double,
    val isActing: Boolean,
    val isCrew: Boolean,
    val isSelf: Boolean,
    val roles: List<PluginPersonCreditRole>,
    val contentId: String?,
) {
    val roleSummary: String
        get() = roles.take(2).mapNotNull { role ->
            val epSuffix = if (role.episodes > 0) {
                " (${role.episodes} ${if (role.episodes == 1) "ep" else "eps"})"
            } else {
                ""
            }
            when {
                role.isCrew -> (role.text.ifBlank { "Crew" } + epSuffix).trim()
                role.text.isNotBlank() -> "as ${role.text}$epSuffix"
                epSuffix.isNotBlank() -> epSuffix.trim()
                else -> null
            }
        }.joinToString(" · ")
}

data class PluginPersonProfile(
    val tmdbId: Int,
    val name: String,
    val biography: String?,
    val birthday: String?,
    val deathday: String?,
    val birthplace: String?,
    val department: String?,
    val photoPath: String?,
    val siloPersonId: Long?,
    val credits: List<PluginPersonCreditItem>,
)

/**
 * Discovers and queries the server's `community.fanart-tv` plugin strictly via
 * Silo API v2 endpoints:
 * - Discovery: `GET /api/v2/settings/plugins` and `GET /api/v2/admin/plugins/installations`
 * - Lookup:    `GET /api/v2/plugin-content/plugins/{id}/api/{collection|movie|tv}/{id}?lang=en`
 * - Image:     `GET /api/v2/plugin-content/plugins/{id}{logo_image_path}?lang=en`
 */
class FanartPluginV2Api(
    private val client: HttpClient,
    private val tokenManager: TokenManager,
) {
    private val mutex = Mutex()
    private var discoveredServerKey: String? = null
    private var pluginInstallBase: String? = null     // fanart-tv: "/api/v2/plugin-content/plugins/{id}"
    private var pluginApiBase: String? = null         // fanart-tv: "/api/v2/plugin-content/plugins/{id}/api"
    private var filmographyInstallBase: String? = null // filmography: "/api/v2/plugin-content/plugins/{id}"
    private var filmographyApiBase: String? = null     // filmography: "/api/v2/plugin-content/plugins/{id}/api"
    private var pluginLaunchCookie: String? = null
    private val logoCache = LinkedHashMap<String, FanartPluginLogo?>()
    private val detailCache = LinkedHashMap<String, RequestMediaDetail?>()
    private val titleMetaCache = LinkedHashMap<String, FilmographyTitleMeta?>()
    private val personCache = LinkedHashMap<String, PluginPersonProfile?>()

    private fun <K, V> LinkedHashMap<K, V>.putBounded(key: K, value: V, maxEntries: Int) {
        if (containsKey(key)) remove(key)
        else if (size >= maxEntries) keys.firstOrNull()?.let(::remove)
        put(key, value)
    }

    /**
     * Resolves a Silo person ID (or name fallback) to their TMDB person ID via
     * `community.filmography` (`/api/silo-person/{id}` and `/api/search?q=...`).
     */
    suspend fun resolvePersonTmdbId(
        siloPersonId: Long?,
        fallbackName: String? = null,
    ): Int? {
        val serverKey = activeServerKey() ?: return null
        val discovery = ensureDiscovery(serverKey)
        val filmBase = discovery.filmographyApiBase ?: return null

        if (siloPersonId != null && siloPersonId > 0L) {
            try {
                val resp = pluginGet("$filmBase/silo-person/$siloPersonId")
                if (resp.status.isSuccess()) {
                    val obj = SiloJson.parseToJsonElement(resp.bodyAsText()).jsonObject
                    val id = obj["tmdb_id"]?.jsonPrimitive?.contentOrNull?.trim()?.toIntOrNull()
                    if (id != null && id > 0) return id
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }

        val cleanName = fallbackName?.trim()?.takeIf { it.length >= 2 } ?: return null
        return searchPersonTmdbId(cleanName)
    }

    /**
     * Searches `community.filmography` (`/api/search?q=...`) for a person by name
     * and returns their TMDB person ID when found.
     */
    suspend fun searchPersonTmdbId(name: String): Int? {
        val cleanName = name.trim().takeIf { it.length >= 2 } ?: return null
        val serverKey = activeServerKey() ?: return null
        val discovery = ensureDiscovery(serverKey)
        val filmBase = discovery.filmographyApiBase ?: return null
        return try {
            val resp = pluginGet("$filmBase/search", extraParams = mapOf("q" to cleanName))
            if (!resp.status.isSuccess()) {
                null
            } else {
                val root = SiloJson.parseToJsonElement(resp.bodyAsText()).jsonObject
                val results = root["results"] as? JsonArray ?: return null
                val exact = results.firstNotNullOfOrNull { el ->
                    val obj = el as? JsonObject ?: return@firstNotNullOfOrNull null
                    val rName = obj["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    val rId = obj["id"]?.jsonPrimitive?.intOrNull?.takeIf { it > 0 }
                    if (rId != null && rName.equals(cleanName, ignoreCase = true)) rId else null
                }
                exact ?: (results.firstOrNull() as? JsonObject)?.get("id")?.jsonPrimitive?.intOrNull?.takeIf { it > 0 }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Fetches a person's full TMDB profile + cross-referenced Silo library credits
     * from `community.filmography` (`GET /api/person/{tmdbId}`).
     */
    suspend fun getPersonFilmography(tmdbPersonId: Int): PluginPersonProfile? {
        if (tmdbPersonId <= 0) return null
        val serverKey = activeServerKey() ?: return null
        val key = "$serverKey|person|$tmdbPersonId"
        mutex.withLock {
            if (personCache.containsKey(key)) return personCache[key]
        }
        val discovery = ensureDiscovery(serverKey)
        val filmBase = discovery.filmographyApiBase ?: return null
        val parsed = try {
            val resp = pluginGet("$filmBase/person/$tmdbPersonId")
            if (!resp.status.isSuccess()) {
                null
            } else {
                parseFilmographyPerson(
                    obj = SiloJson.parseToJsonElement(resp.bodyAsText()).jsonObject,
                    fallbackTmdbId = tmdbPersonId,
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        mutex.withLock {
            personCache.putBounded(key, parsed, maxEntries = 64)
        }
        return parsed
    }

    private fun parseFilmographyPerson(
        obj: JsonObject,
        fallbackTmdbId: Int,
    ): PluginPersonProfile? {
        val name = obj["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (name.isEmpty()) return null
        val tmdbId = obj["id"]?.jsonPrimitive?.intOrNull?.takeIf { it > 0 } ?: fallbackTmdbId
        val credits = (obj["credits"] as? JsonArray)?.mapNotNull { el ->
            val cObj = el as? JsonObject ?: return@mapNotNull null
            val cId = cObj["id"]?.jsonPrimitive?.intOrNull?.takeIf { it > 0 } ?: return@mapNotNull null
            val cTitle = cObj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (cTitle.isEmpty()) return@mapNotNull null
            val mediaRaw = cObj["media"]?.jsonPrimitive?.contentOrNull?.trim()?.lowercase()
            val mediaType = if (mediaRaw == "tv" || mediaRaw == "series") RequestMediaType.Series else RequestMediaType.Movie
            val dateStr = cObj["date"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val year = dateStr.take(4).toIntOrNull()?.takeIf { it in 1880..2100 } ?: 0
            val roles = (cObj["roles"] as? JsonArray)?.mapNotNull { rEl ->
                val rObj = rEl as? JsonObject ?: return@mapNotNull null
                val rText = rObj["text"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val rEps = rObj["episodes"]?.jsonPrimitive?.intOrNull ?: 0
                val rCrew = rObj["crew"]?.jsonPrimitive?.booleanOrNull == true
                if (rText.isEmpty() && rEps <= 0 && !rCrew) null
                else PluginPersonCreditRole(text = rText, episodes = rEps, isCrew = rCrew)
            }.orEmpty()
            PluginPersonCreditItem(
                tmdbId = cId,
                mediaType = mediaType,
                title = cTitle,
                date = dateStr,
                year = year,
                posterPath = cObj["poster"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() },
                backdropPath = cObj["backdrop"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() },
                overview = cObj["overview"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
                voteAverage = cObj["vote"]?.jsonPrimitive?.doubleOrNull?.takeIf { it > 0.0 },
                voteCount = cObj["votes"]?.jsonPrimitive?.intOrNull ?: 0,
                popularity = cObj["popularity"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                isActing = cObj["acting"]?.jsonPrimitive?.booleanOrNull == true,
                isCrew = cObj["crew"]?.jsonPrimitive?.booleanOrNull == true,
                isSelf = cObj["self"]?.jsonPrimitive?.booleanOrNull == true,
                roles = roles,
                contentId = cObj["content_id"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() },
            )
        }.orEmpty()
        return PluginPersonProfile(
            tmdbId = tmdbId,
            name = name,
            biography = obj["biography"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() },
            birthday = obj["birthday"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() },
            deathday = obj["deathday"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() },
            birthplace = obj["birthplace"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() },
            department = obj["department"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() },
            photoPath = obj["photo"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() },
            siloPersonId = obj["silo_person_id"]?.jsonPrimitive?.contentOrNull?.trim()?.toLongOrNull()?.takeIf { it > 0L },
            credits = credits,
        )
    }

    /**
     * Fetches full external movie/series metadata (cast, crew, genres, content
     * rating, runtime, overview, tagline, backdrop, poster, clearlogo, seasons,
     * networks, studios, recommendations) from `community.filmography`
     * (`v1.9.0+`, TMDB with TheTVDB v4 & Fanart.tv fallbacks).
     */
    suspend fun getTitleDetail(
        mediaType: String,
        tmdbId: Int?,
        tvdbId: Int? = null,
        title: String? = null,
        year: Int? = null,
    ): RequestMediaDetail? {
        val serverKey = activeServerKey() ?: return null
        val normalized = mediaType.lowercase()
        val isMovie = normalized == "movie" || normalized == "movies"
        val isTv = normalized == "series" || normalized == "tv" || normalized == "show"
        if (!isMovie && !isTv) return null
        val tmdbKey = tmdbId?.takeIf { it > 0 }?.toString()
        val tvdbKey = tvdbId?.takeIf { it > 0 }?.toString()
        val cleanTitle = title?.trim()?.takeIf { it.isNotEmpty() }
        val cleanYear = year?.takeIf { it > 1800 }?.toString()
        if (tmdbKey == null && tvdbKey == null && cleanTitle == null) return null

        val key = "$serverKey|detail|${if (isMovie) "movie" else "series"}|${tmdbKey ?: ""}|${tvdbKey ?: ""}|${cleanTitle.orEmpty()}"
        mutex.withLock {
            if (detailCache.containsKey(key)) return detailCache[key]
        }

        val discovery = ensureDiscovery(serverKey)
        val filmBase = discovery.filmographyApiBase ?: return null
        val filmScope = when {
            tmdbKey != null -> if (isMovie) "movie" else "tv"
            tvdbKey != null -> "tvdb"
            else -> if (isMovie) "movie" else "tv"
        }
        val pathId = tmdbKey ?: tvdbKey ?: "0"
        val extra = buildMap {
            if (cleanTitle != null) put("title", cleanTitle)
            if (cleanYear != null) put("year", cleanYear)
            if (tvdbKey != null) put("tvdb_id", tvdbKey)
        }
        val metaKey = "$serverKey|meta|$filmScope|$pathId|${cleanTitle.orEmpty()}|${cleanYear.orEmpty()}|${tvdbKey.orEmpty()}"
        var parsedMeta: FilmographyTitleMeta? = null
        val parsed = try {
            val resp = pluginGet("$filmBase/title/$filmScope/${pathId.encodeURLPathPart()}", extraParams = extra)
            if (!resp.status.isSuccess()) {
                null
            } else {
                val obj = SiloJson.parseToJsonElement(resp.bodyAsText()).jsonObject
                parsedMeta = extractTitleMetaFromJson(obj)
                parseFilmographyTitleDetail(
                    obj = obj,
                    fallbackMediaType = if (isMovie) RequestMediaType.Movie else RequestMediaType.Series,
                    fallbackTmdbId = tmdbId ?: 0,
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }

        mutex.withLock {
            detailCache.putBounded(key, parsed, maxEntries = 128)
            if (parsedMeta != null) {
                titleMetaCache.putBounded(metaKey, parsedMeta, maxEntries = 256)
            }
        }
        return parsed
    }

    private fun parseFilmographyTitleDetail(
        obj: JsonObject,
        fallbackMediaType: String,
        fallbackTmdbId: Int,
    ): RequestMediaDetail? {
        val rawTitle = obj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (rawTitle.isEmpty()) return null
        val mediaRaw = obj["media"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().lowercase()
        val mediaType = when (mediaRaw) {
            "tv", "series" -> RequestMediaType.Series
            "movie" -> RequestMediaType.Movie
            else -> fallbackMediaType
        }
        val id = obj["id"]?.jsonPrimitive?.intOrNull?.takeIf { it > 0 } ?: fallbackTmdbId
        val dateStr = obj["date"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val parsedYear = dateStr.take(4).toIntOrNull()
        val explicitLogo = obj["logo_url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val logoPath = obj["logo"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val resolvedLogoUrl = when {
            explicitLogo.isNotEmpty() -> explicitLogo
            logoPath.startsWith("http://", ignoreCase = true) || logoPath.startsWith("https://", ignoreCase = true) -> logoPath
            logoPath.startsWith("/") -> "https://image.tmdb.org/t/p/w500$logoPath"
            logoPath.isNotEmpty() -> "https://image.tmdb.org/t/p/w500/$logoPath"
            else -> null
        }
        val genres = (obj["genres"] as? JsonArray)
            ?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim()?.takeIf { s -> s.isNotEmpty() } }
            .orEmpty()
        val directors = (obj["directors"] as? JsonArray)
            ?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim()?.takeIf { s -> s.isNotEmpty() } }
            .orEmpty()
        val companies = (obj["companies"] as? JsonArray)
            ?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim()?.takeIf { s -> s.isNotEmpty() } }
            .orEmpty()
        val networks = buildList {
            (obj["networks"] as? JsonArray)?.forEach { el ->
                el.jsonPrimitive.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it) }
            }
            if (isEmpty()) {
                obj["network"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it) }
            }
        }
        val cast = (obj["cast"] as? JsonArray)?.mapIndexedNotNull { idx, el ->
            val cObj = el as? JsonObject ?: return@mapIndexedNotNull null
            val name = cObj["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (name.isEmpty()) return@mapIndexedNotNull null
            RequestCastMember(
                id = cObj["id"]?.jsonPrimitive?.intOrNull,
                name = name,
                character = cObj["character"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
                profilePath = cObj["photo"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() },
                order = idx,
            )
        }.orEmpty()
        val crew = (obj["crew"] as? JsonArray)?.mapNotNull { el ->
            val cObj = el as? JsonObject ?: return@mapNotNull null
            val name = cObj["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (name.isEmpty()) return@mapNotNull null
            RequestCrewMember(
                id = cObj["id"]?.jsonPrimitive?.intOrNull,
                name = name,
                job = cObj["job"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
                department = cObj["department"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
                profilePath = cObj["photo"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() },
            )
        }.orEmpty()
        val videos = buildList {
            (obj["videos"] as? JsonArray)?.forEach { el ->
                val vObj = el as? JsonObject ?: return@forEach
                val vKey = vObj["key"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (vKey.isNotEmpty()) {
                    add(
                        RequestVideo(
                            key = vKey,
                            name = vObj["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
                            type = vObj["type"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().ifEmpty { "Trailer" },
                            official = vObj["official"]?.jsonPrimitive?.booleanOrNull == true,
                        ),
                    )
                }
            }
            if (isEmpty()) {
                val singleKey = obj["trailer"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (singleKey.isNotEmpty()) {
                    add(RequestVideo(key = singleKey, name = "$rawTitle · Trailer", type = "Trailer", official = true))
                }
            }
        }
        val recommendations = (obj["recommendations"] as? JsonArray)?.mapNotNull { el ->
            val rObj = el as? JsonObject ?: return@mapNotNull null
            val rId = rObj["id"]?.jsonPrimitive?.intOrNull?.takeIf { it > 0 } ?: return@mapNotNull null
            val rTitle = rObj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (rTitle.isEmpty()) return@mapNotNull null
            val rMedia = when (rObj["media"]?.jsonPrimitive?.contentOrNull?.trim()?.lowercase()) {
                "tv", "series" -> RequestMediaType.Series
                else -> RequestMediaType.Movie
            }
            val rDate = rObj["date"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            RequestMediaResult(
                mediaType = rMedia,
                tmdbId = rId,
                title = rTitle,
                year = rDate.take(4).toIntOrNull(),
                overview = rObj["overview"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
                posterPath = rObj["poster"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() },
                backdropPath = rObj["backdrop"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() },
                releaseDate = rDate.takeIf { it.isNotEmpty() },
                voteAverage = rObj["vote"]?.jsonPrimitive?.doubleOrNull,
                request = RequestState(requestable = true),
            )
        }.orEmpty()
        val ratings = (obj["ratings"] as? JsonArray)?.mapNotNull { el ->
            val rtObj = el as? JsonObject ?: return@mapNotNull null
            val source = rtObj["source"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val name = rtObj["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val score = rtObj["score"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
            val display = rtObj["display"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (source.isEmpty() || display.isEmpty() || score <= 0.0) null
            else DisplayRating(source = source, name = name.ifEmpty { source.uppercase() }, score = score, display = display)
        }.orEmpty()

        return RequestMediaDetail(
            mediaType = mediaType,
            tmdbId = id,
            imdbId = obj["imdb_id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
            tvdbId = obj["tvdb_id"]?.jsonPrimitive?.intOrNull?.takeIf { it > 0 },
            title = rawTitle,
            tagline = obj["tagline"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
            overview = obj["overview"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
            posterPath = obj["poster"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() },
            backdropPath = obj["backdrop"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() },
            logoUrl = resolvedLogoUrl,
            releaseDate = if (mediaType == RequestMediaType.Movie) dateStr.takeIf { it.isNotEmpty() } else null,
            firstAirDate = if (mediaType == RequestMediaType.Series) dateStr.takeIf { it.isNotEmpty() } else null,
            year = parsedYear,
            runtime = obj["runtime"]?.jsonPrimitive?.intOrNull?.takeIf { it > 0 },
            genres = genres,
            voteAverage = obj["vote"]?.jsonPrimitive?.doubleOrNull?.takeIf { it > 0.0 },
            status = obj["status"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
            homepage = obj["homepage"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
            contentRating = obj["rating"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
            productionCompanies = companies,
            numberOfSeasons = obj["seasons"]?.jsonPrimitive?.intOrNull?.takeIf { it > 0 },
            numberOfEpisodes = obj["episodes"]?.jsonPrimitive?.intOrNull?.takeIf { it > 0 },
            networks = networks,
            cast = cast,
            crew = crew,
            videos = videos,
            ratings = ratings,
            director = if (mediaType == RequestMediaType.Movie) directors.firstOrNull().orEmpty() else "",
            creators = if (mediaType == RequestMediaType.Series) directors else emptyList(),
            recommendations = recommendations,
            availability = RequestAvailability.Missing,
            request = RequestState(requestable = false, reason = RequestReason.RequestsDisabled),
        )
    }

    /**
     * Fetches (and caches) a TMDB collection clearlogo from the unified
     * `community.filmography` plugin (`v1.7.0+`, TMDB + optional Fanart.tv
     * fallback), falling back to standalone `community.fanart-tv` if needed.
     */
    suspend fun getCollectionLogo(boxSetId: String, lang: String = "en"): FanartPluginLogo? {
        val serverKey = activeServerKey() ?: return null
        val tmdbId = extractNumericId(boxSetId) ?: return null
        val key = "$serverKey|collection|$tmdbId|$lang"
        mutex.withLock {
            if (logoCache.containsKey(key)) return logoCache[key]
        }
        val discovery = ensureDiscovery(serverKey)
        var resolved = fetchFilmographyCollectionLogo(discovery, tmdbId, lang, key)
        if (resolved == null) {
            resolved = fetchLogo(scope = "collection", id = tmdbId, lang = lang)
        }
        mutex.withLock {
            logoCache.putBounded(key, resolved, maxEntries = 256)
        }
        return resolved
    }

    /**
     * Dynamically fetches a movie or TV clearlogo from the unified
     * `community.filmography` plugin (`v1.8.0+` — TMDB → TheTVDB v4 → Fanart.tv
     * fallback + proxied `/logo` bytes), falling back to standalone
     * `community.fanart-tv` only if the server is still on an older version.
     */
    suspend fun getTitleLogo(
        mediaType: String,
        tmdbId: Int?,
        tvdbId: Int?,
        title: String? = null,
        year: Int? = null,
        lang: String = "en",
    ): FanartPluginLogo? {
        val serverKey = activeServerKey() ?: return null
        val normalized = mediaType.lowercase()
        val isMovie = normalized == "movie" || normalized == "movies"
        val isTv = normalized == "series" || normalized == "tv" || normalized == "show"
        if (!isMovie && !isTv) return null
        val tmdbKey = tmdbId?.takeIf { it > 0 }?.toString()
        val tvdbKey = tvdbId?.takeIf { it > 0 }?.toString()
        val cleanTitle = title?.trim()?.takeIf { it.isNotEmpty() }
        val cleanYear = year?.takeIf { it > 1800 }?.toString()
        if (tmdbKey == null && tvdbKey == null && cleanTitle == null) return null

        val key = "$serverKey|title|${if (isMovie) "movie" else "tv"}|${tmdbKey ?: ""}|${tvdbKey ?: ""}|${cleanTitle.orEmpty()}|$lang"
        mutex.withLock {
            if (logoCache.containsKey(key)) return logoCache[key]
        }

        val discovery = ensureDiscovery(serverKey)
        var resolved: FanartPluginLogo? = null
        var resolvedTvdbId = tvdbId

        // 1. Unified community.filmography (TMDB -> TheTVDB v4 -> Fanart.tv + proxied /logo bytes)
        val filmBase = discovery.filmographyApiBase
        val filmInstall = discovery.filmographyInstallBase
        if (filmBase != null) {
            val filmScope = when {
                tmdbKey != null -> if (isMovie) "movie" else "tv"
                tvdbKey != null -> "tvdb"
                else -> if (isMovie) "movie" else "tv"
            }
            val pathId = tmdbKey ?: tvdbKey ?: "0"
            val meta = fetchFilmographyTitleMeta(
                serverKey = serverKey,
                filmBase = filmBase,
                scope = filmScope,
                id = pathId,
                title = cleanTitle,
                year = cleanYear,
                tvdbId = tvdbKey,
            )
            if (meta != null) {
                if (resolvedTvdbId == null || resolvedTvdbId <= 0) {
                    resolvedTvdbId = meta.tvdbId
                }
                val bytes = if (filmInstall != null && !meta.logoImagePath.isNullOrBlank() && meta.logoImagePath.startsWith("/")) {
                    fetchProxiedImageBytes(
                        path = filmInstall + meta.logoImagePath,
                        lang = lang,
                        extraParams = buildMap {
                            if (cleanTitle != null) put("title", cleanTitle)
                            if (cleanYear != null) put("year", cleanYear)
                            if (tvdbKey != null) put("tvdb_id", tvdbKey)
                        },
                    )
                } else {
                    null
                }
                if (bytes != null || !meta.logoUrl.isNullOrBlank()) {
                    resolved = FanartPluginLogo(
                        cacheKey = key,
                        imageBytes = bytes,
                        fallbackUrl = meta.logoUrl,
                    )
                }
            }
        }

        // 2. Legacy fallback to standalone community.fanart-tv (if filmography < v1.7.0)
        if (resolved == null) {
            resolved = getMediaLogo(mediaType = mediaType, tmdbId = tmdbId, tvdbId = resolvedTvdbId, lang = lang)
        }

        mutex.withLock {
            logoCache.putBounded(key, resolved, maxEntries = 256)
        }
        return resolved
    }

    /**
     * Fetches (and caches) a movie or TV clearlogo from `community.fanart-tv`.
     * Movies use TMDB ID (`scope = "movie"`); TV series use TheTVDB ID (`scope = "tv"`).
     */
    suspend fun getMediaLogo(
        mediaType: String,
        tmdbId: Int?,
        tvdbId: Int?,
        lang: String = "en",
    ): FanartPluginLogo? {
        val normalized = mediaType.lowercase()
        return when {
            (normalized == "movie" || normalized == "movies") && tmdbId != null && tmdbId > 0 ->
                fetchLogo(scope = "movie", id = tmdbId.toString(), lang = lang)
            (normalized == "series" || normalized == "tv" || normalized == "show") && tvdbId != null && tvdbId > 0 ->
                fetchLogo(scope = "tv", id = tvdbId.toString(), lang = lang)
            else -> null
        }
    }

    private data class FilmographyTitleMeta(
        val logoUrl: String?,
        val logoImagePath: String?,
        val tvdbId: Int?,
    )

    private suspend fun fetchFilmographyCollectionLogo(
        discovery: PluginDiscovery,
        tmdbId: String,
        lang: String,
        cacheKey: String,
    ): FanartPluginLogo? {
        val filmBase = discovery.filmographyApiBase ?: return null
        val filmInstall = discovery.filmographyInstallBase ?: return null
        return try {
            val resp = pluginGet("$filmBase/collection/${tmdbId.encodeURLPathPart()}", lang = lang)
            if (!resp.status.isSuccess()) {
                null
            } else {
                val obj = SiloJson.parseToJsonElement(resp.bodyAsText()).jsonObject
                val logoUrl = obj["logo_url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val logoImagePath = obj["logo_image_path"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val bytes = if (logoImagePath.startsWith("/")) {
                    fetchProxiedImageBytes(filmInstall + logoImagePath, lang)
                } else {
                    null
                }
                if (bytes != null || logoUrl.isNotBlank()) {
                    FanartPluginLogo(
                        cacheKey = cacheKey,
                        imageBytes = bytes,
                        fallbackUrl = logoUrl.takeIf { it.isNotBlank() },
                    )
                } else {
                    null
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private fun extractTitleMetaFromJson(obj: JsonObject): FilmographyTitleMeta {
        val explicitUrl = obj["logo_url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val logoPath = obj["logo"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val logoUrl = when {
            explicitUrl.isNotEmpty() -> explicitUrl
            logoPath.startsWith("http://", ignoreCase = true) || logoPath.startsWith("https://", ignoreCase = true) -> logoPath
            logoPath.startsWith("/") -> "https://image.tmdb.org/t/p/w500$logoPath"
            logoPath.isNotEmpty() -> "https://image.tmdb.org/t/p/w500/$logoPath"
            else -> null
        }
        val logoImagePath = obj["logo_image_path"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
        val resolvedTvdb = obj["tvdb_id"]?.jsonPrimitive?.intOrNull?.takeIf { it > 0 }
        return FilmographyTitleMeta(logoUrl = logoUrl, logoImagePath = logoImagePath, tvdbId = resolvedTvdb)
    }

    private suspend fun fetchFilmographyTitleMeta(
        serverKey: String,
        filmBase: String,
        scope: String,
        id: String,
        title: String? = null,
        year: String? = null,
        tvdbId: String? = null,
    ): FilmographyTitleMeta? {
        val metaKey = "$serverKey|meta|$scope|$id|${title.orEmpty()}|${year.orEmpty()}|${tvdbId.orEmpty()}"
        mutex.withLock {
            if (titleMetaCache.containsKey(metaKey)) return titleMetaCache[metaKey]
        }
        val fetched = try {
            val extra = buildMap {
                if (!title.isNullOrBlank()) put("title", title)
                if (!year.isNullOrBlank()) put("year", year)
                if (!tvdbId.isNullOrBlank()) put("tvdb_id", tvdbId)
            }
            val resp = pluginGet("$filmBase/title/$scope/${id.encodeURLPathPart()}", extraParams = extra)
            if (!resp.status.isSuccess()) {
                null
            } else {
                extractTitleMetaFromJson(SiloJson.parseToJsonElement(resp.bodyAsText()).jsonObject)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        mutex.withLock {
            titleMetaCache.putBounded(metaKey, fetched, maxEntries = 256)
        }
        return fetched
    }

    private suspend fun fetchLogo(scope: String, id: String, lang: String): FanartPluginLogo? {
        val serverKey = activeServerKey() ?: return null
        val key = "$serverKey|fanart|$scope|$id|$lang"

        mutex.withLock {
            if (logoCache.containsKey(key)) return logoCache[key]
        }

        val discovery = ensureDiscovery(serverKey)
        val installBase = discovery.fanartInstallBase ?: return null
        val apiBase = discovery.fanartApiBase ?: return null
        val jsonPath = "$apiBase/$scope/${id.encodeURLPathPart()}"
        val resolved = try {
            val resp = pluginGet(jsonPath, lang = lang)
            if (!resp.status.isSuccess()) {
                null
            } else {
                val obj = SiloJson.parseToJsonElement(resp.bodyAsText()).jsonObject
                val logoUrl = obj["logo_url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val logoImagePath = obj["logo_image_path"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val bytes = if (logoImagePath.startsWith("/")) {
                    fetchProxiedImageBytes(installBase + logoImagePath, lang)
                } else {
                    null
                }
                if (bytes != null || logoUrl.isNotBlank()) {
                    FanartPluginLogo(
                        cacheKey = key,
                        imageBytes = bytes,
                        fallbackUrl = logoUrl.takeIf { it.isNotBlank() },
                    )
                } else {
                    null
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }

        mutex.withLock {
            logoCache.putBounded(key, resolved, maxEntries = 256)
        }
        return resolved
    }

    private suspend fun fetchProxiedImageBytes(
        path: String,
        lang: String,
        extraParams: Map<String, String> = emptyMap(),
    ): ByteArray? = try {
        val resp = pluginGet(path, lang = lang, acceptImage = true, extraParams = extraParams)
        if (resp.status.isSuccess()) {
            resp.readRawBytes().takeIf { it.isNotEmpty() }
        } else {
            null
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    /**
     * Performs a GET against `/api/v2/plugin-content/...`, minting and attaching
     * Silo's `silo_plugin_access` cookie from `POST /api/v2/auth/plugin-launch`
     * when needed (with one automatic refresh retry on 401/403).
     */
    private suspend fun pluginGet(
        path: String,
        lang: String? = null,
        acceptImage: Boolean = false,
        extraParams: Map<String, String> = emptyMap(),
    ): HttpResponse {
        var cookie = ensurePluginLaunchCookie(forceRefresh = false)
        var resp = client.get(path) {
            if (acceptImage) accept(ContentType.Image.Any)
            if (lang != null) parameter("lang", lang)
            extraParams.forEach { (k, v) -> parameter(k, v) }
            if (!cookie.isNullOrBlank()) header(HttpHeaders.Cookie, cookie)
        }
        if (resp.status == HttpStatusCode.Unauthorized || resp.status == HttpStatusCode.Forbidden) {
            cookie = ensurePluginLaunchCookie(forceRefresh = true)
            if (!cookie.isNullOrBlank()) {
                resp = client.get(path) {
                    if (acceptImage) accept(ContentType.Image.Any)
                    if (lang != null) parameter("lang", lang)
                    extraParams.forEach { (k, v) -> parameter(k, v) }
                    header(HttpHeaders.Cookie, cookie)
                }
            }
        }
        return resp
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

    private data class PluginDiscovery(
        val fanartInstallBase: String?,
        val fanartApiBase: String?,
        val filmographyInstallBase: String?,
        val filmographyApiBase: String?,
    )

    private suspend fun ensureDiscovery(serverKey: String): PluginDiscovery {
        mutex.withLock {
            if (discoveredServerKey == serverKey) {
                return PluginDiscovery(pluginInstallBase, pluginApiBase, filmographyInstallBase, filmographyApiBase)
            }
        }
        val userList = fetchPluginList("/api/v2/settings/plugins")
        val adminList = fetchPluginList("/api/v2/admin/plugins/installations")
        val fanart = userList?.let { findPluginBases(it, FANART_PLUGIN_ID) }
            ?: adminList?.let { findPluginBases(it, FANART_PLUGIN_ID) }
        val filmography = userList?.let { findPluginBases(it, FILMOGRAPHY_PLUGIN_ID) }
            ?: adminList?.let { findPluginBases(it, FILMOGRAPHY_PLUGIN_ID) }
        mutex.withLock {
            if (discoveredServerKey != null && discoveredServerKey != serverKey) {
                logoCache.clear()
                detailCache.clear()
                titleMetaCache.clear()
                personCache.clear()
                pluginLaunchCookie = null
            }
            discoveredServerKey = serverKey
            pluginInstallBase = fanart?.first
            pluginApiBase = fanart?.second
            filmographyInstallBase = filmography?.first
            filmographyApiBase = filmography?.second
        }
        return PluginDiscovery(fanart?.first, fanart?.second, filmography?.first, filmography?.second)
    }

    private suspend fun fetchPluginList(path: String): JsonElement? = try {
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

    private suspend fun activeServerKey(): String? =
        runCatching { tokenManager.getServerUrl()?.trim()?.trimEnd('/')?.takeIf { it.isNotEmpty() } }.getOrNull()

    internal companion object {
        private const val FANART_PLUGIN_ID = "community.fanart-tv"
        private const val FILMOGRAPHY_PLUGIN_ID = "community.filmography"
        private val TRAILING_DIGITS = Regex("(\\d+)$")

        internal fun extractNumericId(raw: String): String? =
            TRAILING_DIGITS.find(raw.trim())?.groupValues?.getOrNull(1)

        internal fun findFanartPluginBases(root: JsonElement): Pair<String, String>? =
            findPluginBases(root, FANART_PLUGIN_ID)

        internal fun findPluginBases(root: JsonElement, targetPluginId: String): Pair<String, String>? {
            val list: JsonArray = when (root) {
                is JsonArray -> root
                is JsonObject -> {
                    (root["items"] ?: root["installations"] ?: root["plugins"])?.jsonArray ?: return null
                }
                else -> return null
            }
            for (el in list) {
                val obj = el as? JsonObject ?: continue
                val pluginId = (obj["plugin_id"] ?: obj["pluginId"])?.jsonPrimitive?.contentOrNull?.trim()
                if (!pluginId.equals(targetPluginId, ignoreCase = true)) continue
                val enabled = obj["enabled"]?.jsonPrimitive?.contentOrNull
                if (enabled != null && enabled.equals("false", ignoreCase = true)) continue
                val id = obj["id"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() } ?: continue
                val routes = obj["routes"] as? JsonArray ?: continue
                val apiRoutePath = routes.firstNotNullOfOrNull { r ->
                    val rPath = (r as? JsonObject)?.get("path")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    if (rPath == "/api" || rPath == "/api/*" || rPath.startsWith("/api/")) rPath else null
                } ?: continue
                val normalizedApi = apiRoutePath.removeSuffix("/*").trimEnd('/')
                val installBase = "/api/v2/plugin-content/plugins/${id.encodeURLPathPart()}"
                return installBase to (installBase + normalizedApi)
            }
            return null
        }
    }
}
