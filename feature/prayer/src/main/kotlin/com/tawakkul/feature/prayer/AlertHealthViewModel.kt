package com.tawakkul.feature.prayer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.alarms.health.AlertHealth
import com.tawakkul.core.alarms.health.HealthReport
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class AlertHealthViewModel @Inject constructor(private val health: AlertHealth) : ViewModel() {
    val uiState: StateFlow<HealthReport?> =
        health.report.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    fun onShown() = health.lookAgain()

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
