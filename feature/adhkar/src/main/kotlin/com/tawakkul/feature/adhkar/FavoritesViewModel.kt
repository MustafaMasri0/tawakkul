package com.tawakkul.feature.adhkar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.data.AdhkarRepository
import com.tawakkul.core.data.FavoriteDhikrRepository
import com.tawakkul.core.data.QuranRepository
import com.tawakkul.core.model.BookText
import com.tawakkul.core.model.Dhikr
import com.tawakkul.core.model.Surah
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    favorites: FavoriteDhikrRepository,
    adhkar: AdhkarRepository,
    quran: QuranRepository,
) : ViewModel() {
    val uiState: StateFlow<FavoritesUiState> = favorites.favorites
        .map { ids ->
            val titles = adhkar.chapters().associate { it.number to it.title }
            FavoritesUiState.Ready(
                favorites = adhkar.dhikr(ids).map { Favorite(it, titles.getValue(it.chapter)) },
                surahs = quran.surahs(),
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), FavoritesUiState.Loading)
}

data class Favorite(val dhikr: Dhikr, val chapter: BookText)

sealed interface FavoritesUiState {
    data object Loading : FavoritesUiState

    data class Ready(val favorites: List<Favorite>, val surahs: List<Surah>) : FavoritesUiState
}
