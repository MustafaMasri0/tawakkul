package com.tawakkul.feature.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.data.TimetableRepository
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.prayertimes.Timetable
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

@HiltViewModel
class CalendarViewModel @Inject constructor(timetables: TimetableRepository, private val clock: Clock) : ViewModel() {
    private val choice = MutableStateFlow(Choice())

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<CalendarUiState> = timetables.timetable.filterNotNull()
        .flatMapLatest { timetable ->
            combine(timetable.today(), choice) { today, chosen -> timetable.uiState(today, chosen) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), CalendarUiState.Loading)

    fun onChooseSystem(system: CalendarSystem) = choice.update { it.copy(system = system) }

    fun onChooseDay(date: LocalDate) {
        val today = (uiState.value as? CalendarUiState.Ready)?.today
        choice.update { it.copy(day = if (date == today) null else date) }
    }

    fun onPreviousMonth() = moveTo { it.first.minusDays(1) }

    fun onNextMonth() = moveTo { it.last.plusDays(1) }

    private fun moveTo(dayIn: (CalendarMonth) -> LocalDate) {
        val shown = uiState.value as? CalendarUiState.Ready ?: return
        val month = CalendarMonth.around(dayIn(shown.month), shown.system, shown.month.hijriDays)
        val hasToday = shown.today in month.first..month.last
        choice.update { it.copy(day = if (hasToday) null else month.first) }
    }

    private fun Timetable.today(): Flow<LocalDate> = flow {
        while (true) {
            val now = clock.instant().atZone(place.zone)
            emit(now.toLocalDate())
            val midnight = now.toLocalDate().plusDays(1).atStartOfDay(place.zone)
            delay(minOf(Duration.between(now, midnight), LOOK_AGAIN).toMillis() + 1)
        }
    }.distinctUntilChanged()

    private fun Timetable.uiState(today: LocalDate, choice: Choice): CalendarUiState {
        val selected = choice.day ?: today
        return CalendarUiState.Ready(
            system = choice.system,
            month = CalendarMonth.around(selected, choice.system, settings.hijriDays),
            today = today,
            selected = selected(selected),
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
        val LOOK_AGAIN: Duration = Duration.ofMinutes(1)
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
