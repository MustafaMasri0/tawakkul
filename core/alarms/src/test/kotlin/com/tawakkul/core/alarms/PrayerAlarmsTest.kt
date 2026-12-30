package com.tawakkul.core.alarms

import com.tawakkul.core.alarms.adhan.AdhanRecording
import com.tawakkul.core.data.AlertSettingsRepository
import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.model.AlertSettings
import com.tawakkul.core.model.Muezzin
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.PrayerAlerts
import com.tawakkul.core.model.PrayerSound
import com.tawakkul.core.prayertimes.City
import com.tawakkul.core.prayertimes.IqamaTimes
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.prayertimes.Timetable
import com.tawakkul.core.testing.Cities
import com.tawakkul.core.testing.FakeAdhanDownloads
import com.tawakkul.core.testing.FakeAdhkarProgressRepository
import com.tawakkul.core.testing.FakeAdhkarSettingsRepository
import com.tawakkul.core.testing.FakeAlarmSink
import com.tawakkul.core.testing.FakeAlertArrivalsRepository
import com.tawakkul.core.testing.FakeAlertSettingsRepository
import com.tawakkul.core.testing.FakeAnnouncer
import com.tawakkul.core.testing.FakePlaceRepository
import com.tawakkul.core.testing.FakePrayerSettingsRepository
import com.tawakkul.core.testing.FakeRinger
import com.tawakkul.core.testing.FakeTimetableRepository
import com.tawakkul.core.testing.SettableClock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PrayerAlarmsTest {
    private val places = FakePlaceRepository(placeIn(Cities.Riyadh))
    private val calculation = FakePrayerSettingsRepository()
    private val iqama = IqamaTimes.parse(
        """{"updated": "2026-12-25", "countries": [{"country": "SA", "source": "https://example.com",
        "iqama": {"fajr": 25, "dhuhr": 20, "asr": 20, "maghrib": 10, "isha": 20}}]}""",
    )
    private val settings = FakeAlertSettingsRepository(all(PrayerAlerts(PrayerSound.Adhan)))
    private val sink = FakeAlarmSink()
    private val ringer = FakeRinger()
    private val announcer = FakeAnnouncer()
    private val downloads = FakeAdhanDownloads()
    private val clock = SettableClock(riyadhAt("2026-12-26T16:00"))
    private val arrivals = FakeAlertArrivalsRepository()
    private var phoneStart = Instant.EPOCH
    private var phoneZone = Cities.Riyadh.zone

    @Test
    fun everyPrayerIsSetForItsNextTime() = test {
        val times = sink.alarms.associate { it.prayer to it.at.atZone(Cities.Riyadh.zone).toLocalDateTime() }

        assertEquals(Prayer.entries.toSet(), times.keys)
        assertEquals("2026-12-26T17:12", times[Prayer.Maghrib].toString())
        assertEquals("2026-12-27", times[Prayer.Fajr]?.toLocalDate().toString())
        assertEquals("2026-12-27", times[Prayer.Asr]?.toLocalDate().toString())
    }

    @Test
    fun remindersComeBeforeTheAdhanAndAtTheIqama() = test {
        val alerts = PrayerAlerts(PrayerSound.Silent, reminderMinutes = 15, iqamaReminder = true)
        settings.settings.value = AlertSettings(prayers = mapOf(Prayer.Maghrib to alerts))

        val times = sink.alarms.associate { it.kind to it.at.atZone(Cities.Riyadh.zone).toLocalTime() }

        assertEquals(
            mapOf(
                AlarmKind.Reminder to LocalTime.of(16, 57),
                AlarmKind.Adhan to LocalTime.of(17, 12),
                AlarmKind.Iqama to LocalTime.of(17, 22),
            ),
            times,
        )
    }

    @Test
    fun aNewCityOrCalculationMovesTheAlarms() = test {
        calculation.update { it.moveAdhan(Prayer.Maghrib, by = 3) }
        assertEquals(LocalTime.of(17, 15), maghrib().at.atZone(Cities.Riyadh.zone).toLocalTime())

        places.choose(Cities.Dubai)
        phoneZone = Cities.Dubai.zone
        val dubai = Timetable(placeIn(Cities.Dubai), calculation.settings.value, iqama)
        assertEquals(dubai.day(LocalDate.parse("2026-12-26")).adhan[Prayer.Maghrib], maghrib().at)
    }

    @Test
    fun nothingIsSetWhenEveryAlertIsOffOrThereIsNoCity() = test {
        settings.settings.value = AlertSettings()
        assertEquals(emptyList<PrayerAlarm>(), sink.alarms)

        settings.settings.value = all(PrayerAlerts(PrayerSound.Adhan))
        places.place.value = null
        assertEquals(emptyList<PrayerAlarm>(), sink.alarms)
    }

    @Test
    fun theAdhanPlaysAndTheNextOneIsSet() = test { alarms ->
        settings.update { it.copy(muezzin = Muezzin.AliMulla, volume = 0.4f) }
        val maghrib = maghrib()

        ring(alarms, maghrib)

        assertEquals(
            listOf(AdhanRequest(maghrib, AdhanRecording.AliMulla, takbirOnly = false, volume = 0.4f)),
            announcer.played,
        )
        assertEquals("2026-12-27", maghrib().at.atZone(Cities.Riyadh.zone).toLocalDate().toString())
    }

    @Test
    fun fajrHasItsOwnVoice() = test { alarms ->
        settings.update { it.copy(muezzin = Muezzin.AliMulla) }

        ring(alarms, sink.alarms.first { it.prayer == Prayer.Fajr })

        assertEquals(AdhanRecording.AlafasyFajr, announcer.played.single().recording)
    }

    @Test
    fun shortPlaysOnlyTheTakbir() = test { alarms ->
        settings.settings.value = all(PrayerAlerts(PrayerSound.Short))

        ring(alarms, maghrib())

        assertTrue(announcer.played.single().takbirOnly)
    }

    @Test
    fun aQuietPhoneStaysQuietUnlessThatPrayerMayPlay() = test { alarms ->
        ringer.state = RingerState.Quiet
        val fajr = sink.alarms.first { it.prayer == Prayer.Fajr }
        ring(alarms, fajr)
        assertEquals(listOf(fajr to false), announcer.notified)

        settings.update {
            it.copy(prayers = it.prayers + (Prayer.Dhuhr to PrayerAlerts(PrayerSound.Adhan, playsOnSilent = true)))
        }
        ring(alarms, sink.alarms.first { it.prayer == Prayer.Dhuhr })
        assertEquals(Prayer.Dhuhr, announcer.played.single().alarm.prayer)
    }

    @Test
    fun theAdhanNeverPlaysOverACall() = test { alarms ->
        settings.settings.value = all(PrayerAlerts(PrayerSound.Adhan, playsOnSilent = true))
        ringer.state = RingerState.InCall
        val maghrib = maghrib()

        ring(alarms, maghrib)

        assertEquals(listOf(maghrib to false), announcer.notified)
        assertEquals(emptyList<AdhanRequest>(), announcer.played)
    }

    @Test
    fun thePhonesOwnSoundStandsInForAMissingVoice() = test { alarms ->
        downloads.saved.value = emptySet()
        val maghrib = maghrib()
        ring(alarms, maghrib)
        assertEquals(listOf(maghrib to true), announcer.notified)

        downloads.saved.value = AdhanRecording.entries.toSet()
        announcer.canPlay = false
        val isha = sink.alarms.first { it.prayer == Prayer.Isha }
        ring(alarms, isha)
        assertEquals(listOf(maghrib to true, isha to true), announcer.notified)
    }

    @Test
    fun aLateAlarmOnlyNotifiesAndAVeryLateOneIsSkipped() = test { alarms ->
        val maghrib = maghrib()
        ring(alarms, maghrib, late = Duration.ofMinutes(12))
        assertEquals(listOf(maghrib to true), announcer.notified)
        assertEquals(emptyList<AdhanRequest>(), announcer.played)

        ring(alarms, sink.alarms.first { it.prayer == Prayer.Isha }, late = Duration.ofHours(1))
        assertEquals(1, announcer.notified.size)
        assertEquals(Prayer.entries.size, sink.alarms.size)
    }

    @Test
    fun anAlertTurnedOffMeanwhileStaysOff() = test { alarms ->
        val maghrib = maghrib()
        settings.settings.value = AlertSettings()

        ring(alarms, maghrib)

        assertEquals(emptyList<Pair<PrayerAlarm, Boolean>>(), announcer.notified)
        assertEquals(emptyList<AdhanRequest>(), announcer.played)
    }

    @Test
    fun anAlarmStillNotifiesWhenTheSettingsCannotBeRead() = test {
        val maghrib = maghrib()
        val unreadable = object : AlertSettingsRepository {
            override val settings = emptyFlow<AlertSettings>().onCompletion { awaitCancellation() }
            override suspend fun update(change: (AlertSettings) -> AlertSettings) = false
        }
        clock.now = maghrib.at

        prayerAlarms(unreadable).onAlarm(maghrib)

        assertEquals(listOf(maghrib to true), announcer.notified)
        assertEquals(Prayer.entries.size, sink.alarms.size)
    }

    @Test
    fun aMissedAlertIsReportedUntilThatPrayersAlertArrives() = test { alarms ->
        val fajr = next(Prayer.Fajr)
        clock.now = fajr.at + Duration.ofMinutes(2)
        alarms.schedule()
        clock.now = fajr.at + Duration.ofHours(1)
        alarms.schedule()
        assertEquals(fajr.expected, arrivals.arrivals.value.lastMissed)

        ring(alarms, next(Prayer.Dhuhr))
        assertEquals(fajr.expected, arrivals.arrivals.value.lastMissed)

        ring(alarms, next(Prayer.Fajr))
        assertNull(arrivals.arrivals.value.missed.find { it.prayer == Prayer.Fajr })
    }

    @Test
    fun aMissedAlertStaysReportedWhenTheAppWasNeverOpenedInBetween() = test { alarms ->
        val maghrib = maghrib()

        ring(alarms, next(Prayer.Isha))

        assertEquals(maghrib.expected, arrivals.arrivals.value.lastMissed)
    }

    @Test
    fun turningAMissedAlertOffEndsItsReport() = test { alarms ->
        clock.now = maghrib().at + Duration.ofHours(1)
        alarms.schedule()
        settings.update { it.copy(prayers = it.prayers + (Prayer.Maghrib to PrayerAlerts())) }

        assertNull(arrivals.arrivals.value.lastMissed)
    }

    @Test
    fun aDeliveredAlertIsNeverCalledMissing() = test { alarms ->
        ring(alarms, maghrib())
        clock.now += Duration.ofMinutes(30)
        alarms.schedule()

        assertNull(arrivals.arrivals.value.lastMissed)
    }

    @Test
    fun anAlertWhileThePhoneWasOffIsNotMissing() = test { alarms ->
        val maghrib = maghrib()
        phoneStart = maghrib.at + Duration.ofMinutes(20)
        clock.now = maghrib.at + Duration.ofHours(1)
        alarms.schedule()

        assertNull(arrivals.arrivals.value.lastMissed)
    }

    @Test
    fun anAlertTurnedOffBeforeItsTimeIsNotMissing() = test { alarms ->
        val maghrib = maghrib()
        settings.settings.value = AlertSettings()
        clock.now = maghrib.at + Duration.ofHours(1)
        alarms.schedule()

        assertNull(arrivals.arrivals.value.lastMissed)
    }

    @Test
    fun aTravellerIsAskedOnceAndHearsNoOldTimes() = test { alarms ->
        phoneZone = ZoneId.of("Europe/London")
        alarms.onTimeZoneChanged()
        assertEquals(Cities.Riyadh, announcer.question)

        val maghrib = maghrib()
        ring(alarms, maghrib)
        assertEquals(listOf(maghrib to false), announcer.notified)

        phoneZone = Cities.Riyadh.zone
        alarms.onTimeZoneChanged()
        assertNull(announcer.question)
    }

    @Test
    fun aZoneWithTheSameClockIsNoTravel() = test { alarms ->
        phoneZone = ZoneId.of("Asia/Kuwait")

        alarms.onTimeZoneChanged()

        assertNull(announcer.question)
    }

    @Test
    fun choosingANewCityAnswersTheQuestion() = test { alarms ->
        phoneZone = Cities.Dubai.zone
        alarms.onTimeZoneChanged()

        places.choose(Cities.Dubai)

        assertNull(announcer.question)
    }

    @Test
    fun aLateReminderDoesNotEraseThePrayersOwnAlert() = test { alarms ->
        settings.settings.value = all(PrayerAlerts(PrayerSound.Adhan, reminderMinutes = 15))
        val maghrib = maghrib()
        val reminder = sink.alarms.first { it.prayer == Prayer.Maghrib && it.kind == AlarmKind.Reminder }

        ring(alarms, reminder, late = Duration.ofMinutes(17))

        assertEquals(maghrib, maghrib())
        assertEquals(emptyList<Pair<PrayerAlarm, Boolean>>(), announcer.notified)
    }

    @Test
    fun openingTheAppJustAfterAPrayerKeepsItsPendingAlertOnlyForHalfAnHour() = test { alarms ->
        val maghrib = maghrib()
        clock.now = maghrib.at + Duration.ofMinutes(2)
        alarms.schedule()
        assertEquals(maghrib, maghrib())
        assertEquals(2, sink.alarms.count { it.prayer == Prayer.Maghrib })

        clock.now = maghrib.at + Duration.ofMinutes(31)
        alarms.schedule()
        assertEquals(maghrib.date.plusDays(1), maghrib().date)
    }

    @Test
    fun anAlertTurnedOnJustAfterItsPrayerWaitsForTomorrow() = test {
        settings.settings.value = AlertSettings()
        clock.now = riyadhAt("2026-12-26T17:20")

        settings.settings.value = all(PrayerAlerts(PrayerSound.Adhan))

        assertEquals("2026-12-27", maghrib().date.toString())
    }

    private fun test(body: suspend TestScope.(PrayerAlarms) -> Unit) = runTest(UnconfinedTestDispatcher()) {
        val alarms = prayerAlarms(settings)
        alarms.start()
        body(alarms)
    }

    private fun TestScope.prayerAlarms(settings: AlertSettingsRepository) = PrayerAlarms(
        timetables = FakeTimetableRepository(places, calculation, iqama),
        places = places,
        settings = settings,
        adhkarSettings = FakeAdhkarSettingsRepository(AdhkarSettings(reminders = emptySet())),
        adhkar = FakeAdhkarProgressRepository(),
        sink = sink,
        ringer = ringer,
        announcer = announcer,
        downloads = downloads,
        arrivals = arrivals,
        phoneZone = { phoneZone },
        phoneStart = { phoneStart },
        clock = clock,
        scope = backgroundScope,
    )

    private suspend fun ring(alarms: PrayerAlarms, alarm: PrayerAlarm, late: Duration = Duration.ZERO) {
        clock.now = alarm.at + late
        sink.deliver(alarm)
        alarms.onAlarm(alarm)
    }

    private fun next(prayer: Prayer) = sink.alarms.filter { it.prayer == prayer && it.at > clock.now }.minBy { it.at }

    private fun maghrib() = sink.alarms.first { it.prayer == Prayer.Maghrib && it.kind == AlarmKind.Adhan }

    private fun all(alerts: PrayerAlerts) = AlertSettings(prayers = Prayer.entries.associateWith { alerts })

    private fun placeIn(city: City) = Place(city, city.coordinates, chosenByHand = true)

    private fun riyadhAt(time: String) = LocalDateTime.parse(time).atZone(Cities.Riyadh.zone).toInstant()
}
