package com.tawakkul.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.data.ReadingSettingsRepository
import com.tawakkul.core.model.ReadingSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(private val settings: ReadingSettingsRepository) : ViewModel() {
    val uiState: StateFlow<SettingsUiState> = settings.settings
        .map(SettingsUiState::Ready)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), SettingsUiState.Loading)

    fun onKeepScreenOnChange(enabled: Boolean) {
        viewModelScope.launch { settings.setKeepScreenOn(enabled) }
    }

    fun onVolumeKeysTurnPagesChange(enabled: Boolean) {
        viewModelScope.launch { settings.setVolumeKeysTurnPages(enabled) }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

sealed interface SettingsUiState {
    data object Loading : SettingsUiState

    data class Ready(val reading: ReadingSettings) : SettingsUiState
}
