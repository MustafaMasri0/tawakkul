package com.tawakkul.feature.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.data.TimetableRepository
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.prayertimes.Timetable
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

@HiltViewModel
class CalendarViewModel @Inject constructor(timetables: TimetableRepository, private val clock: Clock) : ViewModel() {
    private val choice = MutableStateFlow(Choice())

    val uiState: StateFlow<CalendarUiState> = combine(timetables.timetable.filterNotNull(), choice, ::uiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), CalendarUiState.Loading)

    fun onChooseSystem(system: CalendarSystem) = choice.update { it.copy(system = system) }

    fun onChooseDay(date: LocalDate) = choice.update { it.copy(day = date) }

    fun onPreviousMonth() = moveTo { it.first.minusDays(1) }

    fun onNextMonth() = moveTo { it.last.plusDays(1) }

    private fun moveTo(dayIn: (CalendarMonth) -> LocalDate) {
        val shown = uiState.value as? CalendarUiState.Ready ?: return
        val month = CalendarMonth.around(dayIn(shown.month), shown.system, shown.month.hijriDays)
        val hasToday = shown.today in month.first..month.last
        choice.update { it.copy(day = if (hasToday) null else month.first) }
    }

    private fun uiState(timetable: Timetable, choice: Choice): CalendarUiState {
        val today = clock.instant().atZone(timetable.place.zone).toLocalDate()
        val selected = choice.day ?: today
        return CalendarUiState.Ready(
            system = choice.system,
            month = CalendarMonth.around(selected, choice.system, timetable.settings.hijriDays),
            today = today,
            selected = timetable.selected(selected),
        )
    }

    private fun Timetable.selected(date: LocalDate): SelectedDay {
        fun Instant.onTheClock() = atZone(place.zone).toLocalTime()
        val day = day(date)
        return SelectedDay(
            date = date,
            adhan = day.adhan.mapValues { it.value.onTheClock() },
            sunrise = day.sunrise.onTheClock(),
            iqama = iqama(day)?.mapValues { it.value.onTheClock() },
            khutbah = khutbah(date),
        )
    }

    private data class Choice(val system: CalendarSystem = CalendarSystem.Gregorian, val day: LocalDate? = null)

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

sealed interface CalendarUiState {
    data object Loading : CalendarUiState

    data class Ready(
        val system: CalendarSystem,
        val month: CalendarMonth,
        val today: LocalDate,
        val selected: SelectedDay,
    ) : CalendarUiState
}

data class SelectedDay(
    val date: LocalDate,
    val adhan: Map<Prayer, LocalTime>,
    val sunrise: LocalTime,
    val iqama: Map<Prayer, LocalTime>?,
    val khutbah: LocalTime?,
) {
    val isFriday: Boolean get() = date.dayOfWeek == DayOfWeek.FRIDAY
}
