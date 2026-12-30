package com.tawakkul.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.alarms.health.AlertHealth
import com.tawakkul.core.alarms.health.HealthReport
import com.tawakkul.core.alarms.silence.PhoneSilencer
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.audio.ReciterChoice
import com.tawakkul.core.audio.download.RecitationDownloads
import com.tawakkul.core.data.AlertSettingsRepository
import com.tawakkul.core.data.ReadingSettingsRepository
import com.tawakkul.core.data.TimetableRepository
import com.tawakkul.core.model.AlertProblem
import com.tawakkul.core.model.AlertSettings
import com.tawakkul.core.model.Countdown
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
@Suppress("LongParameterList")
class SettingsViewModel @Inject constructor(
    private val settings: ReadingSettingsRepository,
    reciters: ReciterChoice,
    downloads: RecitationDownloads,
    timetables: TimetableRepository,
    private val alerts: AlertSettingsRepository,
    private val health: AlertHealth,
    silencer: PhoneSilencer,
    private val clock: Clock,
) : ViewModel() {
    val uiState: StateFlow<SettingsUiState> =
        combine(
            settings.settings,
            reciters.recitation,
            downloads.downloads,
            timetables.timetable,
            combine(alerts.settings, health.report, silencer.allowed, ::alertSummary),
        ) { reading, recitation, saved, timetable, alerts ->
            SettingsUiState.Ready(
                reading = reading,
                recitation = recitation,
                savedSurahs = saved.savedSurahs(recitation),
                prayer = timetable?.let(::prayerSummary),
                alerts = alerts,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), SettingsUiState.Loading)

    fun onKeepScreenOnChange(enabled: Boolean) {
        viewModelScope.launch { settings.setKeepScreenOn(enabled) }
    }

    fun onVolumeKeysTurnPagesChange(enabled: Boolean) {
        viewModelScope.launch { settings.setVolumeKeysTurnPages(enabled) }
    }

    fun onShown() = health.lookAgain()

    fun onCountdownChange(isOn: Boolean) {
        viewModelScope.launch { alerts.update { it.copy(countdown = Countdown(isOn)) } }
    }

    private fun alertSummary(settings: AlertSettings, report: HealthReport, maySilence: Boolean) = AlertSummary(
        silentMinutes = settings.silentMode.run { if (isOn) minutes else null },
        maySilence = maySilence,
        showsCountdown = settings.countdown.isOn,
        health = when {
            !report.isOn && !report.expectsAdhkar -> AlertsHealth.NothingOn
            (report.problems - if (report.isOn) emptySet() else NotForAdhkar).isNotEmpty() -> AlertsHealth.Blocked
            !report.isOn -> AlertsHealth.OnlyAdhkar
            report.isQuietNow -> AlertsHealth.Quiet
            else -> AlertsHealth.Fine
        },
    )

    private val HealthReport.expectsAdhkar: Boolean get() = adhkar.any { city != null || !it.isTiedToAPrayer }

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
        val NotForAdhkar = setOf(AlertProblem.NoneOn, AlertProblem.ExactAlarms, AlertProblem.City)
    }
}

sealed interface SettingsUiState {
    data object Loading : SettingsUiState

    data class Ready(
        val reading: ReadingSettings,
        val recitation: Recitation,
        val savedSurahs: Int = 0,
        val prayer: PrayerSummary? = null,
        val alerts: AlertSummary = AlertSummary(),
    ) : SettingsUiState
}

data class PrayerSummary(val city: City, val calculation: Calculation, val iqama: IqamaOrigin)

data class AlertSummary(
    val silentMinutes: Int? = null,
    val maySilence: Boolean = true,
    val showsCountdown: Boolean = false,
    val health: AlertsHealth = AlertsHealth.NothingOn,
)

enum class AlertsHealth { NothingOn, OnlyAdhkar, Fine, Quiet, Blocked }

enum class IqamaOrigin { Mosque, Country, None }
