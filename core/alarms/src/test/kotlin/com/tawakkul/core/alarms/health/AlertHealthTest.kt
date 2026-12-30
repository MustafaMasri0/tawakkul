package com.tawakkul.core.alarms.health

import com.tawakkul.core.alarms.AlarmKind
import com.tawakkul.core.alarms.RingerState
import com.tawakkul.core.alarms.adhan.AdhanRecording
import com.tawakkul.core.model.AdhkarReminder
import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.model.AlertArrivals
import com.tawakkul.core.model.AlertProblem
import com.tawakkul.core.model.AlertSettings
import com.tawakkul.core.model.ExpectedAlert
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.PrayerAlerts
import com.tawakkul.core.model.PrayerSound
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.testing.Cities
import com.tawakkul.core.testing.FakeAdhanDownloads
import com.tawakkul.core.testing.FakeAdhkarSettingsRepository
import com.tawakkul.core.testing.FakeAlarmSink
import com.tawakkul.core.testing.FakeAlertArrivalsRepository
import com.tawakkul.core.testing.FakeAlertSettingsRepository
import com.tawakkul.core.testing.FakePhoneChecks
import com.tawakkul.core.testing.FakePlaceRepository
import com.tawakkul.core.testing.FakeRinger
import com.tawakkul.core.testing.SettableClock
import com.tawakkul.core.testing.alertHealth
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AlertHealthTest {
    private val settings = FakeAlertSettingsRepository(all(PrayerAlerts(PrayerSound.Adhan)))
    private val adhkar = FakeAdhkarSettingsRepository(AdhkarSettings(reminders = emptySet()))
    private val sink = FakeAlarmSink()
    private val downloads = FakeAdhanDownloads()
    private val phone = FakePhoneChecks()
    private val ringer = FakeRinger()
    private val arrivals = FakeAlertArrivalsRepository()
    private val places =
        FakePlaceRepository(Place(Cities.Riyadh, Cities.Riyadh.coordinates, chosenByHand = true))
    private var phoneZone = Cities.Riyadh.zone
    private val health = alertHealth(
        settings = settings,
        places = places,
        sink = sink,
        downloads = downloads,
        arrivals = arrivals,
        checks = phone,
        ringer = ringer,
        phoneZone = { phoneZone },
        clock = SettableClock(Instant.parse("2026-12-26T13:00:00Z")),
        adhkar = adhkar,
    )

    @Test
    fun aPhoneThatAllowsEverythingHasNoProblem() = runTest {
        val report = health.report.first()

        assertEquals(
            HealthReport(on = Prayer.entries.toSet(), isAudible = true, city = Cities.Riyadh),
            report,
        )
    }

    @Test
    fun eachThingThatCanBlockTheAdhanIsFound() = runTest {
        phone.phone = PhoneState(showsNotifications = false)
        assertEquals(listOf(AlertProblem.Notifications), problems())

        phone.phone = PhoneState(hidesSomeNotifications = true)
        assertEquals(listOf(AlertProblem.SomeNotifications), problems())

        phone.phone = PhoneState(restrictsBattery = true)
        assertEquals(listOf(AlertProblem.Battery), problems())

        phone.phone = PhoneState(alarmVolumeIsOff = true)
        assertEquals(listOf(AlertProblem.AlarmVolume), problems())

        phone.phone = PhoneState()
        phoneZone = ZoneId.of("Europe/London")
        assertEquals(listOf(AlertProblem.Clock), problems())

        phoneZone = ZoneId.of("Asia/Kuwait")
        assertEquals(emptyList<AlertProblem>(), problems())

        sink.exactAllowed.value = false
        assertEquals(listOf(AlertProblem.ExactAlarms), problems())
    }

    @Test
    fun aMissingVoiceAndASilentPhoneAreOnlyNotes() = runTest {
        downloads.saved.value = setOf(AdhanRecording.AlafasyFajr)
        ringer.state = RingerState.Quiet

        val report = health.report.first()

        assertTrue(report.waitsForTheVoice)
        assertFalse(report.voiceFailed)
        assertTrue(report.isQuietNow)
        assertEquals(emptyList<AlertProblem>(), report.problems)

        downloads.failed.value = setOf(AdhanRecording.AlafasyFajr)
        assertFalse(health.report.first().voiceFailed)
        downloads.failed.value = setOf(AdhanRecording.Alafasy)
        assertTrue(health.report.first().voiceFailed)
    }

    @Test
    fun theSoundOnlyMattersWhereAPrayerMakesOne() = runTest {
        settings.settings.value = all(PrayerAlerts(PrayerSound.Silent))
        phone.phone = PhoneState(alarmVolumeIsOff = true)
        downloads.saved.value = emptySet()
        ringer.state = RingerState.Quiet

        val report = health.report.first()

        assertEquals(emptyList<AlertProblem>(), report.problems)
        assertFalse(report.waitsForTheVoice)
        assertFalse(report.isQuietNow)
    }

    @Test
    fun anAdhanThatMayPlayOnSilentIsNotQuiet() = runTest {
        settings.settings.value = all(PrayerAlerts(PrayerSound.Adhan, playsOnSilent = true))
        ringer.state = RingerState.Quiet

        assertFalse(health.report.first().isQuietNow)
    }

    @Test
    fun aChangeInThePhonesSettingsShowsAfterLookingAgain() = runTest(UnconfinedTestDispatcher()) {
        val reports = mutableListOf<HealthReport>()
        backgroundScope.launch { health.report.collect(reports::add) }
        phone.phone = PhoneState(showsNotifications = false)

        health.lookAgain()

        assertEquals(listOf(AlertProblem.Notifications), reports.last().problems)
    }

    @Test
    fun alertsThatAreOffOrHaveNoCityAreNeverFine() = runTest {
        places.place.value = null
        assertEquals(listOf(AlertProblem.City), problems())

        settings.settings.value = AlertSettings()
        assertEquals(listOf(AlertProblem.NoneOn), problems())
    }

    @Test
    fun anAlertThatNeverCameIsReported() = runTest {
        val asr = ExpectedAlert("Adhan", Prayer.Asr, Instant.parse("2026-12-26T12:55:00Z"))
        arrivals.arrivals.value = AlertArrivals(expected = setOf(asr))
        assertEquals(emptyList<AlertProblem>(), problems())

        val lost = asr.copy(at = Instant.parse("2026-12-26T12:50:00Z"))
        arrivals.arrivals.value = AlertArrivals(expected = setOf(lost))
        assertEquals(listOf(AlertProblem.Missed), problems())
        assertEquals(lost, health.report.first().missed)
    }

    @Test
    fun adhkarRemindersAloneAreCheckedToo() = runTest {
        settings.settings.value = AlertSettings()
        adhkar.settings.value = AdhkarSettings(reminders = setOf(AdhkarReminder.Evening), remindersChosen = true)
        assertEquals(setOf(AdhkarReminder.Evening), health.report.first().adhkar)
        assertTrue(health.report.first().expectsAnything)

        phone.phone = PhoneState(showsNotifications = false)
        assertEquals(listOf(AlertProblem.NoneOn, AlertProblem.Notifications), problems())

        phone.phone = PhoneState()
        places.place.value = null
        assertEquals(listOf(AlertProblem.NoneOn, AlertProblem.City), problems())
        adhkar.settings.value = AdhkarSettings(reminders = setOf(AdhkarReminder.Sleep), remindersChosen = true)
        assertEquals(listOf(AlertProblem.NoneOn), problems())
    }

    @Test
    fun remindersNobodyChoseAreNotExpectedWithoutNotifications() = runTest {
        settings.settings.value = AlertSettings()
        adhkar.settings.value = AdhkarSettings()
        phone.phone = PhoneState(showsNotifications = false)

        assertFalse(health.report.first().expectsAnything)
    }

    @Test
    fun anAdhkarReminderThatNeverCameIsReported() = runTest {
        settings.settings.value = AlertSettings()
        adhkar.settings.value = AdhkarSettings()
        val lost = ExpectedAlert(AlarmKind.Adhkar.name, Prayer.Asr, Instant.parse("2026-12-26T12:25:00Z"))
        arrivals.arrivals.value = AlertArrivals(expected = setOf(lost))

        assertEquals(lost, health.report.first().missed)
    }

    private suspend fun problems() = health.report.first().problems

    private fun all(alerts: PrayerAlerts) = AlertSettings(prayers = Prayer.entries.associateWith { alerts })
}
