package com.tawakkul.feature.adhkar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.data.AdhkarProgressRepository
import com.tawakkul.core.data.FavoriteDhikrRepository
import com.tawakkul.core.model.SetProgress
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class AdhkarViewModel @Inject constructor(progress: AdhkarProgressRepository, favorites: FavoriteDhikrRepository) :
    ViewModel() {
    val uiState: StateFlow<AdhkarUiState> = combine(progress.daily, favorites.favorites) { daily, kept ->
        val moment = daily.sets.first { it.set == daily.moment }
        AdhkarUiState.Ready(moment, minutesLeft(moment), daily.sets, kept.size)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), AdhkarUiState.Loading)
}

sealed interface AdhkarUiState {
    data object Loading : AdhkarUiState

    data class Ready(
        val moment: SetProgress,
        val minutesLeft: Int,
        val sets: List<SetProgress>,
        val favorites: Int = 0,
    ) : AdhkarUiState
}

internal const val STOP_TIMEOUT_MILLIS = 5_000L
