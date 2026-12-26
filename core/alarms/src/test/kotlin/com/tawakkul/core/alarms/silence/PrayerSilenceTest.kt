package com.tawakkul.core.alarms.silence

import com.tawakkul.core.alarms.RingerState
import com.tawakkul.core.model.AlertSettings
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.PrayerAlerts
import com.tawakkul.core.model.SilentMode
import com.tawakkul.core.prayertimes.IqamaTimes
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.prayertimes.Timetable
import com.tawakkul.core.testing.Cities
import com.tawakkul.core.testing.FakeAlertSettingsRepository
import com.tawakkul.core.testing.FakePhoneSilencer
import com.tawakkul.core.testing.FakePlaceRepository
import com.tawakkul.core.testing.FakePrayerSettingsRepository
import com.tawakkul.core.testing.FakeRinger
import com.tawakkul.core.testing.FakeSilenceAlarm
import com.tawakkul.core.testing.FakeTimetableRepository
import com.tawakkul.core.testing.SettableClock
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PrayerSilenceTest {
    private val places = FakePlaceRepository(Place(Cities.Riyadh, Cities.Riyadh.coordinates, chosenByHand = true))
    private val calculation = FakePrayerSettingsRepository()
    private val settings = FakeAlertSettingsRepository(AlertSettings(silentMode = SilentMode(isOn = true)))
    private val ringer = FakeRinger()
    private val silencer = FakePhoneSilencer(ringer = ringer)
    private val alarm = FakeSilenceAlarm()
    private val clock = SettableClock(riyadhAt("2026-12-26T16:00"))
    private var iqama = SaudiIqama
    private var phoneZone = Cities.Riyadh.zone

    @Test
    fun thePhoneIsSilentFromTheIqamaForTwentyMinutes() = test { silence ->
        assertEquals(riyadhAt("2026-12-26T17:22"), alarm.at)

        silence.at("17:22")
        assertEquals(RingerState.Quiet, ringer.state)
        assertEquals(riyadhAt("2026-12-26T17:42"), alarm.at)

        silence.at("17:42")
        assertEquals(RingerState.Normal, ringer.state)
        assertNull(saved().until)
        assertEquals(riyadhAt("2026-12-26T19:02"), alarm.at)
    }

    @Test
    fun withoutAnIqamaItWaitsFiveMinutesAfterTheAdhan() {
        iqama = IqamaTimes.None
        test { assertEquals(riyadhAt("2026-12-26T17:17"), alarm.at) }
    }

    @Test
    fun theIqamaReminderIsHeardFirst() {
        settings.settings.value = AlertSettings(
            prayers = mapOf(Prayer.Maghrib to PrayerAlerts(iqamaReminder = true)),
            silentMode = SilentMode(isOn = true),
        )
        test { assertEquals(riyadhAt("2026-12-26T17:22:15"), alarm.at) }
    }

    @Test
    fun onFridayItStartsAtTheKhutbah() = test { silence ->
        calculation.update { it.copy(mosqueKhutbah = LocalTime.of(12, 10)) }
        clock.now = riyadhAt("2027-01-01T11:00")
        silence.update()

        assertEquals(riyadhAt("2027-01-01T12:10"), alarm.at)
    }

    @Test
    fun aChosenLengthIsKept() = test { silence ->
        settings.update { it.copy(silentMode = it.silentMode.copy(minutes = 35)) }

        silence.at("17:22")

        assertEquals(riyadhAt("2026-12-26T17:57"), alarm.at)
    }

    @Test
    fun turningItOffEndsTheSilenceAtOnce() = test { silence ->
        silence.at("17:22")

        settings.update { it.copy(silentMode = SilentMode(isOn = false, until = it.silentMode.until)) }

        assertEquals(RingerState.Normal, ringer.state)
        assertNull(alarm.at)
        assertNull(saved().until)
    }

    @Test
    fun settingTheClockBackEndsTheSilence() = test { silence ->
        silence.at("17:22")

        silence.at("15:00")

        assertEquals(RingerState.Normal, ringer.state)
        silence.at("17:22")
        assertEquals(RingerState.Quiet, ringer.state)
    }

    @Test
    fun aPhoneMadeLoudByHandStaysLoud() = test { silence ->
        silence.at("17:22")
        ringer.state = RingerState.Normal

        silence.at("17:30")
        assertEquals(RingerState.Normal, ringer.state)
        silence.at("17:42")
        silence.at("17:43")

        assertEquals(1, silencer.silenced)
    }

    @Test
    fun afterARestartItStillEndsOnTime() {
        test { it.at("17:22") }
        test { silence ->
            assertEquals(riyadhAt("2026-12-26T17:42"), alarm.at)
            assertEquals(1, silencer.silenced)

            silence.at("17:50")
            assertEquals(RingerState.Normal, ringer.state)
        }
    }

    @Test
    fun losingTheCityEndsItOnTime() = test { silence ->
        silence.at("17:22")
        places.place.value = null
        assertEquals(riyadhAt("2026-12-26T17:42"), alarm.at)

        silence.at("17:42")

        assertEquals(RingerState.Normal, ringer.state)
        assertNull(alarm.at)
    }

    @Test
    fun aPhoneThatIsAlreadySilentIsLeftAlone() = test { silence ->
        ringer.state = RingerState.Quiet

        silence.at("17:22")
        silence.at("17:42")

        assertEquals(RingerState.Quiet, ringer.state)
        assertEquals(0, silencer.silenced)
    }

    @Test
    fun withoutPermissionNothingChanges() = test { silence ->
        silencer.allowed.value = false
        silence.at("17:22")
        assertEquals(RingerState.Normal, ringer.state)

        silencer.allowed.value = true
        silence.at("17:25")
        assertEquals("it waits for the next prayer", 0, silencer.silenced)
    }

    @Test
    fun takingAccessAwayDuringTheSilenceRestoresTheRingerOnceItIsBack() = test { silence ->
        silence.at("17:22")
        silencer.allowed.value = false

        silence.at("17:42")
        assertEquals(RingerState.Quiet, ringer.state)
        assertEquals(riyadhAt("2026-12-26T19:02"), alarm.at)

        silencer.allowed.value = true
        assertEquals(RingerState.Normal, ringer.state)
        assertNull(saved().until)

        silence.at("19:02")
        assertEquals(2, silencer.silenced)
    }

    @Test
    fun aRestoreThePhoneRefusesWithAccessDoesNotStopLaterSilences() = test { silence ->
        silence.at("17:22")
        silencer.refusesRestore = true

        silence.at("17:42")
        assertNull(saved().until)

        silencer.refusesRestore = false
        ringer.state = RingerState.Normal
        silence.at("19:02")
        assertEquals(2, silencer.silenced)
    }

    @Test
    fun aRingerLeftSilentWithoutAccessIsRestoredAfterARestart() {
        test { silence ->
            silence.at("17:22")
            silencer.allowed.value = false
            silence.at("17:42")
        }
        silencer.allowed.value = true

        test { assertEquals(RingerState.Normal, ringer.state) }
    }

    @Test
    fun aTravellersPhoneIsNotSilencedAtOldTimes() = test { silence ->
        phoneZone = ZoneId.of("Europe/London")

        silence.at("17:22")

        assertEquals(0, silencer.silenced)
    }

    @Test
    fun aLateAlarmSilencesOnlyWhatIsLeft() = test { silence ->
        silence.at("17:30")
        assertEquals(RingerState.Quiet, ringer.state)
        assertEquals(riyadhAt("2026-12-26T17:42"), alarm.at)

        silence.at("17:42")
        silence.at("19:30")
        assertEquals("the silence for Isha is over by now", 1, silencer.silenced)
    }

    @Test
    fun turningItOnDuringAPrayerWaitsForTheNextOne() {
        clock.now = riyadhAt("2026-12-26T17:25")
        test {
            assertEquals(0, silencer.silenced)
            assertEquals(riyadhAt("2026-12-26T19:02"), alarm.at)
        }
    }

    @Test
    fun movingTheIqamaAfterThePrayerDoesNotSilenceAgain() = test { silence ->
        silence.at("17:22")
        silence.at("17:42")
        clock.now = riyadhAt("2026-12-26T17:45")

        calculation.update { it.copy(mosqueIqama = mapOf(Prayer.Maghrib to 15)) }
        assertEquals(RingerState.Normal, ringer.state)

        calculation.update { it.copy(mosqueIqama = mapOf(Prayer.Maghrib to 40)) }
        assertEquals(riyadhAt("2026-12-26T19:02"), alarm.at)
    }

    @Test
    fun movingTheIqamaDuringThePrayerItWasTurnedOnInDoesNotSilence() {
        clock.now = riyadhAt("2026-12-26T17:25")
        test {
            clock.now = riyadhAt("2026-12-26T17:28")

            calculation.update { it.copy(mosqueIqama = mapOf(Prayer.Maghrib to 15)) }

            assertEquals(RingerState.Normal, ringer.state)
        }
    }

    @Test
    fun theSamePrayerIsSilentAgainTheNextDay() = test { silence ->
        silence.at("17:22")
        silence.at("17:42")
        clock.now = riyadhAt("2026-12-27T17:24")

        silence.update()

        assertEquals(2, silencer.silenced)
    }

    @Test
    fun aKhutbahAtOrBeforeTheAdhanWaitsUntilTheAdhanIsHeard() = test { silence ->
        clock.now = riyadhAt("2027-01-01T11:00")
        calculation.update { it.copy(mosqueKhutbah = LocalTime.of(11, 30)) }
        silence.update()

        val adhan = Timetable(checkNotNull(places.place.value), calculation.settings.value, iqama)
            .day(LocalDate.parse("2027-01-01")).adhan.getValue(Prayer.Dhuhr)
        assertEquals(adhan + Duration.ofSeconds(15), alarm.at)
    }

    @Test
    fun aSilenceWhoseEndCannotBeSavedDoesNotStart() = test { silence ->
        settings.refusesSaves = true

        silence.at("17:22")
        assertEquals(RingerState.Normal, ringer.state)

        silence.at("17:42")
        silence.at("19:22")
        assertEquals(0, silencer.silenced)
    }

    @Test
    fun itSilencesWhatIsLeftOnceTheEndCanBeSaved() = test { silence ->
        settings.refusesSaves = true
        silence.at("17:22")

        settings.refusesSaves = false
        silence.at("17:25")

        assertEquals(RingerState.Quiet, ringer.state)
        assertEquals(riyadhAt("2026-12-26T17:42"), alarm.at)
    }

    @Test
    fun offMeansNoAlarm() {
        settings.settings.value = AlertSettings()
        test { assertNull(alarm.at) }
    }

    private fun test(body: suspend TestScope.(PrayerSilence) -> Unit) = runTest(UnconfinedTestDispatcher()) {
        val silence = PrayerSilence(
            timetables = FakeTimetableRepository(places, calculation, iqama),
            settings = settings,
            silencer = silencer,
            ringer = ringer,
            alarm = alarm,
            phoneZone = { phoneZone },
            clock = clock,
            scope = backgroundScope,
        )
        silence.start()
        body(silence)
    }

    private suspend fun PrayerSilence.at(time: String) {
        clock.now = riyadhAt("2026-12-26T$time")
        update()
    }

    private fun saved() = settings.settings.value.silentMode

    private fun riyadhAt(time: String) = LocalDateTime.parse(time).atZone(Cities.Riyadh.zone).toInstant()

    private companion object {
        val SaudiIqama = IqamaTimes.parse(
            """{"updated": "2026-12-25", "countries": [{"country": "SA", "source": "https://example.com",
            "iqama": {"fajr": 25, "dhuhr": 20, "asr": 20, "maghrib": 10, "isha": 20}}]}""",
        )
    }
}
