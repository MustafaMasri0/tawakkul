package com.tawakkul.feature.adhkar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.data.AdhkarRepository
import com.tawakkul.core.data.QuranRepository
import com.tawakkul.core.model.AdhkarChapter
import com.tawakkul.core.model.AdhkarMatches
import com.tawakkul.core.model.Surah
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest

@HiltViewModel
class OccasionsViewModel @Inject constructor(private val adhkar: AdhkarRepository, private val quran: QuranRepository) :
    ViewModel() {
    private val query = MutableStateFlow("")

    @OptIn(ExperimentalCoroutinesApi::class)
    private val matches = query.transformLatest { query ->
        if (query.isNotBlank()) delay(TYPING_PAUSE_MILLIS)
        emit(if (query.isBlank()) null else adhkar.search(query))
    }

    private val book = flow { emit(adhkar.chapters() to quran.surahs()) }

    val uiState: StateFlow<OccasionsUiState> = combine(book, matches) { (chapters, surahs), matches ->
        OccasionsUiState(chapters, surahs, matches)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), OccasionsUiState())

    fun onQueryChange(text: String) {
        query.value = text
    }

    private companion object {
        const val TYPING_PAUSE_MILLIS = 120L
    }
}

data class OccasionsUiState(
    val chapters: List<AdhkarChapter> = emptyList(),
    val surahs: List<Surah> = emptyList(),
    val matches: AdhkarMatches? = null,
)
