package org.siloserver.silo.tv.ui.screens.calendar

import org.siloserver.silo.model.calendar.CalendarItem
import org.siloserver.silo.model.catalog.EpisodeListItem
import org.siloserver.silo.model.catalog.ItemDetail

/**
 * Lightweight process-local cache of recently clicked [CalendarItem]s so that
 * opening an upcoming / not-yet-in-library item from the Calendar always lands
 * on a rich "Not in library" detail page instead of an error screen or an older
 * in-library episode fallback.
 */
internal object TvCalendarDetailHints {
    private const val MAX_ENTRIES = 24
    private val bySelection = LinkedHashMap<String, CalendarItem>()
    private val byContent = LinkedHashMap<String, CalendarItem>()

    @Synchronized
    fun record(target: TvCalendarDetailTarget, item: CalendarItem) {
        val selKey = selectionKey(target.contentId, target.episodeContentId)
        bySelection.remove(selKey)
        bySelection[selKey] = item
        if (bySelection.size > MAX_ENTRIES) {
            bySelection.entries.iterator().let { if (it.hasNext()) { it.next(); it.remove() } }
        }
        byContent.remove(target.contentId)
        byContent[target.contentId] = item
        if (byContent.size > MAX_ENTRIES) {
            byContent.entries.iterator().let { if (it.hasNext()) { it.next(); it.remove() } }
        }
    }

    @Synchronized
    fun peek(contentId: String, episodeContentId: String?): CalendarItem? =
        bySelection[selectionKey(contentId, episodeContentId)] ?: byContent[contentId]

    @Synchronized
    fun peekForContent(contentId: String): CalendarItem? = byContent[contentId]

    private fun selectionKey(contentId: String, episodeContentId: String?): String =
        "$contentId|${episodeContentId.orEmpty()}"
}

internal fun CalendarItem.toNotInLibraryEpisode(fallbackSeason: Int? = null): EpisodeListItem =
    EpisodeListItem(
        contentId = contentId,
        seasonNumber = seasonNumber ?: fallbackSeason ?: 1,
        episodeNumber = episodeNumber ?: 1,
        title = episodeTitle?.trim()?.takeIf { it.isNotEmpty() },
        overview = null,
        airDate = airDate.takeIf { it.isNotBlank() },
        stillUrl = posterUrl,
        stillThumbhash = posterThumbhash,
        files = emptyList(),
    )

internal fun CalendarItem.toNotInLibraryItemDetail(targetContentId: String): ItemDetail =
    ItemDetail(
        contentId = targetContentId,
        type = if (isEpisode) "series" else type.trim().lowercase().ifBlank { "movie" },
        status = "not_in_library",
        title = title,
        year = airDate.take(4).toIntOrNull() ?: 0,
        overview = null,
        releaseDate = airDate.takeIf { !isEpisode && it.isNotBlank() },
        airDate = airDate.takeIf { it.isNotBlank() },
        posterUrl = posterUrl,
        posterThumbhash = posterThumbhash,
        backdropUrl = posterUrl,
        backdropThumbhash = posterThumbhash,
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber,
        versions = emptyList(),
    )
