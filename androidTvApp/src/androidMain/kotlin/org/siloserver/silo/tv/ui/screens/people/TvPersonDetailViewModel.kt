package org.siloserver.silo.tv.ui.screens.people

import org.siloserver.silo.common.i18n.UiText
import org.siloserver.silo.common.i18n.errorText
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import org.siloserver.silo.model.catalog.BrowseItem
import org.siloserver.silo.model.catalog.Person
import org.siloserver.silo.model.catalog.isAudiobookItemType
import org.siloserver.silo.model.catalog.personWorksFiltersForTv
import org.siloserver.silo.model.request.RequestMediaDetail
import org.siloserver.silo.model.request.requestPosterUrl
import org.siloserver.silo.network.ApiResult
import org.siloserver.silo.network.apiv2.CatalogContinuationV2
import org.siloserver.silo.network.apiv2.FanartPluginLogo
import org.siloserver.silo.network.apiv2.FanartPluginV2Api
import org.siloserver.silo.network.apiv2.PluginPersonProfile
import org.siloserver.silo.repository.CatalogRepository
import org.siloserver.silo.repository.RequestsRepository
import org.siloserver.silo.tv.ui.util.visibleOnTv
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.siloserver.silo.common.R as CommonR
import java.util.Locale

private const val TvPersonWorksPageSize = 60

/** Filmography media-type filter for ten-foot surfaces, mirroring the phone filter where applicable. */
enum class TvPersonMediaFilter(val key: String, @StringRes val title: Int, val mediaType: String?) {
    All("all", CommonR.string.person_filter_all, null),
    Movies("movie", CommonR.string.person_filter_movies, "movie"),
    Series("series", CommonR.string.person_filter_series, "series"),
    Audiobooks("audiobook", CommonR.string.person_filter_audiobooks, "audiobook"),
    Music("music", CommonR.string.person_filter_music, "music");

    companion object {
        fun fromKey(key: String): TvPersonMediaFilter? =
            entries.firstOrNull { it.key == key }
    }
}

private val TvPersonMediaFilters: List<TvPersonMediaFilter> =
    personWorksFiltersForTv().mapNotNull { TvPersonMediaFilter.fromKey(it.key) }

enum class TvPersonLibraryFilter(val key: String) {
    All("all"),
    InLibrary("inlib"),
    External("notlib"),
}

enum class TvPersonRoleFilter(val key: String) {
    All("all"),
    Acting("acting"),
    Crew("crew"),
}

/**
 * One credit row in the TV Filmography list — either a title already in the
 * viewer's Silo library ([InLibrary]) or an external TMDB credit ([External])
 * that previews live via `/api/v2/requests/detail/{media_type}/{tmdb_id}` and
 * opens the Request / Dummy detail page.
 */
@Immutable
sealed class TvFilmographyCredit {
    abstract val key: String
    abstract val title: String
    abstract val year: Int
    abstract val mediaType: String
    abstract val inLibrary: Boolean
    abstract val roleText: String
    abstract val isActing: Boolean
    abstract val isCrew: Boolean

    data class InLibrary(
        val item: BrowseItem,
        val libraryIndex: Int,
        override val roleText: String = "",
        override val isActing: Boolean = true,
        override val isCrew: Boolean = false,
    ) : TvFilmographyCredit() {
        override val key: String get() = "lib_${item.contentId}"
        override val title: String get() = item.title
        override val year: Int get() = item.year
        override val mediaType: String get() = item.type
        override val inLibrary: Boolean get() = true
    }

    data class External(
        val credit: ExternalFilmographyCredit,
        val detail: RequestMediaDetail? = null,
    ) : TvFilmographyCredit() {
        override val key: String get() = "ext_${credit.mediaType}_${credit.tmdbId}"
        override val title: String get() = detail?.title?.takeIf { it.isNotBlank() } ?: credit.title
        override val year: Int get() = detail?.year?.takeIf { it > 0 } ?: credit.year
        override val mediaType: String get() = credit.mediaType
        override val inLibrary: Boolean
            get() = !detail?.libraryContentId.isNullOrBlank() || !credit.matchedContentId.isNullOrBlank()
        override val roleText: String get() = credit.roleText
        override val isActing: Boolean get() = credit.isActing
        override val isCrew: Boolean get() = credit.isCrew
        val resolvedLibraryContentId: String?
            get() = detail?.libraryContentId?.takeIf { it.isNotBlank() }
                ?: credit.matchedContentId?.takeIf { it.isNotBlank() }
    }
}

internal fun externalDetailKey(mediaType: String, tmdbId: Int): String = "$mediaType:$tmdbId"

internal fun normalizeFilmographyTitle(raw: String): String =
    raw.lowercase(Locale.US)
        .replace(Regex("^the\\s+"), "")
        .replace(Regex("[^a-z0-9]"), "")

private fun mediaBucket(type: String): String = when (type.lowercase(Locale.US)) {
    "movie", "movies" -> "movie"
    "series", "show", "tv", "tv_show" -> "series"
    else -> type.lowercase(Locale.US)
}

/**
 * Merges in-library works with external filmography credits for [filter],
 * deduplicating any external credit already represented in [localItems] (by
 * normalized title + media type + year within ±1, or by matched
 * `libraryContentId`). Preserves server order for library-only lists, and sorts
 * merged lists chronologically (`year DESC`, in-library first within the same
 * year, then title).
 */
internal fun mergeFilmographyCredits(
    localItems: List<BrowseItem>,
    externalCredits: List<ExternalFilmographyCredit>,
    externalDetails: Map<String, RequestMediaDetail?>,
    filter: TvPersonMediaFilter,
): List<TvFilmographyCredit> {
    val matchingExternal = when (filter) {
        TvPersonMediaFilter.All -> externalCredits
        TvPersonMediaFilter.Movies -> externalCredits.filter { mediaBucket(it.mediaType) == "movie" }
        TvPersonMediaFilter.Series -> externalCredits.filter { mediaBucket(it.mediaType) == "series" }
        TvPersonMediaFilter.Audiobooks, TvPersonMediaFilter.Music -> emptyList()
    }
    if (matchingExternal.isEmpty()) {
        return localItems.mapIndexed { idx, item ->
            TvFilmographyCredit.InLibrary(item = item, libraryIndex = idx)
        }
    }

    val extByContentId = matchingExternal
        .mapNotNull { ext -> ext.matchedContentId?.takeIf { it.isNotBlank() }?.let { it to ext } }
        .toMap()

    val localRows = localItems.mapIndexed { idx, item ->
        val normTitle = normalizeFilmographyTitle(item.title)
        val bucket = mediaBucket(item.type)
        val matchedExt = extByContentId[item.contentId] ?: matchingExternal.firstOrNull { ext ->
            val extNorm = normalizeFilmographyTitle(ext.title)
            extNorm == normTitle &&
                mediaBucket(ext.mediaType) == bucket &&
                (item.year <= 0 || ext.year <= 0 || kotlin.math.abs(item.year - ext.year) <= 1)
        }
        TvFilmographyCredit.InLibrary(
            item = item,
            libraryIndex = idx,
            roleText = matchedExt?.roleText.orEmpty(),
            isActing = matchedExt?.isActing ?: true,
            isCrew = matchedExt?.isCrew ?: false,
        )
    }

    val localIds = localItems.mapTo(HashSet()) { it.contentId }
    val localFingerprints = localItems.map { item ->
        Triple(normalizeFilmographyTitle(item.title), mediaBucket(item.type), item.year)
    }

    val dedupedExternal = matchingExternal.mapNotNull { ext ->
        val detail = externalDetails[externalDetailKey(ext.mediaType, ext.tmdbId)]
        val knownLibId = detail?.libraryContentId ?: ext.matchedContentId
        if (knownLibId != null && knownLibId in localIds) {
            return@mapNotNull null
        }
        val extNorm = normalizeFilmographyTitle(detail?.title?.takeIf { it.isNotBlank() } ?: ext.title)
        val extBucket = mediaBucket(ext.mediaType)
        val extYear = detail?.year?.takeIf { it > 0 } ?: ext.year
        val matchesLocal = localFingerprints.any { (locTitle, locBucket, locYear) ->
            locTitle == extNorm &&
                locBucket == extBucket &&
                (locYear <= 0 || extYear <= 0 || kotlin.math.abs(locYear - extYear) <= 1)
        }
        if (matchesLocal) {
            null
        } else {
            TvFilmographyCredit.External(credit = ext, detail = detail)
        }
    }
    if (dedupedExternal.isEmpty()) return localRows

    return (localRows + dedupedExternal).sortedWith(
        compareByDescending<TvFilmographyCredit> { if (it.year > 0) it.year else -1 }
            .thenByDescending { it.inLibrary }
            .thenBy { it.title.lowercase(Locale.US) },
    )
}

data class TvPersonDetailUiState(
    val isLoading: Boolean = true,
    val person: Person? = null,
    val department: String? = null,
    val items: List<BrowseItem> = emptyList(),
    val isLoadingItems: Boolean = false,
    val selectedFilter: TvPersonMediaFilter = TvPersonMediaFilter.All,
    val selectedLibraryFilter: TvPersonLibraryFilter = TvPersonLibraryFilter.All,
    val selectedRoleFilter: TvPersonRoleFilter = TvPersonRoleFilter.All,
    val availableFilters: List<TvPersonMediaFilter> =
        TvPersonMediaFilters.filterNot { it == TvPersonMediaFilter.Audiobooks },
    val totalItems: Int = 0,
    val hasMore: Boolean = false,
    val pagingError: UiText? = null,
    val error: UiText? = null,
    /** Cached clearlogo URLs keyed by contentId (null value = checked, none available). */
    val creditLogos: Map<String, String?> = emptyMap(),
    /** Cached plugin fallback clearlogos keyed by contentId for in-library items lacking local logoUrl. */
    val creditPluginLogos: Map<String, FanartPluginLogo?> = emptyMap(),
    /** Broader film & series credits beyond the local library. */
    val externalCredits: List<ExternalFilmographyCredit> = emptyList(),
    val isLoadingExternal: Boolean = false,
    /** Cached RequestMediaDetail keyed by `"$mediaType:$tmdbId"` (null = checked, unavailable). */
    val externalDetails: Map<String, RequestMediaDetail?> = emptyMap(),
    /** Dynamically pulled clearlogos (TMDB / fanart.tv) keyed by `"$mediaType:$tmdbId"`. */
    val externalLogos: Map<String, FanartPluginLogo?> = emptyMap(),
) {
    /** All merged credits for the active media-type tab before library/role sub-filtering. */
    val allMergedForMediaTab: List<TvFilmographyCredit>
        get() = mergeFilmographyCredits(
            localItems = items,
            externalCredits = externalCredits,
            externalDetails = externalDetails,
            filter = selectedFilter,
        )

    val mergedCredits: List<TvFilmographyCredit>
        get() = allMergedForMediaTab.filter { credit ->
            val libMatch = when (selectedLibraryFilter) {
                TvPersonLibraryFilter.All -> true
                TvPersonLibraryFilter.InLibrary -> credit.inLibrary
                TvPersonLibraryFilter.External -> !credit.inLibrary
            }
            val roleMatch = when (selectedRoleFilter) {
                TvPersonRoleFilter.All -> true
                TvPersonRoleFilter.Acting -> credit.isActing
                TvPersonRoleFilter.Crew -> credit.isCrew
            }
            libMatch && roleMatch
        }

    val hasExternalCredits: Boolean
        get() = allMergedForMediaTab.any { !it.inLibrary }

    val hasBothRoles: Boolean
        get() = allMergedForMediaTab.any { it.isActing } && allMergedForMediaTab.any { it.isCrew }

    val libraryCreditCount: Int
        get() = totalItems.coerceAtLeast(items.size)
}

/**
 * Drives the Android TV person detail screen — the cast/crew profile plus their
 * complete filmography (local library items merged with external TMDB credits
 * when [externalFilmographyLoader] is provided).
 */
class TvPersonDetailViewModel(
    private val catalogRepository: CatalogRepository,
    private val personId: Long,
    private val personalDataRepository: org.siloserver.silo.repository.PersonalDataRepository? = null,
    private val showAudiobooksProvider: suspend () -> Boolean = { true },
    private val externalFilmographyLoader: TvExternalFilmographyLoader? = null,
    private val requestsRepository: RequestsRepository? = null,
    private val fanartPluginApi: FanartPluginV2Api? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TvPersonDetailUiState())
    val uiState: StateFlow<TvPersonDetailUiState> = _uiState.asStateFlow()

    // The chip row is the intersection of two independently-loaded gates;
    // either may resolve first, so each stores its result and recomputes.
    private val showAudiobooksDeferred = viewModelScope.async { showAudiobooksProvider() }
    private var libraryGatedFilters: List<TvPersonMediaFilter> =
        TvPersonMediaFilters.filterNot { it == TvPersonMediaFilter.Audiobooks }
    private var filtersWithContent: Set<TvPersonMediaFilter>? = null
    private var externalFiltersWithContent: Set<TvPersonMediaFilter> = emptySet()

    init {
        viewModelScope.launch {
            val allowAudiobooks = showAudiobooksDeferred.await()
            val result = personalDataRepository?.listUserLibraries()
            val types = (result as? ApiResult.Success)?.data
                ?.map { it.type.lowercase() }
                ?.toSet()
            libraryGatedFilters = TvPersonMediaFilters.filter { filter ->
                when (filter) {
                    TvPersonMediaFilter.Audiobooks ->
                        allowAudiobooks && (
                            types == null ||
                                types.any { org.siloserver.silo.model.navigation.isAudiobookLikeLibraryType(it) }
                            )
                    TvPersonMediaFilter.Music ->
                        types == null || types.any { it == "music" || it == "audio" }
                    else -> true
                }
            }
            recomputeAvailableFilters()
        }
    }

    init {
        viewModelScope.launch {
            if (personId <= 0L) return@launch
            val allowAudiobooks = showAudiobooksDeferred.await()
            val probed = TvPersonMediaFilters
                .filter { it.mediaType != null && (allowAudiobooks || it != TvPersonMediaFilter.Audiobooks) }
                .map { filter ->
                    async {
                        val result = catalogRepository.getPersonItems(
                            personId = personId,
                            mediaType = filter.mediaType,
                            limit = 1,
                        )
                        filter to (result as? ApiResult.Success)?.data?.total
                    }
                }
                .awaitAll()
            filtersWithContent = probed
                .filter { (_, total) -> total == null || total > 0 }
                .map { (filter, _) -> filter }
                .toSet()
            recomputeAvailableFilters()
        }
    }

    private fun recomputeAvailableFilters() {
        val withContent = filtersWithContent
        val gated = libraryGatedFilters.filter { filter ->
            filter == TvPersonMediaFilter.All ||
                withContent == null ||
                filter in withContent ||
                filter in externalFiltersWithContent
        }
        _uiState.update { state ->
            state.copy(
                availableFilters = gated,
                selectedFilter = if (state.selectedFilter in gated) state.selectedFilter else TvPersonMediaFilter.All,
            )
        }
    }

    private var resolvedCatalogPersonId: Long = personId.takeIf { it > 0L } ?: 0L

    init {
        if (personId != 0L) reload()
    }

    fun reload() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            if (personId < 0L) {
                loadExternalOnlyPerson(tmdbPersonId = (-personId).toInt())
                return@launch
            }
            when (val result = catalogRepository.getPerson(personId)) {
                is ApiResult.Success -> {
                    resolvedCatalogPersonId = result.data.id
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            person = result.data,
                            error = null,
                        )
                    }
                    loadItems(_uiState.value.selectedFilter, reset = true)
                    loadExternalFilmography(result.data)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = result.errorText(CommonR.string.person_error_loadFailed),
                    )
                }
                is ApiResult.NetworkError -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = UiText.Res(CommonR.string.catalog_error_network),
                    )
                }
            }
        }
    }

    private suspend fun loadExternalOnlyPerson(tmdbPersonId: Int) {
        val profile = fanartPluginApi?.getPersonFilmography(tmdbPersonId)
        if (profile == null) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    error = UiText.Res(CommonR.string.person_error_loadFailed),
                )
            }
            return
        }
        val siloId = profile.siloPersonId ?: 0L
        resolvedCatalogPersonId = siloId
        val syntheticPerson = Person(
            id = if (siloId > 0L) siloId else personId,
            name = profile.name,
            bio = profile.biography,
            birthDate = profile.birthday,
            deathDate = profile.deathday,
            birthplace = profile.birthplace,
            photoUrl = profile.photoPath?.let { p ->
                if (p.startsWith("http://", ignoreCase = true) || p.startsWith("https://", ignoreCase = true)) p
                else requestPosterUrl(p)
            },
            tmdbId = profile.tmdbId.toString(),
        )
        val credits = profile.toExternalCredits()
        externalFiltersWithContent = buildSet {
            if (credits.any { mediaBucket(it.mediaType) == "movie" }) add(TvPersonMediaFilter.Movies)
            if (credits.any { mediaBucket(it.mediaType) == "series" }) add(TvPersonMediaFilter.Series)
        }
        _uiState.update {
            it.copy(
                isLoading = false,
                person = syntheticPerson,
                department = profile.department,
                externalCredits = credits,
                isLoadingExternal = false,
                error = null,
            )
        }
        recomputeAvailableFilters()
        if (siloId > 0L) {
            loadItems(_uiState.value.selectedFilter, reset = true)
        }
        prewarmExternalDetails(credits.take(4))
        prewarmAllExternalLogos(credits)
    }

    private fun enrichPersonFromPluginIfNeeded(person: Person, profile: PluginPersonProfile?) {
        if (profile == null) return
        val mergedPerson = person.copy(
            bio = person.bio?.takeIf { it.isNotBlank() } ?: profile.biography,
            birthDate = person.birthDate?.takeIf { it.isNotBlank() } ?: profile.birthday,
            deathDate = person.deathDate?.takeIf { it.isNotBlank() } ?: profile.deathday,
            birthplace = person.birthplace?.takeIf { it.isNotBlank() } ?: profile.birthplace,
            photoUrl = person.photoUrl?.takeIf { it.isNotBlank() } ?: profile.photoPath?.let { p ->
                if (p.startsWith("http://", ignoreCase = true) || p.startsWith("https://", ignoreCase = true)) p
                else requestPosterUrl(p)
            },
            tmdbId = person.tmdbId?.takeIf { it.isNotBlank() } ?: profile.tmdbId.toString(),
        )
        _uiState.update {
            it.copy(
                person = mergedPerson,
                department = it.department ?: profile.department,
            )
        }
    }

    private var externalLoadJob: Job? = null
    private var externalPrewarmJob: Job? = null
    private var externalLogosBatchJob: Job? = null
    private val inFlightExternalKeys = mutableSetOf<String>()
    private val inFlightExternalLogoKeys = mutableSetOf<String>()
    private val externalDetailSemaphore = Semaphore(permits = 2)
    private val externalLogoSemaphore = Semaphore(permits = 4)

    private fun loadExternalFilmography(person: Person) {
        val loader = externalFilmographyLoader
        val api = fanartPluginApi
        if (loader == null && api == null) return
        externalLoadJob?.cancel()
        externalLoadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingExternal = true) }
            // Enrich person bio/photo/birthplace when community.filmography has a cached or live profile
            val pluginProfile = if (api != null) {
                val tid = person.tmdbId?.trim()?.toIntOrNull()?.takeIf { it > 0 }
                    ?: api.resolvePersonTmdbId(person.id.takeIf { it > 0L }, person.name)
                tid?.let { api.getPersonFilmography(it) }
            } else {
                null
            }
            enrichPersonFromPluginIfNeeded(person, pluginProfile)
            val credits = when {
                pluginProfile != null && pluginProfile.credits.isNotEmpty() -> pluginProfile.toExternalCredits()
                loader != null -> runCatching { loader.loadCredits(person) }.getOrElse { emptyList() }
                else -> emptyList()
            }
            externalFiltersWithContent = buildSet {
                if (credits.any { mediaBucket(it.mediaType) == "movie" }) add(TvPersonMediaFilter.Movies)
                if (credits.any { mediaBucket(it.mediaType) == "series" }) add(TvPersonMediaFilter.Series)
            }
            _uiState.update {
                it.copy(
                    externalCredits = credits,
                    isLoadingExternal = false,
                )
            }
            recomputeAvailableFilters()
            prewarmExternalDetails(credits.take(4))
            prewarmAllExternalLogos(credits)
        }
    }

    private fun prewarmAllExternalLogos(credits: List<ExternalFilmographyCredit>) {
        val api = fanartPluginApi ?: return
        if (credits.isEmpty()) return
        externalLogosBatchJob?.cancel()
        externalLogosBatchJob = viewModelScope.launch {
            for (chunk in credits.take(48).chunked(6)) {
                val resolvedChunk = chunk.mapNotNull { credit ->
                    val key = externalDetailKey(credit.mediaType, credit.tmdbId)
                    if (_uiState.value.externalLogos.containsKey(key) || !inFlightExternalLogoKeys.add(key)) {
                        null
                    } else {
                        async {
                            try {
                                externalLogoSemaphore.withPermit {
                                    val cachedDet = _uiState.value.externalDetails[key]
                                    val logo = runCatching {
                                        api.getTitleLogo(
                                            mediaType = credit.mediaType,
                                            tmdbId = credit.tmdbId,
                                            tvdbId = cachedDet?.tvdbId,
                                            title = cachedDet?.title?.takeIf { it.isNotBlank() } ?: credit.title,
                                            year = cachedDet?.year?.takeIf { it > 0 } ?: credit.year,
                                        )
                                    }.getOrNull()
                                    key to logo
                                }
                            } finally {
                                inFlightExternalLogoKeys.remove(key)
                            }
                        }
                    }
                }.awaitAll()
                if (resolvedChunk.isNotEmpty()) {
                    _uiState.update { state ->
                        state.copy(externalLogos = state.externalLogos + resolvedChunk)
                    }
                }
            }
        }
    }

    private fun prewarmExternalDetails(credits: List<ExternalFilmographyCredit>) {
        if ((requestsRepository == null && fanartPluginApi == null) || credits.isEmpty()) return
        externalPrewarmJob?.cancel()
        externalPrewarmJob = viewModelScope.launch {
            credits.map { credit ->
                async {
                    externalDetailSemaphore.withPermit {
                        fetchAndCacheExternalDetail(credit.mediaType, credit.tmdbId)
                    }
                }
            }.awaitAll()
        }
    }

    /** Live-hydrates a focused non-library credit + its clearlogo from metadata providers. */
    fun prefetchExternalDetail(mediaType: String, tmdbId: Int) {
        if (tmdbId <= 0) return
        val key = externalDetailKey(mediaType, tmdbId)
        if (fanartPluginApi != null && !_uiState.value.externalLogos.containsKey(key) && inFlightExternalLogoKeys.add(key)) {
            viewModelScope.launch {
                fetchAndCacheExternalLogo(mediaType, tmdbId)
            }
        }
        if (requestsRepository == null && fanartPluginApi == null) return
        if (_uiState.value.externalDetails.containsKey(key)) return
        if (!inFlightExternalKeys.add(key)) return
        viewModelScope.launch {
            fetchAndCacheExternalDetail(mediaType, tmdbId)
        }
    }

    private suspend fun fetchAndCacheExternalLogo(mediaType: String, tmdbId: Int) {
        val api = fanartPluginApi ?: return
        val key = externalDetailKey(mediaType, tmdbId)
        if (_uiState.value.externalLogos.containsKey(key)) {
            inFlightExternalLogoKeys.remove(key)
            return
        }
        try {
            val cachedDet = _uiState.value.externalDetails[key]
            val creditMeta = _uiState.value.externalCredits.firstOrNull {
                externalDetailKey(it.mediaType, it.tmdbId) == key
            }
            val cachedTvdbId = cachedDet?.tvdbId
            var logo = runCatching {
                api.getTitleLogo(
                    mediaType = mediaType,
                    tmdbId = tmdbId,
                    tvdbId = cachedTvdbId,
                    title = cachedDet?.title?.takeIf { it.isNotBlank() } ?: creditMeta?.title,
                    year = cachedDet?.year?.takeIf { it > 0 } ?: creditMeta?.year,
                )
            }.getOrNull()
            // For TV series where TMDB didn't have a logo and tvdbId wasn't loaded yet, fetch detail once for tvdbId
            if (logo == null && mediaBucket(mediaType) == "series" && cachedTvdbId == null && requestsRepository != null) {
                val det = (requestsRepository.detail("series", tmdbId) as? ApiResult.Success)?.data
                if (det != null) {
                    _uiState.update { state ->
                        if (state.externalDetails.containsKey(key)) state
                        else state.copy(externalDetails = state.externalDetails + (key to det))
                    }
                    val resolvedTvdbId = det.tvdbId
                    if (resolvedTvdbId != null && resolvedTvdbId > 0) {
                        logo = runCatching {
                            api.getMediaLogo(mediaType = "series", tmdbId = tmdbId, tvdbId = resolvedTvdbId)
                        }.getOrNull()
                    }
                }
            }
            _uiState.update { state ->
                state.copy(externalLogos = state.externalLogos + (key to logo))
            }
        } finally {
            inFlightExternalLogoKeys.remove(key)
        }
    }

    private suspend fun fetchAndCacheExternalDetail(mediaType: String, tmdbId: Int) {
        val repo = requestsRepository
        val fanartApi = fanartPluginApi
        if (repo == null && fanartApi == null) return
        val key = externalDetailKey(mediaType, tmdbId)
        if (_uiState.value.externalDetails.containsKey(key)) {
            inFlightExternalKeys.remove(key)
            return
        }
        try {
            val normalizedType = if (mediaBucket(mediaType) == "series") "series" else "movie"
            val creditMeta = _uiState.value.externalCredits.firstOrNull {
                externalDetailKey(it.mediaType, it.tmdbId) == key
            }
            var detail = repo?.let { (it.detail(normalizedType, tmdbId) as? ApiResult.Success)?.data }
            if (detail == null && fanartApi != null) {
                detail = runCatching {
                    fanartApi.getTitleDetail(
                        mediaType = normalizedType,
                        tmdbId = tmdbId,
                        title = creditMeta?.title,
                        year = creditMeta?.year,
                    )
                }.getOrNull()
            }
            if (detail != null && detail.logoUrl.isNullOrBlank() && fanartApi != null) {
                val existingLogo = _uiState.value.externalLogos[key]
                val fanart = existingLogo ?: runCatching {
                    fanartApi.getTitleLogo(
                        mediaType = normalizedType,
                        tmdbId = detail.tmdbId.takeIf { it > 0 } ?: tmdbId,
                        tvdbId = detail.tvdbId,
                        title = detail.title.takeIf { it.isNotBlank() } ?: creditMeta?.title,
                        year = detail.year?.takeIf { it > 0 } ?: creditMeta?.year,
                    )
                }.getOrNull()
                if (fanart != null && !_uiState.value.externalLogos.containsKey(key)) {
                    _uiState.update { state ->
                        state.copy(externalLogos = state.externalLogos + (key to fanart))
                    }
                }
                val fallbackUrl = fanart?.fallbackUrl
                if (!fallbackUrl.isNullOrBlank()) {
                    detail = detail.copy(logoUrl = fallbackUrl)
                }
            }
            _uiState.update { state ->
                state.copy(externalDetails = state.externalDetails + (key to detail))
            }
        } finally {
            inFlightExternalKeys.remove(key)
        }
    }

    fun applyFilter(filter: TvPersonMediaFilter) {
        val state = _uiState.value
        if (filter == state.selectedFilter && state.pagingError == null) return
        _uiState.update { it.copy(selectedFilter = filter, items = emptyList()) }
        if (resolvedCatalogPersonId > 0L) {
            loadItems(filter, reset = true)
        }
    }

    fun applyLibraryFilter(filter: TvPersonLibraryFilter) {
        _uiState.update { state ->
            if (state.selectedLibraryFilter == filter) state
            else state.copy(selectedLibraryFilter = filter)
        }
    }

    fun applyRoleFilter(filter: TvPersonRoleFilter) {
        _uiState.update { state ->
            if (state.selectedRoleFilter == filter) state
            else state.copy(selectedRoleFilter = filter)
        }
    }

    /** Re-runs the failed page-0 load for the active filter (retry button). */
    fun retryItems() {
        if (resolvedCatalogPersonId > 0L) {
            loadItems(_uiState.value.selectedFilter, reset = true)
        }
    }

    private var itemsGeneration = 0
    private var continuation: CatalogContinuationV2? = null
    private var logoBatchJob: Job? = null
    private val inFlightLogoIds = mutableSetOf<String>()
    private val logoFetchSemaphore = Semaphore(permits = 6)

    private fun prefetchAllCreditLogos(items: List<BrowseItem>, reset: Boolean) {
        if (reset) {
            logoBatchJob?.cancel()
            inFlightLogoIds.clear()
        }
        // Focused credits always hydrate on-demand via prefetchCreditLogo; background
        // batch prewarming only runs when the live plugin API is wired.
        if (fanartPluginApi == null) return
        val missingIds = items
            .take(24)
            .map { it.contentId }
            .filter { id ->
                id.isNotBlank() &&
                    !_uiState.value.creditLogos.containsKey(id) &&
                    inFlightLogoIds.add(id)
            }
        if (missingIds.isEmpty()) return

        logoBatchJob = viewModelScope.launch {
            for (chunk in missingIds.chunked(6)) {
                val batchResults = chunk.map { contentId ->
                    async {
                        try {
                            logoFetchSemaphore.withPermit {
                                resolveLibraryItemLogo(contentId)
                            }
                        } finally {
                            inFlightLogoIds.remove(contentId)
                        }
                    }
                }.awaitAll().filterNotNull()
                if (batchResults.isNotEmpty()) {
                    _uiState.update { state ->
                        val urlUpdates = batchResults.associate { (id, url, _) -> id to url }
                        val pluginUpdates = batchResults
                            .mapNotNull { (id, _, pLogo) -> pLogo?.let { id to it } }
                            .toMap()
                        state.copy(
                            creditLogos = state.creditLogos + urlUpdates,
                            creditPluginLogos = if (pluginUpdates.isNotEmpty()) {
                                state.creditPluginLogos + pluginUpdates
                            } else {
                                state.creditPluginLogos
                            },
                        )
                    }
                }
            }
        }
    }

    /** High-priority single-item lookup if the user focuses an item before its batch turn. */
    fun prefetchCreditLogo(contentId: String) {
        if (contentId.isBlank() || _uiState.value.creditLogos.containsKey(contentId)) return
        if (!inFlightLogoIds.add(contentId)) return
        viewModelScope.launch {
            fetchAndCacheLogo(contentId)
        }
    }

    private suspend fun resolveLibraryItemLogo(contentId: String): Triple<String, String?, FanartPluginLogo?>? {
        val result = catalogRepository.getItemDetailForPrefetch(contentId)
        if (result !is ApiResult.Success) return null
        val det = result.data
        var url = det.logoUrl?.takeIf { it.isNotBlank() }
        var pluginLogo: FanartPluginLogo? = null
        val api = fanartPluginApi
        if (url == null && api != null) {
            pluginLogo = runCatching {
                api.getTitleLogo(
                    mediaType = det.type,
                    tmdbId = det.tmdbId?.trim()?.toIntOrNull(),
                    tvdbId = det.tvdbId?.trim()?.toIntOrNull(),
                    title = det.title,
                    year = det.year.takeIf { it > 0 },
                )
            }.getOrNull()
            url = pluginLogo?.fallbackUrl?.takeIf { it.isNotBlank() }
        }
        return Triple(contentId, url, pluginLogo)
    }

    private suspend fun fetchAndCacheLogo(contentId: String) {
        try {
            val resolved = resolveLibraryItemLogo(contentId) ?: return
            val (id, url, pluginLogo) = resolved
            _uiState.update { state ->
                state.copy(
                    creditLogos = state.creditLogos + (id to url),
                    creditPluginLogos = if (pluginLogo != null) {
                        state.creditPluginLogos + (id to pluginLogo)
                    } else {
                        state.creditPluginLogos
                    },
                )
            }
        } finally {
            inFlightLogoIds.remove(contentId)
        }
    }

    fun loadMoreIfNeeded() {
        val state = _uiState.value
        if (state.pagingError != null || !state.hasMore || state.isLoadingItems) return
        loadItems(state.selectedFilter, reset = false)
    }

    private fun resetPaging() {
        continuation = null
    }

    private fun loadItems(filter: TvPersonMediaFilter, reset: Boolean) {
        val targetPersonId = resolvedCatalogPersonId
        if (targetPersonId <= 0L) return
        val gen = if (reset) ++itemsGeneration else itemsGeneration
        if (reset) resetPaging()
        viewModelScope.launch {
            val allowAudiobooks = showAudiobooksDeferred.await()
            _uiState.update {
                it.copy(
                    isLoadingItems = true,
                    pagingError = null,
                    items = if (reset) emptyList() else it.items,
                    totalItems = if (reset) 0 else it.totalItems,
                    hasMore = if (reset) false else it.hasMore,
                )
            }
            val result = catalogRepository.getPersonItems(
                personId = targetPersonId,
                mediaType = filter.mediaType,
                continuation = continuation,
                limit = TvPersonWorksPageSize,
            )
            // Drop a stale response from a superseded filter selection.
            if (gen != itemsGeneration) return@launch
            when (result) {
                is ApiResult.Success -> {
                    continuation = result.data.continuation
                    val visibleItems = result.data.items
                        .visibleOnTv()
                        .filter { allowAudiobooks || !isAudiobookItemType(it.type) }
                    _uiState.update {
                        it.copy(
                            isLoadingItems = false,
                            items = if (reset) visibleItems else it.items + visibleItems,
                            totalItems = result.data.total,
                            hasMore = result.data.hasMore,
                            pagingError = null,
                        )
                    }
                    prefetchAllCreditLogos(visibleItems, reset = reset)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isLoadingItems = false,
                        pagingError = result.errorText(CommonR.string.person_error_worksFailed),
                        hasMore = if (reset) true else it.hasMore,
                    )
                }
                is ApiResult.NetworkError -> _uiState.update {
                    it.copy(
                        isLoadingItems = false,
                        pagingError = UiText.Res(CommonR.string.catalog_error_network),
                        hasMore = if (reset) true else it.hasMore,
                    )
                }
            }
        }
    }
}
