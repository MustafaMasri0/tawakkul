package com.tawakkul.feature.contentssearch.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.data.ReadingPositionRepository
import com.tawakkul.core.data.RecentPlaceRepository
import com.tawakkul.core.data.RecentSearchRepository
import com.tawakkul.core.model.ArabicSearchText
import com.tawakkul.core.model.Juz
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.navigation.ReaderRoute
import com.tawakkul.core.quran.QuranRepository
import com.tawakkul.core.quran.QuranSearchRepository
import com.tawakkul.feature.contentssearch.recents.cards
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val quran: QuranRepository,
    private val search: QuranSearchRepository,
    private val recentSearches: RecentSearchRepository,
    private val recentPlaces: RecentPlaceRepository,
    private val positions: ReadingPositionRepository,
) : ViewModel() {
    private val edition = MushafEdition.MadaniV1
    private val state = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = state.asStateFlow()

    private val query = MutableStateFlow("")
    private var loadingMore: Job? = null
    private var lookup: Lookup? = null

    init {
        viewModelScope.launch {
            val surahs = quran.surahs()
            val juzs = quran.juzs()
            val ready = Lookup(GoToParser(surahs, edition.pageCount), surahs, juzs)
            lookup = ready
            state.update { it.copy(surahs = surahs) }
            query.collectLatest { text ->
                loadingMore?.cancel()
                delay(TYPING_PAUSE_MILLIS)
                apply(text, ready)
            }
        }
        viewModelScope.launch {
            recentSearches.searches.collect { searches -> state.update { it.copy(recentSearches = searches) } }
        }
        viewModelScope.launch {
            recentPlaces.cards(quran, edition, positions.position(edition)).collect { cards ->
                state.update { it.copy(recentPlaces = cards) }
            }
        }
    }

    fun onQueryChange(text: String) {
        state.update { it.copy(query = text) }
        query.value = text
    }

    fun onSearch(open: (ReaderRoute) -> Unit) {
        val text = state.value.query
        viewModelScope.launch {
            val current = state.value
            val resolved = when {
                current.searchedFor == text -> current
                else -> apply(text, lookup ?: return@launch)
            }
            if (resolved.query == text) resolved.firstJump?.let { onOpen(it, open) }
        }
    }

    fun onOpen(jump: ReaderRoute, open: (ReaderRoute) -> Unit) {
        val searchedFor = state.value.searchedFor
        viewModelScope.launch {
            recentSearches.add(searchedFor)
            open(jump)
        }
    }

    fun removeRecentSearch(query: String) {
        viewModelScope.launch { recentSearches.remove(query) }
    }

    fun clearRecentSearches() {
        viewModelScope.launch { recentSearches.clear() }
    }

    fun loadMore() {
        val current = state.value
        val results = current.results ?: return
        if (results.query != current.query || results.complete || loadingMore?.isActive == true) return
        loadingMore = viewModelScope.launch {
            val more = search.matches(results.query, offset = results.matches.size, limit = PAGE_SIZE)
            state.update {
                if (it.results == results) {
                    it.copy(results = results.copy(matches = results.matches + more))
                } else {
                    it
                }
            }
        }
    }

    private suspend fun apply(text: String, lookup: Lookup): SearchUiState {
        val found = find(text, lookup)
        return state.updateAndGet { if (it.query == text) found(it) else it }
    }

    private suspend fun find(text: String, lookup: Lookup): (SearchUiState) -> SearchUiState {
        val (parser, surahs, juzs) = lookup
        val rows = mutableListOf<GoToRow>()
        var missing: MissingVerse? = null
        parser.parse(text).forEach { target ->
            when (target) {
                is GoToTarget.Surah -> rows += GoToRow.OpenSurah(surahs[target.number - 1])

                is GoToTarget.Page -> rows += GoToRow.OpenPage(quran.pageSummary(target.number, edition))

                is GoToTarget.Juz -> rows += GoToRow.OpenJuz(juzs[target.number - 1])

                is GoToTarget.Verse -> {
                    val surah = surahs[target.surah - 1]
                    if (target.ayah <= surah.verseCount) {
                        rows += GoToRow.OpenVerse(surah, target.ayah, page(VerseKey(surah.number, target.ayah)))
                    } else {
                        missing = missingVerse(surah, target.ayah, surahs)
                    }
                }
            }
        }
        val results = if (searchable(text)) {
            VerseResults(
                count = search.countMatches(text),
                matches = search.matches(text, offset = 0, limit = PAGE_SIZE),
                query = text,
            )
        } else {
            null
        }
        val goTo = if (missing == null) rows.toList() else emptyList()
        val missingVerse = missing
        return { it.copy(searchedFor = text, goTo = goTo, missingVerse = missingVerse, results = results) }
    }

    private suspend fun missingVerse(surah: Surah, ayah: Int, surahs: List<Surah>): MissingVerse {
        val last = GoToRow.OpenVerse(
            surah,
            surah.verseCount,
            page(VerseKey(surah.number, surah.verseCount)),
            VerseNote.LastOfSurah,
        )
        val page = if (ayah in edition.pages) GoToRow.OpenPage(quran.pageSummary(ayah, edition)) else null
        val counted = search.verseAt(ayah)?.let { verse ->
            GoToRow.OpenVerse(surahs[verse.key.surah - 1], verse.key.ayah, verse.page, VerseNote.CountedFromStart)
        }
        return MissingVerse(surah, ayah, listOfNotNull(last, page, counted))
    }

    private suspend fun page(key: VerseKey): Int = checkNotNull(quran.verse(key, edition)).page

    private fun searchable(text: String): Boolean =
        ArabicSearchText.words(text).sumOf(String::length) >= MIN_SEARCH_LETTERS

    private data class Lookup(val parser: GoToParser, val surahs: List<Surah>, val juzs: List<Juz>)

    private companion object {
        const val TYPING_PAUSE_MILLIS = 120L
        const val PAGE_SIZE = 40
        const val MIN_SEARCH_LETTERS = 2
    }
}
