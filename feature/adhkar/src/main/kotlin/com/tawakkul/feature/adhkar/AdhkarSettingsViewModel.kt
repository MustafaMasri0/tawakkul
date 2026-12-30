package com.tawakkul.feature.adhkar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.data.AdhkarSettingsRepository
import com.tawakkul.core.data.PlaceRepository
import com.tawakkul.core.model.AdhkarReminder
import com.tawakkul.core.model.AdhkarSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class AdhkarSettingsViewModel @Inject constructor(
    private val settings: AdhkarSettingsRepository,
    places: PlaceRepository,
) : ViewModel() {
    private val notificationsAllowed = MutableStateFlow(true)

    val uiState: StateFlow<AdhkarSettingsUiState> =
        combine(settings.settings, places.place, notificationsAllowed) { settings, place, allowed ->
            val reminders = settings.remindersOn(allowed)
            AdhkarSettingsUiState.Ready(
                settings = settings,
                reminders = reminders,
                hasCity = place != null,
                isBlocked = !allowed && reminders.isNotEmpty(),
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            AdhkarSettingsUiState.Loading,
        )

    fun onNotificationsAllowed(allowed: Boolean) {
        notificationsAllowed.value = allowed
    }

    fun onReminderChange(reminder: AdhkarReminder, isOn: Boolean) =
        onSettingsChange { it.choosing(reminder, isOn, notificationsAllowed.value) }

    fun onSettingsChange(change: (AdhkarSettings) -> AdhkarSettings) {
        viewModelScope.launch { settings.update(change) }
    }
}

sealed interface AdhkarSettingsUiState {
    data object Loading : AdhkarSettingsUiState

    data class Ready(
        val settings: AdhkarSettings = AdhkarSettings(),
        val reminders: Set<AdhkarReminder> = settings.reminders,
        val hasCity: Boolean = true,
        val isBlocked: Boolean = false,
    ) : AdhkarSettingsUiState
}
