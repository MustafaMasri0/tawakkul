package com.tawakkul.feature.prayer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.alarms.AlarmSink
import com.tawakkul.core.alarms.adhan.AdhanDownloads
import com.tawakkul.core.alarms.adhan.AdhanRecording
import com.tawakkul.core.alarms.adhan.AdhanSample
import com.tawakkul.core.alarms.adhan.AdhanSampler
import com.tawakkul.core.audio.Connection
import com.tawakkul.core.audio.NetworkMonitor
import com.tawakkul.core.data.AdhkarSettingsRepository
import com.tawakkul.core.data.AlertSettingsRepository
import com.tawakkul.core.data.TimetableRepository
import com.tawakkul.core.data.updatePrayer
import com.tawakkul.core.model.AdhkarReminder
import com.tawakkul.core.model.Muezzin
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.PrayerAlerts
import com.tawakkul.core.model.PrayerSound
import com.tawakkul.core.prayertimes.Timetable
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = PrayerAlertsViewModel.Factory::class)
@Suppress("LongParameterList")
class PrayerAlertsViewModel @AssistedInject constructor(
    @Assisted private val prayer: Prayer,
    timetables: TimetableRepository,
    private val settings: AlertSettingsRepository,
    private val adhkar: AdhkarSettingsRepository,
    private val sampler: AdhanSampler,
    downloads: AdhanDownloads,
    network: NetworkMonitor,
    alarms: AlarmSink,
    private val clock: Clock,
) : ViewModel() {
    private val notificationsAllowed = MutableStateFlow(false)
    private val remindsOfAdhkar: Flow<Boolean> =
        combine(adhkar.settings, notificationsAllowed) { settings, allowed ->
            AdhkarReminder.after(prayer) in settings.remindersOn(allowed)
        }
    private val sample: Flow<Sample> =
        combine(sampler.sample, downloads.saved, network.connection) { adhan, saved, connection ->
            Sample(adhan, saved, isOnline = connection != Connection.Offline)
        }

    val uiState: StateFlow<PrayerAlertsUiState> = combine(
        timetables.timetable.filterNotNull().map { it.timesOf(prayer, clock.instant()) },
        settings.settings,
        sample,
        remindsOfAdhkar,
        alarms.exactAllowed,
    ) { times, settings, sample, remindsOfAdhkar, exactAllowed ->
        val alerts = settings.alerts(prayer)
        val muezzin = settings.muezzin(prayer)
        PrayerAlertsUiState.Ready(
            prayer = prayer,
            times = times,
            alerts = alerts,
            muezzin = muezzin,
            sample = sample.of(AdhanRecording.of(muezzin, prayer)),
            remindsOfAdhkar = remindsOfAdhkar,
            mayBeLate = alerts.isOn && !exactAllowed,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), PrayerAlertsUiState.Loading(prayer))

    fun onSoundChange(sound: PrayerSound) {
        sampler.stop()
        viewModelScope.launch {
            settings.update {
                it.copy(adhanAnswered = true, prayers = it.prayers + (prayer to it.alerts(prayer).copy(sound = sound)))
            }
        }
    }

    fun onPlayOnSilentChange(playsOnSilent: Boolean) = change { it.copy(playsOnSilent = playsOnSilent) }

    fun onReminderChange(on: Boolean) =
        change { it.copy(reminderMinutes = if (on) PrayerAlerts.REMINDER_MINUTES else null) }

    fun onReminderMinutesChange(minutes: Int) =
        change { it.copy(reminderMinutes = minutes.coerceIn(PrayerAlerts.ReminderRange)) }

    fun onIqamaReminderChange(on: Boolean) = change { it.copy(iqamaReminder = on) }

    fun onNotificationsAllowed(allowed: Boolean) {
        notificationsAllowed.value = allowed
    }

    fun onAdhkarReminderChange(on: Boolean) {
        viewModelScope.launch {
            adhkar.update { it.choosing(AdhkarReminder.after(prayer), on, notificationsAllowed.value) }
        }
    }

    fun onToggleSample() {
        viewModelScope.launch {
            val recording = AdhanRecording.of(settings.settings.first().muezzin(prayer), prayer)
            if (sampler.sample.value.playing == recording) sampler.stop() else sampler.play(recording)
        }
    }

    fun onHidden() = sampler.stop()

    private fun change(change: (PrayerAlerts) -> PrayerAlerts) {
        viewModelScope.launch { settings.updatePrayer(prayer, change) }
    }

    @AssistedFactory
    interface Factory {
        fun create(prayer: Prayer): PrayerAlertsViewModel
    }
}

internal data class Sample(val adhan: AdhanSample, val saved: Set<AdhanRecording>, val isOnline: Boolean) {
    fun of(recording: AdhanRecording) = SampleState(
        isPlaying = recording == adhan.playing,
        isLoading = recording == adhan.playing && adhan.isLoading,
        hasFailed = recording == adhan.failed,
        isEnabled = isOnline || recording in saved || recording == adhan.playing,
    )
}

private fun Timetable.timesOf(prayer: Prayer, now: Instant): AlertTimes {
    val today = now.atZone(place.zone).toLocalDate()
    val day = day(today)
    val isJumuah = prayer == Prayer.Dhuhr && today.dayOfWeek == DayOfWeek.FRIDAY
    return AlertTimes(
        isJumuah = isJumuah,
        adhan = day.adhan.getValue(prayer).atZone(place.zone).toLocalTime(),
        iqama = iqama(day)?.get(prayer)?.atZone(place.zone)?.toLocalTime(),
        khutbah = if (isJumuah) khutbah(today) else null,
        hasIqama = (0L..1L).any { iqama(day(today.plusDays(it)))?.containsKey(prayer) == true },
    )
}

data class SampleState(
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val hasFailed: Boolean = false,
    val isEnabled: Boolean = true,
)

sealed interface PrayerAlertsUiState {
    val prayer: Prayer

    data class Loading(override val prayer: Prayer) : PrayerAlertsUiState

    data class Ready(
        override val prayer: Prayer,
        val times: AlertTimes,
        val alerts: PrayerAlerts,
        val muezzin: Muezzin = Muezzin.Alafasy,
        val sample: SampleState = SampleState(),
        val remindsOfAdhkar: Boolean = false,
        val mayBeLate: Boolean = false,
    ) : PrayerAlertsUiState
}

data class AlertTimes(
    val isJumuah: Boolean,
    val adhan: LocalTime,
    val iqama: LocalTime?,
    val khutbah: LocalTime?,
    val hasIqama: Boolean,
)

internal const val STOP_TIMEOUT_MILLIS = 5_000L
