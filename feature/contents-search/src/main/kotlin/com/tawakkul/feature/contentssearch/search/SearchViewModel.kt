package com.tawakkul.feature.contentssearch.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.data.QuranRepository
import com.tawakkul.core.data.QuranSearchRepository
import com.tawakkul.core.data.ReadingPositionRepository
import com.tawakkul.core.data.RecentPlaceRepository
import com.tawakkul.core.data.RecentSearchRepository
import com.tawakkul.core.data.TranslationSearchRepository
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.feature.contentssearch.recents.cards
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = SearchViewModel.Factory::class)
class SearchViewModel @AssistedInject constructor(
    @Assisted language: String,
    private val quran: QuranRepository,
    private val search: QuranSearchRepository,
    private val translations: TranslationSearchRepository,
    private val recentSearches: RecentSearchRepository,
    private val recentPlaces: RecentPlaceRepository,
    private val positions: ReadingPositionRepository,
) : ViewModel() {
    private val edition = MushafEdition.MadaniV1
    private val state = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = state.asStateFlow()

    private val requests = MutableStateFlow(SearchRequest(text = "", scope = SearchScope.All, language = language))
    private val verses = VerseSearch(search, translations)
    private var loadingMore: Job? = null
    private var searching: Job? = null
    private var goTo: GoToLookup? = null

    init {
        viewModelScope.launch {
            val surahs = quran.surahs()
            val lookup = GoToLookup(quran, search, edition, surahs, quran.juzs())
            goTo = lookup
            state.update { it.copy(surahs = surahs) }
            requests.collectLatest { request ->
                loadingMore?.cancel()
                if (request.text != state.value.searchedFor) delay(TYPING_PAUSE_MILLIS)
                apply(request, lookup)
            }
        }
        viewModelScope.launch {
            requests.map { it.language }.distinctUntilChanged().collectLatest { language ->
                val name = translations.translationName(language)
                state.update { it.copy(translationName = name) }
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
        requests.update { it.copy(text = text) }
    }

    fun onScopeChange(scope: SearchScope) {
        state.update { it.copy(scope = scope) }
        requests.update { it.copy(scope = scope) }
    }

    fun onLanguageChange(language: String) = requests.update { it.copy(language = language) }

    fun onSearch() {
        val request = requests.value
        searching?.cancel()
        searching = viewModelScope.launch {
            val current = state.value
            val resolved = if (current.settled) current else apply(request, goTo ?: return@launch)
            if (resolved.query == request.text) state.update { it.copy(resultToOpen = resolved.firstJump) }
        }
    }

    fun onResultOpened() {
        searching?.cancel()
        val searchedFor = state.value.searchedFor
        state.update { it.copy(resultToOpen = null) }
        viewModelScope.launch { recentSearches.add(searchedFor) }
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
        if (!current.settled || results.complete || loadingMore?.isActive == true) return
        val request = requests.value
        loadingMore = viewModelScope.launch {
            val more = verses.more(request, results)
            state.update { if (it.results == results) it.copy(results = more) else it }
        }
    }

    private suspend fun apply(request: SearchRequest, lookup: GoToLookup): SearchUiState {
        val offer = lookup.find(request.text)
        val results = verses.find(request)
        return state.updateAndGet {
            if (it.query == request.text && it.scope == request.scope) {
                it.copy(
                    searchedFor = request.text,
                    searchedScope = request.scope,
                    goTo = offer.rows,
                    missingVerse = offer.missingVerse,
                    results = results,
                )
            } else {
                it
            }
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(language: String): SearchViewModel
    }

    private companion object {
        const val TYPING_PAUSE_MILLIS = 120L
    }
}
