package com.tawakkul.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.audio.ReciterChoice
import com.tawakkul.core.audio.download.RecitationDownloads
import com.tawakkul.core.data.ReadingSettingsRepository
import com.tawakkul.core.data.TimetableRepository
import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.prayertimes.Calculation
import com.tawakkul.core.prayertimes.City
import com.tawakkul.core.prayertimes.Timetable
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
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
    timetables: TimetableRepository,
    private val clock: Clock,
) : ViewModel() {
    val uiState: StateFlow<SettingsUiState> =
        combine(
            settings.settings,
            reciters.recitation,
            downloads.downloads,
            timetables.timetable,
        ) { reading, recitation, saved, timetable ->
            SettingsUiState.Ready(reading, recitation, saved.savedSurahs(recitation), timetable?.let(::prayerSummary))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), SettingsUiState.Loading)

    fun onKeepScreenOnChange(enabled: Boolean) {
        viewModelScope.launch { settings.setKeepScreenOn(enabled) }
    }

    fun onVolumeKeysTurnPagesChange(enabled: Boolean) {
        viewModelScope.launch { settings.setVolumeKeysTurnPages(enabled) }
    }

    private fun prayerSummary(timetable: Timetable): PrayerSummary {
        val today = clock.instant().atZone(timetable.place.zone).toLocalDate()
        return PrayerSummary(
            city = timetable.place.city,
            calculation = timetable.calculation,
            iqama = when {
                timetable.settings.run { mosqueIqama.isNotEmpty() || mosqueKhutbah != null } -> IqamaOrigin.Mosque

                timetable.run { publishedIqama(today).isNotEmpty() || publishedKhutbah(today) != null } ->
                    IqamaOrigin.Country

                else -> IqamaOrigin.None
            },
        )
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

sealed interface SettingsUiState {
    data object Loading : SettingsUiState

    data class Ready(
        val reading: ReadingSettings,
        val recitation: Recitation,
        val savedSurahs: Int = 0,
        val prayer: PrayerSummary? = null,
    ) : SettingsUiState
}

data class PrayerSummary(val city: City, val calculation: Calculation, val iqama: IqamaOrigin)

enum class IqamaOrigin { Mosque, Country, None }
