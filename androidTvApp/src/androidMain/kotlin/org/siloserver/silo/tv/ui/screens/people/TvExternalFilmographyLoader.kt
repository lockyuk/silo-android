package org.siloserver.silo.tv.ui.screens.people

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.siloserver.silo.model.catalog.Person
import org.siloserver.silo.network.apiv2.FanartPluginV2Api
import org.siloserver.silo.network.apiv2.PluginPersonProfile
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

/**
 * A film or TV series credit discovered outside (or cross-referenced with) the
 * viewer's local library, carrying a TMDB ID so selecting it opens the full
 * external/request detail page (`GET /api/v2/requests/detail/{media_type}/{tmdb_id}`
 * enriched by `community.filmography`).
 */
data class ExternalFilmographyCredit(
    val mediaType: String,
    val tmdbId: Int,
    val title: String,
    val year: Int,
    val date: String = "",
    val roleText: String = "",
    val overview: String = "",
    val posterPath: String? = null,
    val backdropPath: String? = null,
    val voteAverage: Double? = null,
    val popularity: Double = 0.0,
    val isActing: Boolean = true,
    val isCrew: Boolean = false,
    val isSelf: Boolean = false,
    val matchedContentId: String? = null,
)

fun interface TvExternalFilmographyLoader {
    suspend fun loadCredits(person: Person): List<ExternalFilmographyCredit>
}

internal fun PluginPersonProfile.toExternalCredits(): List<ExternalFilmographyCredit> =
    credits
        .filterNot { it.isSelf && !it.isCrew }
        .map { item ->
            ExternalFilmographyCredit(
                mediaType = item.mediaType,
                tmdbId = item.tmdbId,
                title = item.title,
                year = item.year,
                date = item.date,
                roleText = item.roleSummary,
                overview = item.overview,
                posterPath = item.posterPath,
                backdropPath = item.backdropPath,
                voteAverage = item.voteAverage,
                popularity = item.popularity,
                isActing = item.isActing,
                isCrew = item.isCrew,
                isSelf = item.isSelf,
                matchedContentId = item.contentId,
            )
        }
        .sortedWith(
            compareByDescending<ExternalFilmographyCredit> { it.date.ifBlank { if (it.year > 0) "${it.year}-01-01" else "0000" } }
                .thenByDescending { it.popularity }
                .thenBy { it.title.lowercase() },
        )

/**
 * Primary loader backed by Silo's `community.filmography` plugin (`GET /api/person/{tmdbId}`),
 * delivering complete TMDB credits with character/crew roles, synopses, ratings,
 * artwork paths, and matched library `content_id`s in a single server call.
 * Falls back to [WikidataFilmographyLoader] when the plugin is absent or unconfigured.
 */
class FilmographyPluginLoader(
    private val fanartPluginApi: FanartPluginV2Api,
    private val fallback: TvExternalFilmographyLoader = WikidataFilmographyLoader(),
) : TvExternalFilmographyLoader {

    override suspend fun loadCredits(person: Person): List<ExternalFilmographyCredit> {
        val resolvedTmdbId = person.tmdbId?.trim()?.toIntOrNull()?.takeIf { it > 0 }
            ?: (if (person.id < 0L) (-person.id).toInt() else null)
            ?: fanartPluginApi.resolvePersonTmdbId(
                siloPersonId = person.id.takeIf { it > 0L },
                fallbackName = person.name,
            )

        if (resolvedTmdbId != null && resolvedTmdbId > 0) {
            val profile = fanartPluginApi.getPersonFilmography(resolvedTmdbId)
            if (profile != null && profile.credits.isNotEmpty()) {
                return profile.toExternalCredits()
            }
        }
        return fallback.loadCredits(person)
    }
}

/**
 * Fetches a person's broader film & TV credits from Wikidata's public SPARQL
 * service using the person's TMDB ID (`P4985`) and/or IMDb ID (`P345`), with a
 * name-search fallback when external IDs are absent. Every returned credit
 * carries a verified TMDB Movie (`P4947`) or TV Series (`P4983`) ID.
 *
 * Failures degrade silently to an empty list so local library filmography is
 * never blocked.
 */
class WikidataFilmographyLoader : TvExternalFilmographyLoader {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun loadCredits(person: Person): List<ExternalFilmographyCredit> {
        val cacheKey = listOf(
            person.tmdbId?.trim().orEmpty(),
            person.imdbId?.trim().orEmpty(),
            person.name.trim().lowercase(),
        ).joinToString("|")
        cache[cacheKey]?.let { return it }

        val credits = withContext(Dispatchers.IO) {
            runCatching {
                val byIds = queryByExternalIds(
                    tmdbId = person.tmdbId?.trim()?.takeIf { it.isNotEmpty() },
                    imdbId = person.imdbId?.trim()?.takeIf { it.isNotEmpty() },
                )
                if (byIds.isNotEmpty()) {
                    byIds
                } else {
                    queryByNameFallback(person.name.trim())
                }
            }.getOrElse { emptyList() }
        }
        if (credits.isNotEmpty()) {
            cache[cacheKey] = credits
        }
        return credits
    }

    private fun queryByExternalIds(
        tmdbId: String?,
        imdbId: String?,
    ): List<ExternalFilmographyCredit> {
        val matchClauses = buildList {
            tmdbId?.takeIf { it.all(Char::isDigit) }?.let { id ->
                add("""{ ?person wdt:P4985 "$id" . }""")
            }
            imdbId?.takeIf { it.matches(IMDB_ID_REGEX) }?.let { id ->
                add("""{ ?person wdt:P345 "$id" . }""")
            }
        }
        if (matchClauses.isEmpty()) return emptyList()
        return runCreditsSparql(matchClauses.joinToString(" UNION "))
    }

    private fun queryByNameFallback(name: String): List<ExternalFilmographyCredit> {
        if (name.length < 2) return emptyList()
        val encoded = URLEncoder.encode(name, "UTF-8")
        val searchUrl = "https://www.wikidata.org/w/api.php" +
            "?action=wbsearchentities&search=$encoded&language=en&format=json&limit=5"
        val body = httpGet(searchUrl, accept = "application/json") ?: return emptyList()
        val results = json.parseToJsonElement(body).jsonObject["search"]?.jsonArray ?: return emptyList()
        val qIds = results
            .mapNotNull { el ->
                val obj = el.jsonObject
                val qid = obj["id"]?.jsonPrimitive?.content ?: return@mapNotNull null
                if (!qid.matches(QID_REGEX)) return@mapNotNull null
                val desc = obj["description"]?.jsonPrimitive?.content?.lowercase().orEmpty()
                val label = obj["label"]?.jsonPrimitive?.content?.trim().orEmpty()
                val score = when {
                    label.equals(name, ignoreCase = true) && ENTERTAINMENT_HINTS.any { it in desc } -> 3
                    ENTERTAINMENT_HINTS.any { it in desc } -> 2
                    label.equals(name, ignoreCase = true) -> 1
                    else -> 0
                }
                if (score > 0) qid to score else null
            }
            .sortedByDescending { it.second }
            .map { it.first }
            .take(2)

        for (qid in qIds) {
            val hits = runCreditsSparql("VALUES ?person { wd:$qid }")
            if (hits.isNotEmpty()) return hits
        }
        return emptyList()
    }

    private fun runCreditsSparql(personBinding: String): List<ExternalFilmographyCredit> {
        val sparql = """
SELECT DISTINCT ?work ?title ?tmdbMovie ?tmdbTv ?date WHERE {
  $personBinding
  { ?work wdt:P161 ?person . }
  UNION { ?work wdt:P725 ?person . }
  UNION { ?work wdt:P57 ?person . }
  UNION { ?work wdt:P58 ?person . }
  OPTIONAL { ?work wdt:P4947 ?tmdbMovie . }
  OPTIONAL { ?work wdt:P4983 ?tmdbTv . }
  FILTER(BOUND(?tmdbMovie) || BOUND(?tmdbTv))
  OPTIONAL { ?work wdt:P580 ?startDate . }
  OPTIONAL { ?work wdt:P577 ?pubDate . }
  BIND(COALESCE(?startDate, ?pubDate) AS ?date)
  OPTIONAL { ?work rdfs:label ?enLabel . FILTER(LANG(?enLabel) = "en") }
  OPTIONAL { ?work rdfs:label ?mulLabel . FILTER(LANG(?mulLabel) = "mul") }
  OPTIONAL { ?work wdt:P1476 ?origTitle . }
  BIND(COALESCE(?enLabel, ?mulLabel, STR(?origTitle)) AS ?title)
  FILTER(BOUND(?title))
}
ORDER BY DESC(?date)
LIMIT 160
""".trimIndent()
        val encoded = URLEncoder.encode(sparql, "UTF-8")
        val url = "https://query.wikidata.org/sparql?format=json&query=$encoded"
        val body = httpGet(url, accept = "application/sparql-results+json") ?: return emptyList()
        return parseSparqlBindings(body)
    }

    internal fun parseSparqlBindings(body: String): List<ExternalFilmographyCredit> {
        val bindings = runCatching {
            json.parseToJsonElement(body).jsonObject["results"]?.jsonObject?.get("bindings")?.jsonArray
        }.getOrNull() ?: return emptyList()

        val deduped = LinkedHashMap<String, ExternalFilmographyCredit>()
        for (element in bindings) {
            val row = element.jsonObject
            val movieId = row.bindingValue("tmdbMovie")?.toIntOrNull()?.takeIf { it > 0 }
            val tvId = row.bindingValue("tmdbTv")?.toIntOrNull()?.takeIf { it > 0 }
            val mediaType: String
            val tmdbId: Int
            when {
                movieId != null -> {
                    mediaType = "movie"
                    tmdbId = movieId
                }
                tvId != null -> {
                    mediaType = "series"
                    tmdbId = tvId
                }
                else -> continue
            }
            val title = row.bindingValue("title")?.trim().orEmpty()
            if (title.isBlank() || title.matches(QID_REGEX)) continue
            val year = row.bindingValue("date")?.take(4)?.toIntOrNull()?.takeIf { it in 1890..2100 } ?: 0
            val key = "$mediaType:$tmdbId"
            val existing = deduped[key]
            if (existing == null || (year > 0 && existing.year == 0)) {
                deduped[key] = ExternalFilmographyCredit(
                    mediaType = mediaType,
                    tmdbId = tmdbId,
                    title = title,
                    year = year,
                )
            }
        }
        return deduped.values.sortedWith(
            compareByDescending<ExternalFilmographyCredit> { it.year }
                .thenBy { it.title.lowercase() },
        )
    }

    private fun JsonObject.bindingValue(name: String): String? =
        this[name]?.jsonObject?.get("value")?.jsonPrimitive?.content

    private fun httpGet(urlString: String, accept: String): String? {
        val conn = (URL(urlString).openConnection() as? HttpURLConnection) ?: return null
        return try {
            conn.requestMethod = "GET"
            conn.connectTimeout = 8_000
            conn.readTimeout = 10_000
            conn.setRequestProperty("Accept", accept)
            conn.setRequestProperty("User-Agent", USER_AGENT)
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        private const val USER_AGENT = "SiloAndroidTV/1.0 (https://siloserver.org)"
        private val IMDB_ID_REGEX = Regex("^nm\\d+$")
        private val QID_REGEX = Regex("^Q\\d+$")
        private val ENTERTAINMENT_HINTS = listOf(
            "actor",
            "actress",
            "director",
            "filmmaker",
            "screenwriter",
            "producer",
            "comedian",
            "voice",
            "writer",
            "entertainer",
            "television",
            "film",
        )
        private val cache = ConcurrentHashMap<String, List<ExternalFilmographyCredit>>()
    }
}
