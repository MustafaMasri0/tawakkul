package com.tawakkul.feature.contentssearch.contents

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.data.BookmarkRepository
import com.tawakkul.core.data.QuranRepository
import com.tawakkul.core.data.RecentPlaceRepository
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.progressAt
import com.tawakkul.core.navigation.ContentsRoute
import com.tawakkul.feature.contentssearch.recents.cards
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = ContentsViewModel.Factory::class)
class ContentsViewModel @AssistedInject constructor(
    @Assisted route: ContentsRoute,
    private val repository: QuranRepository,
    private val bookmarks: BookmarkRepository,
    private val recentPlaces: RecentPlaceRepository,
) : ViewModel() {
    private val edition = MushafEdition.MadaniV1
    private val state = MutableStateFlow(ContentsUiState(pageCount = edition.pageCount))
    val uiState: StateFlow<ContentsUiState> = state.asStateFlow()

    private val routes = MutableStateFlow(route)
    private val pickedPage = MutableStateFlow<Int?>(null)

    init {
        viewModelScope.launch {
            val surahs = repository.surahs()
            val juzs = repository.juzs()
            val places = recentPlaces.cards(repository, edition, routes.map { it.readingPosition })
            combine(routes.map { readingPlace(it, surahs) }, places, ::Pair).collect { (reading, cards) ->
                if (state.value.reading == null) pickPage(reading.page)
                state.update {
                    it.copy(
                        surahs = surahs,
                        juzs = juzs,
                        reading = reading,
                        recentPlaces = cards.filterNot { card -> card.page == reading.page },
                    )
                }
            }
        }
        viewModelScope.launch {
            bookmarks.bookmarks(edition).collectLatest { saved ->
                val places = saved.mapNotNull { bookmark ->
                    repository.verse(bookmark.verse, edition)?.let { verse ->
                        SavedPlace(bookmark.verse, bookmark.kind, bookmark.created, verse.page, verse.juz)
                    }
                }
                state.update { it.copy(saved = places) }
            }
        }
        viewModelScope.launch {
            pickedPage.filterNotNull().collectLatest { page ->
                val summary = repository.pageSummary(page, edition)
                state.update { it.copy(pickedPageSummary = summary) }
            }
        }
    }

    fun onRouteChange(route: ContentsRoute) {
        routes.value = route
    }

    fun selectTab(tab: ContentsTab) = state.update { it.copy(tab = tab) }

    fun toggleJuz(juz: Int) = state.update {
        it.copy(expandedJuz = if (juz in it.expandedJuz) it.expandedJuz - juz else it.expandedJuz + juz)
    }

    fun pickPage(page: Int) {
        val picked = page.coerceIn(edition.pages)
        state.update { it.copy(pickedPage = picked) }
        pickedPage.value = picked
    }

    private suspend fun readingPlace(route: ContentsRoute, surahs: List<Surah>): ReadingPlace {
        val shown = repository.verse(route.shown, edition)
            ?: repository.verse(route.readingPosition, edition)
            ?: checkNotNull(repository.verse(VerseKey(1, 1), edition))
        val progress = surahs.first { it.number == shown.key.surah }
            .progressAt(shown.page, lastPage = repository.surahLastPage(shown.key.surah))
        return ReadingPlace(
            surah = shown.key.surah,
            page = shown.page,
            juz = shown.juz,
            pagesLeft = progress.pagesLeft,
            progress = progress.fraction,
        )
    }

    @AssistedFactory
    interface Factory {
        fun create(route: ContentsRoute): ContentsViewModel
    }
}
