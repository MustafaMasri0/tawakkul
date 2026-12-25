package com.tawakkul.feature.prayer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.data.PrayerSettingsRepository
import com.tawakkul.core.data.TimetableRepository
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.prayertimes.AsrRule
import com.tawakkul.core.prayertimes.Calculation
import com.tawakkul.core.prayertimes.CalculationMethod
import com.tawakkul.core.prayertimes.FarNorthRule
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.prayertimes.PrayerSettings
import com.tawakkul.core.prayertimes.Timetable
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class CalculationViewModel @Inject constructor(
    timetables: TimetableRepository,
    private val settings: PrayerSettingsRepository,
    private val clock: Clock,
) : ViewModel() {
    val uiState: StateFlow<CalculationUiState> = timetables.timetable
        .map { it?.toUiState() ?: CalculationUiState.NoCity }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), CalculationUiState.Loading)

    fun onChooseMethod(method: CalculationMethod?) = update { it.copy(method = method) }

    fun onChooseAsr(rule: AsrRule?) = update { it.copy(asr = rule) }

    fun onChooseFarNorth(rule: FarNorthRule?) = update { it.copy(farNorth = rule) }

    fun onMoveAdhan(prayer: Prayer, by: Int) = update { it.moveAdhan(prayer, by) }

    fun onMoveHijri(by: Int) = update { it.moveHijri(by) }

    private fun update(change: (PrayerSettings) -> PrayerSettings) {
        viewModelScope.launch { settings.update(change) }
    }

    private fun Timetable.toUiState(): CalculationUiState {
        val today = clock.instant().atZone(place.zone).toLocalDate()
        return CalculationUiState.Ready(
            place = place,
            settings = settings,
            calculation = calculation,
            usual = Calculation.forCountry(place.city.country),
            adhan = day(today).adhan.mapValues { it.value.atZone(place.zone).toLocalTime() },
            hijriDate = today.plusDays(settings.hijriDays.toLong()),
        )
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

sealed interface CalculationUiState {
    data object Loading : CalculationUiState

    data object NoCity : CalculationUiState

    data class Ready(
        val place: Place,
        val settings: PrayerSettings,
        val calculation: Calculation,
        val usual: Calculation,
        val adhan: Map<Prayer, LocalTime>,
        val hijriDate: LocalDate,
    ) : CalculationUiState
}
