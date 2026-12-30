package com.tawakkul.core.alarms.health

import com.tawakkul.core.alarms.AlarmSink
import com.tawakkul.core.alarms.PhoneStart
import com.tawakkul.core.alarms.PhoneZone
import com.tawakkul.core.alarms.Ringer
import com.tawakkul.core.alarms.adhan.AdhanDownloads
import com.tawakkul.core.alarms.adhan.AdhanRecording
import com.tawakkul.core.alarms.sharesTheClockWith
import com.tawakkul.core.data.AdhkarSettingsRepository
import com.tawakkul.core.data.AlertArrivalsRepository
import com.tawakkul.core.data.AlertSettingsRepository
import com.tawakkul.core.data.PlaceRepository
import com.tawakkul.core.model.AdhkarReminder
import com.tawakkul.core.model.AlertProblem
import com.tawakkul.core.model.AlertSettings
import com.tawakkul.core.model.ExpectedAlert
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.prayertimes.City
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update

data class HealthReport(
    val on: Set<Prayer> = emptySet(),
    val adhkar: Set<AdhkarReminder> = emptySet(),
    val isAudible: Boolean = false,
    val city: City? = null,
    val problems: List<AlertProblem> = emptyList(),
    val waitsForTheVoice: Boolean = false,
    val voiceFailed: Boolean = false,
    val isQuietNow: Boolean = false,
    val missed: ExpectedAlert? = null,
    val phone: PhoneState = PhoneState(),
) {
    val isOn: Boolean get() = on.isNotEmpty()

    val expectsAnything: Boolean get() = isOn || adhkar.isNotEmpty()
}

private data class Voices(val saved: Set<AdhanRecording>, val failed: Set<AdhanRecording>)

@Singleton
@Suppress("LongParameterList")
class AlertHealth @Inject constructor(
    settings: AlertSettingsRepository,
    adhkar: AdhkarSettingsRepository,
    places: PlaceRepository,
    sink: AlarmSink,
    downloads: AdhanDownloads,
    arrivals: AlertArrivalsRepository,
    private val checks: PhoneChecks,
    private val ringer: Ringer,
    private val phoneZone: PhoneZone,
    private val phoneStart: PhoneStart,
    private val clock: Clock,
) {
    private val looks = MutableStateFlow(0)

    val report: Flow<HealthReport> = combine(
        combine(settings.settings, adhkar.settings, ::Pair),
        places.place,
        sink.exactAllowed,
        combine(downloads.saved, downloads.failed, ::Voices),
        combine(arrivals.arrivals, looks) { arrivals, _ -> arrivals },
    ) { (settings, adhkarSettings), place, exactAllowed, voices, arrivals ->
        val phone = checks.check(settings, adhkarSettings)
        val adhkar = adhkarSettings.remindersOn(phone.showsNotifications)
        val needsCity = settings.isOn || adhkar.any { it.isTiedToAPrayer }
        val sharesTheClock = place == null || phoneZone.sharesTheClockWith(place, clock.instant())
        val missing = settings.audible().map { AdhanRecording.of(settings.muezzin(it), it) } - voices.saved
        val missed = arrivals.settledAt(clock.instant(), phoneStart.at()).lastMissed
            .takeIf { (settings.isOn || adhkar.isNotEmpty()) && exactAllowed }
        HealthReport(
            on = Prayer.entries.filterTo(mutableSetOf()) { settings.alerts(it).isOn },
            adhkar = adhkar,
            isAudible = settings.isAudible,
            city = place?.city,
            problems = listOfNotNull(
                AlertProblem.NoneOn.takeUnless { settings.isOn },
                AlertProblem.City.takeIf { needsCity && place == null },
                AlertProblem.Notifications.takeUnless { phone.showsNotifications },
                AlertProblem.SomeNotifications.takeIf { phone.showsNotifications && phone.hidesSomeNotifications },
                AlertProblem.Battery.takeIf { phone.restrictsBattery },
                AlertProblem.ExactAlarms.takeUnless { exactAllowed },
                AlertProblem.Clock.takeUnless { sharesTheClock },
                AlertProblem.AlarmVolume.takeIf { settings.isAudible && phone.alarmVolumeIsOff },
                AlertProblem.Missed.takeIf { missed != null },
            ),
            waitsForTheVoice = missing.isNotEmpty(),
            voiceFailed = missing.any { it in voices.failed },
            isQuietNow = ringer.isQuiet && settings.audible().any { !settings.alerts(it).playsOnSilent },
            missed = missed,
            phone = phone,
        )
    }.distinctUntilChanged()

    fun lookAgain() = looks.update { it + 1 }

    private fun AlertSettings.audible() = Prayer.entries.filter { alerts(it).isAudible }
}
