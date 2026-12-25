package com.tawakkul.core.alarms.health

import com.tawakkul.core.alarms.AlarmSink
import com.tawakkul.core.alarms.PhoneZone
import com.tawakkul.core.alarms.Ringer
import com.tawakkul.core.alarms.adhan.AdhanDownloads
import com.tawakkul.core.alarms.adhan.AdhanRecording
import com.tawakkul.core.alarms.sharesTheClockWith
import com.tawakkul.core.data.AlertSettingsRepository
import com.tawakkul.core.data.PlaceRepository
import com.tawakkul.core.model.AlertProblem
import com.tawakkul.core.model.AlertSettings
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
    val isOn: Boolean = false,
    val isAudible: Boolean = false,
    val city: City? = null,
    val problems: List<AlertProblem> = emptyList(),
    val waitsForTheVoice: Boolean = false,
    val voiceFailed: Boolean = false,
    val isQuietNow: Boolean = false,
    val phone: PhoneState = PhoneState(),
)

private data class Voices(val saved: Set<AdhanRecording>, val failed: Set<AdhanRecording>)

@Singleton
@Suppress("LongParameterList")
class AlertHealth @Inject constructor(
    settings: AlertSettingsRepository,
    places: PlaceRepository,
    sink: AlarmSink,
    downloads: AdhanDownloads,
    private val checks: PhoneChecks,
    private val ringer: Ringer,
    private val phoneZone: PhoneZone,
    private val clock: Clock,
) {
    private val looks = MutableStateFlow(0)

    val report: Flow<HealthReport> = combine(
        settings.settings,
        places.place,
        sink.exactAllowed,
        combine(downloads.saved, downloads.failed, ::Voices),
        looks,
    ) { settings, place, exactAllowed, voices, _ ->
        val phone = checks.check(settings)
        val sharesTheClock = place == null || phoneZone.sharesTheClockWith(place, clock.instant())
        val missing = settings.audible().map { AdhanRecording.of(settings.muezzin(it), it) } - voices.saved
        HealthReport(
            isOn = settings.isOn,
            isAudible = settings.isAudible,
            city = place?.city,
            problems = listOfNotNull(
                AlertProblem.Notifications.takeUnless { phone.showsNotifications },
                AlertProblem.SomeNotifications.takeIf { phone.showsNotifications && phone.hidesSomeNotifications },
                AlertProblem.Battery.takeIf { phone.restrictsBattery },
                AlertProblem.ExactAlarms.takeUnless { exactAllowed },
                AlertProblem.Clock.takeUnless { sharesTheClock },
                AlertProblem.AlarmVolume.takeIf { settings.isAudible && phone.alarmVolumeIsOff },
            ),
            waitsForTheVoice = missing.isNotEmpty(),
            voiceFailed = missing.any { it in voices.failed },
            isQuietNow = ringer.isQuiet && settings.audible().any { !settings.alerts(it).playsOnSilent },
            phone = phone,
        )
    }.distinctUntilChanged()

    fun lookAgain() = looks.update { it + 1 }

    private fun AlertSettings.audible() = Prayer.entries.filter { alerts(it).isAudible }
}
