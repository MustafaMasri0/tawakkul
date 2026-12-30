package com.tawakkul.core.testing

import com.tawakkul.core.alarms.AlarmSink
import com.tawakkul.core.alarms.PhoneStart
import com.tawakkul.core.alarms.PhoneZone
import com.tawakkul.core.alarms.Ringer
import com.tawakkul.core.alarms.RingerState
import com.tawakkul.core.alarms.adhan.AdhanDownloads
import com.tawakkul.core.alarms.countdown.CountdownDisplay
import com.tawakkul.core.alarms.health.AlertHealth
import com.tawakkul.core.alarms.health.PhoneChecks
import com.tawakkul.core.alarms.health.PhoneState
import com.tawakkul.core.alarms.silence.PhoneSilencer
import com.tawakkul.core.alarms.silence.SilenceAlarm
import com.tawakkul.core.data.AdhkarSettingsRepository
import com.tawakkul.core.data.AlertArrivalsRepository
import com.tawakkul.core.data.AlertSettingsRepository
import com.tawakkul.core.data.PlaceRepository
import com.tawakkul.core.data.PrayerTimes
import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.model.AlertSettings
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.MutableStateFlow

class FakePhoneSilencer(allowed: Boolean = true, private val ringer: FakeRinger = FakeRinger()) : PhoneSilencer {
    override val allowed = MutableStateFlow(allowed)

    override val isAllowed: Boolean get() = allowed.value

    var silenced = 0
        private set

    override fun silence() {
        silenced++
        ringer.state = RingerState.Quiet
    }

    var refusesRestore = false

    override fun restore(): Boolean {
        val restores = isAllowed && !refusesRestore
        if (restores) ringer.state = RingerState.Normal
        return restores
    }
}

class FakeSilenceAlarm : SilenceAlarm {
    var at: Instant? = null
        private set

    override fun set(at: Instant?) {
        this.at = at
    }
}

class FakePhoneChecks(var phone: PhoneState = PhoneState()) : PhoneChecks {
    override fun check(settings: AlertSettings, adhkar: AdhkarSettings): PhoneState = phone
}

class FakeCountdownDisplay : CountdownDisplay {
    var shown: Pair<PrayerTimes.Ready, Duration?>? = null
        private set

    override fun show(times: PrayerTimes.Ready, left: Duration?) {
        shown = times to left
    }

    override fun hide() {
        shown = null
    }
}

fun alertHealth(
    settings: AlertSettingsRepository,
    places: PlaceRepository = FakePlaceRepository(),
    sink: AlarmSink = FakeAlarmSink(),
    downloads: AdhanDownloads = FakeAdhanDownloads(),
    arrivals: AlertArrivalsRepository = FakeAlertArrivalsRepository(),
    checks: PhoneChecks = FakePhoneChecks(),
    ringer: Ringer = FakeRinger(),
    phoneZone: PhoneZone = PhoneZone { ZoneOffset.UTC },
    phoneStart: PhoneStart = PhoneStart { Instant.EPOCH },
    clock: Clock = SettableClock(Instant.EPOCH),
    adhkar: AdhkarSettingsRepository = FakeAdhkarSettingsRepository(AdhkarSettings(reminders = emptySet())),
) = AlertHealth(settings, adhkar, places, sink, downloads, arrivals, checks, ringer, phoneZone, phoneStart, clock)
