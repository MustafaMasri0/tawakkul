package com.tawakkul.feature.adhkar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.data.OwnDhikrRepository
import com.tawakkul.core.model.OwnDhikr
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = OwnDhikrFormViewModel.Factory::class)
class OwnDhikrFormViewModel @AssistedInject constructor(
    @Assisted private val id: Int?,
    private val own: OwnDhikrRepository,
) : ViewModel() {
    val uiState: StateFlow<OwnDhikrFormUiState> = flow {
        emit(OwnDhikrFormUiState.Ready(own.dhikr.first().find { it.id == id }))
    }.stateIn(viewModelScope, SharingStarted.Lazily, OwnDhikrFormUiState.Loading)

    fun onSave(text: String, target: Int?) {
        viewModelScope.launch { if (id == null) own.add(text, target) else own.edit(id, text, target) }
    }

    @AssistedFactory
    interface Factory {
        fun create(id: Int?): OwnDhikrFormViewModel
    }
}

sealed interface OwnDhikrFormUiState {
    data object Loading : OwnDhikrFormUiState

    data class Ready(val dhikr: OwnDhikr?) : OwnDhikrFormUiState
}
