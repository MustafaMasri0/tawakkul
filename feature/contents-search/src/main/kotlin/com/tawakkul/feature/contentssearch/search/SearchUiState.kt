package com.tawakkul.feature.contentssearch.search

import com.tawakkul.core.model.Juz
import com.tawakkul.core.model.PageSummary
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VerseMatch
import com.tawakkul.core.navigation.ReaderRoute
import com.tawakkul.feature.contentssearch.recents.RecentPlaceCard

enum class SearchScope { All, Arabic, Translation }

data class SearchUiState(
    val query: String = "",
    val scope: SearchScope = SearchScope.All,
    val searchedFor: String = "",
    val searchedScope: SearchScope = SearchScope.All,
    val surahs: List<Surah> = emptyList(),
    val goTo: List<GoToRow> = emptyList(),
    val missingVerse: MissingVerse? = null,
    val results: SearchResults? = null,
    val translationName: String = "",
    val recentSearches: List<String> = emptyList(),
    val recentPlaces: List<RecentPlaceCard> = emptyList(),
    val resultToOpen: ReaderRoute? = null,
) {
    val showsRecents: Boolean get() = query.isBlank() && searchedFor.isBlank()

    val settled: Boolean get() = searchedFor == query && searchedScope == scope

    val firstJump: ReaderRoute?
        get() = if (settled) {
            (missingVerse?.suggestions ?: goTo).firstOrNull()?.jump() ?: results?.first?.jump()
        } else {
            null
        }

    val noMatches: Boolean
        get() = results?.isEmpty == true &&
            (results.offersTranslation || (goTo.isEmpty() && missingVerse == null))
}

sealed interface GoToRow {
    data class OpenSurah(val surah: Surah) : GoToRow

    data class OpenVerse(val surah: Surah, val ayah: Int, val page: Int, val note: VerseNote? = null) : GoToRow

    data class OpenPage(val summary: PageSummary) : GoToRow

    data class OpenJuz(val juz: Juz) : GoToRow
}

enum class VerseNote { LastOfSurah, CountedFromStart }

data class MissingVerse(val surah: Surah, val ayah: Int, val suggestions: List<GoToRow>)

data class SearchResults(
    val arabic: VerseResults = VerseResults(),
    val translation: VerseResults = VerseResults(),
    val offersTranslation: Boolean = false,
) {
    val isEmpty: Boolean get() = arabic.count == 0 && translation.count == 0

    val complete: Boolean get() = arabic.complete && translation.complete

    val first: VerseMatch? get() = arabic.matches.firstOrNull() ?: translation.matches.firstOrNull()
}

data class VerseResults(val count: Int = 0, val matches: List<VerseMatch> = emptyList()) {
    val complete: Boolean get() = matches.size >= count
}

internal fun GoToRow.jump(): ReaderRoute = when (this) {
    is GoToRow.OpenSurah -> ReaderRoute(verse = VerseKey(surah.number, 1))
    is GoToRow.OpenVerse -> ReaderRoute(verse = VerseKey(surah.number, ayah), highlight = true)
    is GoToRow.OpenPage -> ReaderRoute(verse = summary.firstVerse)
    is GoToRow.OpenJuz -> ReaderRoute(verse = juz.start)
}

internal fun VerseMatch.jump(): ReaderRoute = ReaderRoute(verse = verse.key, highlight = true)
