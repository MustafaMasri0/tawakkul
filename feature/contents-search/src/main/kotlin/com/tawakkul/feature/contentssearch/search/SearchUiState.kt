package com.tawakkul.feature.contentssearch.search

import com.tawakkul.core.model.Juz
import com.tawakkul.core.model.PageSummary
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VerseMatch
import com.tawakkul.core.navigation.ReaderRoute
import com.tawakkul.feature.contentssearch.recents.RecentPlaceCard

data class SearchUiState(
    val query: String = "",
    val searchedFor: String = "",
    val surahs: List<Surah> = emptyList(),
    val goTo: List<GoToRow> = emptyList(),
    val missingVerse: MissingVerse? = null,
    val results: VerseResults? = null,
    val recentSearches: List<String> = emptyList(),
    val recentPlaces: List<RecentPlaceCard> = emptyList(),
) {
    val showsRecents: Boolean get() = query.isBlank() && searchedFor.isBlank()

    val firstJump: ReaderRoute?
        get() = if (searchedFor !=
            query
        ) {
            null
        } else {
            (missingVerse?.suggestions ?: goTo).firstOrNull()?.jump()
                ?: results?.matches?.firstOrNull()?.jump()
        }

    val noMatches: Boolean
        get() = results?.count == 0 && goTo.isEmpty() && missingVerse == null
}

sealed interface GoToRow {
    data class OpenSurah(val surah: Surah) : GoToRow

    data class OpenVerse(val surah: Surah, val ayah: Int, val page: Int, val note: VerseNote? = null) : GoToRow

    data class OpenPage(val summary: PageSummary) : GoToRow

    data class OpenJuz(val juz: Juz) : GoToRow
}

enum class VerseNote { LastOfSurah, CountedFromStart }

data class MissingVerse(val surah: Surah, val ayah: Int, val suggestions: List<GoToRow>)

data class VerseResults(val count: Int, val matches: List<VerseMatch>, val query: String = "") {
    val complete: Boolean get() = matches.size >= count
}

internal fun GoToRow.jump(): ReaderRoute = when (this) {
    is GoToRow.OpenSurah -> ReaderRoute(verse = VerseKey(surah.number, 1))
    is GoToRow.OpenVerse -> ReaderRoute(verse = VerseKey(surah.number, ayah), highlight = true)
    is GoToRow.OpenPage -> ReaderRoute(verse = summary.firstVerse)
    is GoToRow.OpenJuz -> ReaderRoute(verse = juz.start)
}

internal fun VerseMatch.jump(): ReaderRoute = ReaderRoute(verse = verse.key, highlight = true)
