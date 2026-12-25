package com.tawakkul.feature.prayer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.alarms.AlarmSink
import com.tawakkul.core.alarms.silence.PhoneSilencer
import com.tawakkul.core.data.AlertSettingsRepository
import com.tawakkul.core.data.PlaceRepository
import com.tawakkul.core.model.SilentMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SilentModeViewModel @Inject constructor(
    private val settings: AlertSettingsRepository,
    private val silencer: PhoneSilencer,
    places: PlaceRepository,
    alarms: AlarmSink,
) : ViewModel() {
    val uiState: StateFlow<SilentModeUiState> =
        combine(
            settings.settings,
            silencer.allowed,
            places.place,
            alarms.exactAllowed,
        ) { settings, isAllowed, place, isExact ->
            if (place == null) {
                SilentModeUiState.NoCity
            } else {
                SilentModeUiState.Ready(
                    isOn = settings.silentMode.isOn,
                    minutes = settings.silentMode.minutes,
                    isAllowed = isAllowed,
                    mayBeLate = !isExact,
                )
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), SilentModeUiState.Loading)

    fun needsPermission() = !silencer.isAllowed

    fun onTurn(isOn: Boolean) = update { it.copy(isOn = isOn, lastStart = null) }

    fun onMinutesChange(minutes: Int) = update { it.copy(minutes = minutes) }

    private fun update(change: (SilentMode) -> SilentMode) {
        viewModelScope.launch { settings.update { it.copy(silentMode = change(it.silentMode)) } }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

sealed interface SilentModeUiState {
    data object Loading : SilentModeUiState

    data object NoCity : SilentModeUiState

    data class Ready(val isOn: Boolean, val minutes: Int, val isAllowed: Boolean, val mayBeLate: Boolean = false) :
        SilentModeUiState
}
