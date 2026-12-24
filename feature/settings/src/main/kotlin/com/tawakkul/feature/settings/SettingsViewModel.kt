package com.tawakkul.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.audio.ReciterChoice
import com.tawakkul.core.audio.download.RecitationDownloads
import com.tawakkul.core.data.ReadingSettingsRepository
import com.tawakkul.core.model.ReadingSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settings: ReadingSettingsRepository,
    reciters: ReciterChoice,
    downloads: RecitationDownloads,
) : ViewModel() {
    val uiState: StateFlow<SettingsUiState> =
        combine(settings.settings, reciters.recitation, downloads.downloads) { reading, recitation, saved ->
            SettingsUiState.Ready(reading, recitation, saved.savedSurahs(recitation))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), SettingsUiState.Loading)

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

    data class Ready(val reading: ReadingSettings, val recitation: Recitation, val savedSurahs: Int = 0) :
        SettingsUiState
}
