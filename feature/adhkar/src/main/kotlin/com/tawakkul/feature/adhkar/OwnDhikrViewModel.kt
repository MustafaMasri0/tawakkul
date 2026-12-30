package com.tawakkul.feature.adhkar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.data.AdhkarSettingsRepository
import com.tawakkul.core.data.OwnDhikrRepository
import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.model.AdhkarTextSize
import com.tawakkul.core.model.OwnDhikr
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = OwnDhikrViewModel.Factory::class)
class OwnDhikrViewModel @AssistedInject constructor(
    @Assisted private val id: Int,
    private val own: OwnDhikrRepository,
    private val settings: AdhkarSettingsRepository,
) : ViewModel() {
    private val counted = MutableStateFlow<Counted?>(null)

    private val saved = own.dhikr.map { all -> all.find { it.id == id } }.onEach { saved ->
        if (saved != null) {
            counted.update { if (it == null || it.target != saved.target) Counted(saved.times, saved.target) else it }
        }
    }

    val uiState: StateFlow<OwnDhikrUiState?> =
        combine(saved.filterNotNull(), counted.filterNotNull(), settings.settings) { saved, counted, settings ->
            OwnDhikrUiState(saved.copy(times = counted.times), settings.textSize, settings.vibration)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    fun onCount() {
        if (counted.value == null) return
        counted.update { it?.copy(times = if (it.isFinished) 1 else it.times + 1) }
        viewModelScope.launch { own.say(id) }
    }

    fun onSetTimes(times: Int) {
        counted.update { it?.copy(times = times) }
        viewModelScope.launch { own.setTimes(id, times) }
    }

    fun onDelete() {
        viewModelScope.launch { own.delete(id) }
    }

    fun onSettingsChange(change: (AdhkarSettings) -> AdhkarSettings) {
        viewModelScope.launch { settings.update(change) }
    }

    private data class Counted(val times: Int, val target: Int?) {
        val isFinished: Boolean get() = target != null && times >= target
    }

    @AssistedFactory
    interface Factory {
        fun create(id: Int): OwnDhikrViewModel
    }
}

data class OwnDhikrUiState(
    val dhikr: OwnDhikr,
    val textSize: Int = AdhkarTextSize.DEFAULT,
    val vibrates: Boolean = true,
) {
    val isFinished: Boolean get() = dhikr.target?.let { dhikr.times >= it } == true
}
