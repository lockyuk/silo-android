package org.siloserver.silo.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import org.siloserver.silo.model.calendar.CalendarDay
import org.siloserver.silo.model.calendar.CalendarFilter
import org.siloserver.silo.model.calendar.CalendarItem
import org.siloserver.silo.network.ApiResult
import org.siloserver.silo.repository.CalendarRepository
import org.siloserver.silo.util.IsoDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import org.siloserver.silo.common.i18n.SharedString
import org.siloserver.silo.common.i18n.UiText
import org.siloserver.silo.common.i18n.errorText
import org.siloserver.silo.network.AuthScopeSnapshot

enum class CalendarViewMode {
    Week,
    Month,
}

data class CalendarUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    /** ISO "YYYY-MM-DD" for the platform's current date. */
    val today: String = "",
    /** Monday anchoring the visible week, ISO "YYYY-MM-DD". */
    val weekStart: String = "",
    /** First day of the visible month ("YYYY-MM-01"). */
    val monthStart: String = "",
    /** Active calendar presentation: weekly (7 days) or monthly (full month grid + agenda). */
    val viewMode: CalendarViewMode = CalendarViewMode.Week,
    /**
     * The day highlighted in the week strip or month grid, ISO "YYYY-MM-DD".
     * Independent of [today]: defaults to / follows [today] when the visible
     * period is current, otherwise the first day of the visible period.
     */
    val selectedDay: String = "",
    val filter: String = CalendarFilter.Following,
    val libraryId: Int? = null,
    /** Server-grouped day buckets for the visible range. */
    val days: List<CalendarDay> = emptyList(),
    val error: UiText? = null,
) {
    /** The 7 ISO dates of the visible week, Monday first. */
    val weekDates: List<String>
        get() = if (weekStart.isBlank()) emptyList() else (0L..6L).map { IsoDate.plusDays(weekStart, it) }

    val weekEnd: String
        get() = if (weekStart.isBlank()) "" else IsoDate.plusDays(weekStart, 6)

    /** All ISO dates of the visible month ("YYYY-MM-01" .. month end). */
    val monthDates: List<String>
        get() = if (monthStart.isBlank()) emptyList() else IsoDate.monthDates(monthStart)

    val monthEnd: String
        get() = if (monthStart.isBlank()) "" else IsoDate.monthEnd(monthStart)

    /** Visible dates for the active [viewMode]. */
    val visibleDates: List<String>
        get() = when (viewMode) {
            CalendarViewMode.Week -> weekDates
            CalendarViewMode.Month -> monthDates
        }

    val rangeStart: String
        get() = when (viewMode) {
            CalendarViewMode.Week -> weekStart
            CalendarViewMode.Month -> monthStart
        }

    val rangeEnd: String
        get() = when (viewMode) {
            CalendarViewMode.Week -> weekEnd
            CalendarViewMode.Month -> monthEnd
        }

    val isCurrentWeek: Boolean
        get() = today.isNotBlank() && weekStart == IsoDate.weekStart(today)

    val isCurrentMonth: Boolean
        get() = today.isNotBlank() && monthStart == IsoDate.monthStart(today)

    val isCurrentPeriod: Boolean
        get() = when (viewMode) {
            CalendarViewMode.Week -> isCurrentWeek
            CalendarViewMode.Month -> isCurrentMonth
        }

    val hasAnyItems: Boolean
        get() = days.any { it.items.isNotEmpty() }

    fun itemsFor(date: String): List<CalendarItem> =
        days.firstOrNull { it.date == date }?.items.orEmpty()
}

/**
 * Remembers the user's Following / Trending / All choice across launches
 * (iOS: `UserDefaults["calendar.filter"]`). Platforms back it with their
 * preference store; tests use [InMemory].
 */
interface CalendarFilterStore {
    fun read(): String?
    fun write(filter: String)

    class InMemory(private var value: String? = null) : CalendarFilterStore {
        override fun read(): String? = value
        override fun write(filter: String) { value = filter }
    }
}

/**
 * Shared calendar/upcoming ViewModel (pattern: RequestsViewModels). The
 * platform supplies "today" and the IANA timezone so week math stays
 * deterministic in commonTest — no Clock.System defaults baked in.
 *
 * Responses are cached per original authority and (week, filter, library) for the ViewModel's
 * lifetime and served stale-while-revalidate (iOS `CalendarViewModel`):
 * paging back to a week or flipping a filter you have already seen renders
 * instantly and quietly refreshes behind, instead of blanking the agenda.
 */
class CalendarViewModel(
    private val repository: CalendarRepository,
    private val timezoneId: String,
    private val todayProvider: () -> String,
    private val filterStore: CalendarFilterStore = CalendarFilterStore.InMemory(),
) : ViewModel() {

    private data class CacheKey(
        val rangeStart: String,
        val rangeEnd: String,
        val filter: String,
        val libraryId: Int?,
    )

    private var cacheOwner: AuthScopeSnapshot? = null
    private val cache = HashMap<CacheKey, List<CalendarDay>>()

    private val CalendarUiState.cacheKey: CacheKey
        get() = CacheKey(rangeStart, rangeEnd, filter, libraryId)

    /**
     * Monotonically increasing counter incremented on every fetch start.
     * Each in-flight coroutine captures the value at launch time and skips
     * state writes when a newer fetch has already started — preventing a
     * slow/stale response from overwriting a more-recent result.
     */
    private var loadGeneration = 0

    private val _uiState: MutableStateFlow<CalendarUiState>
    val uiState: StateFlow<CalendarUiState>

    init {
        val today = todayProvider()
        _uiState = MutableStateFlow(
            CalendarUiState(
                today = today,
                weekStart = IsoDate.weekStart(today),
                monthStart = IsoDate.monthStart(today),
                selectedDay = today,
                filter = filterStore.read()?.takeIf { it.isNotBlank() } ?: CalendarFilter.Following,
            ),
        )
        uiState = _uiState.asStateFlow()
        load()
    }

    fun load() = startLoad(false)
    fun refresh() = startLoad(true)

    private fun startLoad(refresh: Boolean) {
        val generation = ++loadGeneration
        val state = _uiState.value
        viewModelScope.launch {
            val owner = repository.capture()
            if (generation != loadGeneration || !currentCoroutineContext().isActive) return@launch
            val valid = owner != null && repository.current(owner)
            if (generation != loadGeneration || !currentCoroutineContext().isActive) return@launch
            if (!valid || owner == null) {
                cache.clear(); cacheOwner = null
                _uiState.update { it.copy(days = emptyList(), isLoading = false, isRefreshing = false, error = UiText.Key(SharedString.CalendarSignedOut)) }
                return@launch
            }
            val sameOwner = cacheOwner == owner
            if (!sameOwner) { cache.clear(); cacheOwner = owner }
            if (refresh) cache.remove(state.cacheKey)
            val cached = cache[state.cacheKey]
            _uiState.update { it.copy(days = if (refresh && sameOwner) it.days else cached.orEmpty(), isLoading = !refresh && cached == null,
                isRefreshing = refresh, error = null, today = todayProvider()) }
            fetch(generation, state, owner)
        }
    }

    fun nextWeek() = moveWeek(7)

    fun prevWeek() = moveWeek(-7)

    fun nextMonth() = moveMonth(1)

    fun prevMonth() = moveMonth(-1)

    fun nextPeriod() = when (_uiState.value.viewMode) {
        CalendarViewMode.Week -> nextWeek()
        CalendarViewMode.Month -> nextMonth()
    }

    fun prevPeriod() = when (_uiState.value.viewMode) {
        CalendarViewMode.Week -> prevWeek()
        CalendarViewMode.Month -> prevMonth()
    }

    fun setViewMode(mode: CalendarViewMode) {
        val current = _uiState.value
        if (mode == current.viewMode) return
        val anchor = current.selectedDay.takeIf { it.isNotBlank() } ?: current.today
        _uiState.update {
            when (mode) {
                CalendarViewMode.Month -> {
                    val mStart = IsoDate.monthStart(anchor)
                    val sel = if (mStart == IsoDate.monthStart(it.today)) it.today else anchor
                    it.copy(viewMode = mode, monthStart = mStart, selectedDay = sel)
                }
                CalendarViewMode.Week -> {
                    val wStart = IsoDate.weekStart(anchor)
                    val sel = if (wStart == IsoDate.weekStart(it.today)) it.today else anchor
                    it.copy(viewMode = mode, weekStart = wStart, selectedDay = sel)
                }
            }
        }
        load()
    }

    fun goToToday() {
        val today = todayProvider()
        val weekStart = IsoDate.weekStart(today)
        val monthStart = IsoDate.monthStart(today)
        val current = _uiState.value
        val alreadyOnCurrentPeriod = when (current.viewMode) {
            CalendarViewMode.Week -> weekStart == current.weekStart
            CalendarViewMode.Month -> monthStart == current.monthStart
        }
        if (alreadyOnCurrentPeriod) {
            _uiState.update { it.copy(today = today, selectedDay = today) }
            return
        }
        _uiState.update {
            it.copy(
                today = today,
                weekStart = weekStart,
                monthStart = monthStart,
                selectedDay = today,
            )
        }
        load()
    }

    /** Highlight a day in the week strip or month grid (no fetch — the period is already loaded). */
    fun selectDay(date: String) {
        if (date == _uiState.value.selectedDay) return
        _uiState.update { it.copy(selectedDay = date) }
    }

    fun setFilter(filter: String) {
        if (filter == _uiState.value.filter) return
        filterStore.write(filter)
        _uiState.update { it.copy(filter = filter) }
        load()
    }

    fun setLibrary(libraryId: Int?) {
        if (libraryId == _uiState.value.libraryId) return
        _uiState.update { it.copy(libraryId = libraryId) }
        load()
    }

    private fun moveWeek(days: Long) {
        _uiState.update {
            val weekStart = IsoDate.plusDays(it.weekStart, days)
            // Keep the highlight on a day inside the visible week: today when
            // paging back onto the current week, otherwise the week's Monday.
            val selectedDay = if (weekStart == IsoDate.weekStart(it.today)) it.today else weekStart
            it.copy(
                weekStart = weekStart,
                monthStart = IsoDate.monthStart(selectedDay),
                selectedDay = selectedDay,
            )
        }
        load()
    }

    private fun moveMonth(months: Int) {
        _uiState.update {
            val monthStart = IsoDate.plusMonths(it.monthStart.ifBlank { it.today }, months)
            val selectedDay = if (monthStart == IsoDate.monthStart(it.today)) it.today else monthStart
            it.copy(
                monthStart = monthStart,
                weekStart = IsoDate.weekStart(selectedDay),
                selectedDay = selectedDay,
            )
        }
        load()
    }

    private suspend fun fetch(generation: Int, state: CalendarUiState, owner: AuthScopeSnapshot) {
        val result = repository.getCalendar(
            start = state.rangeStart,
            end = state.rangeEnd,
            filter = state.filter,
            libraryId = state.libraryId,
            timezone = timezoneId,
            owner = owner,
        )
        // Discard the result if a newer fetch has already started.
        val valid = repository.current(owner)
        if (generation != loadGeneration || !currentCoroutineContext().isActive) return
        if (!valid) {
            cache.clear(); cacheOwner = null
            _uiState.update { it.copy(days = emptyList(), isLoading = false, isRefreshing = false) }
            return
        }
        when (result) {
            is ApiResult.Success -> {
                cache[state.cacheKey] = result.data.events
                _uiState.update {
                    it.copy(isLoading = false, isRefreshing = false, days = result.data.events, error = null)
                }
            }
            is ApiResult.Error, is ApiResult.NetworkError -> _uiState.update {
                // Keep showing cached rows on failure; only an empty screen
                // becomes an error screen (iOS: error set only if days.isEmpty).
                it.copy(
                    isLoading = false,
                    isRefreshing = false,
                    error = if (it.days.isEmpty()) result.errorText(SharedString.CalendarLoadFailed) else null,
                )
            }
        }
    }
}
