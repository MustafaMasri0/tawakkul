package com.tawakkul.feature.adhkar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.data.OwnDhikrRepository
import com.tawakkul.core.model.OwnDhikr
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = OwnDhikrFormViewModel.Factory::class)
class OwnDhikrFormViewModel @AssistedInject constructor(
    @Assisted private val id: Int?,
    private val own: OwnDhikrRepository,
) : ViewModel() {
    private val saving = MutableStateFlow(Saving())
    private val opened = flow { emit(own.dhikr.first().find { it.id == id }) }

    val uiState: StateFlow<OwnDhikrFormUiState> = combine(opened, saving) { dhikr, saving ->
        OwnDhikrFormUiState.Ready(dhikr, saving)
    }.stateIn(viewModelScope, SharingStarted.Lazily, OwnDhikrFormUiState.Loading)

    fun onSave(text: String, target: Int?) {
        if (!saving.value.canSave) return
        saving.update { it.copy(isUnderWay = true) }
        viewModelScope.launch {
            val isSaved = if (id == null) own.add(text, target) else own.edit(id, text, target)
            saving.update { Saving(isDone = isSaved, failures = if (isSaved) it.failures else it.failures + 1) }
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(id: Int?): OwnDhikrFormViewModel
    }
}

sealed interface OwnDhikrFormUiState {
    data object Loading : OwnDhikrFormUiState

    data class Ready(val dhikr: OwnDhikr?, val saving: Saving = Saving()) : OwnDhikrFormUiState
}

data class Saving(val isUnderWay: Boolean = false, val isDone: Boolean = false, val failures: Int = 0) {
    val canSave: Boolean get() = !isUnderWay && !isDone
}
