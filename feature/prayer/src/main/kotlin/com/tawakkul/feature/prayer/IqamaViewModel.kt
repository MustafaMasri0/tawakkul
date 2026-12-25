package com.tawakkul.feature.prayer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.data.PrayerSettingsRepository
import com.tawakkul.core.data.TimetableRepository
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.prayertimes.PrayerSettings
import com.tawakkul.core.prayertimes.Timetable
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class IqamaViewModel @Inject constructor(
    timetables: TimetableRepository,
    private val settings: PrayerSettingsRepository,
    private val clock: Clock,
) : ViewModel() {
    val uiState: StateFlow<IqamaUiState> = timetables.timetable
        .map { it?.toUiState() ?: IqamaUiState.NoCity }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), IqamaUiState.Loading)

    fun onUseMosque(prayer: Prayer, use: Boolean) {
        val published = (uiState.value as? IqamaUiState.Ready)?.prayers?.get(prayer)?.published
        update { it.withMosqueIqama(prayer, if (use) published ?: FIRST_MINUTES else null) }
    }

    fun onMinutesChange(prayer: Prayer, minutes: Int) = update { it.withMosqueIqama(prayer, minutes) }

    fun onKhutbahChange(time: LocalTime?) = update { it.copy(mosqueKhutbah = time) }

    private fun update(change: (PrayerSettings) -> PrayerSettings) {
        viewModelScope.launch { settings.update(change) }
    }

    private fun Timetable.toUiState(): IqamaUiState {
        val today = clock.instant().atZone(place.zone).toLocalDate()
        val adhan = day(today).adhan
        val published = publishedIqama(today)
        return IqamaUiState.Ready(
            country = place.city.country,
            prayers = Prayer.entries.associateWith { prayer ->
                PrayerIqama(
                    adhan = adhan.getValue(prayer).atZone(place.zone).toLocalTime(),
                    published = published[prayer],
                    mosque = settings.mosqueIqama[prayer],
                )
            },
            publishedKhutbah = publishedKhutbah(today),
            mosqueKhutbah = settings.mosqueKhutbah,
        )
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val FIRST_MINUTES = 10
    }
}

data class PrayerIqama(val adhan: LocalTime, val published: Int?, val mosque: Int?)

sealed interface IqamaUiState {
    data object Loading : IqamaUiState

    data object NoCity : IqamaUiState

    data class Ready(
        val country: String,
        val prayers: Map<Prayer, PrayerIqama>,
        val publishedKhutbah: LocalTime?,
        val mosqueKhutbah: LocalTime?,
    ) : IqamaUiState
}
