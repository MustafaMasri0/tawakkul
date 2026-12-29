package com.tawakkul.feature.adhkar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.data.AdhkarProgressRepository
import com.tawakkul.core.model.SetProgress
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class AdhkarViewModel @Inject constructor(progress: AdhkarProgressRepository) : ViewModel() {
    val uiState: StateFlow<AdhkarUiState> = progress.daily
        .map { daily ->
            val moment = daily.sets.first { it.set == daily.moment }
            AdhkarUiState.Ready(moment, minutesLeft(moment), daily.sets)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), AdhkarUiState.Loading)
}

sealed interface AdhkarUiState {
    data object Loading : AdhkarUiState

    data class Ready(val moment: SetProgress, val minutesLeft: Int, val sets: List<SetProgress>) : AdhkarUiState
}

internal const val STOP_TIMEOUT_MILLIS = 5_000L
