package com.tawakkul.core.alarms

import com.tawakkul.core.model.AdhkarReminder
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.prayertimes.AdhkarRounds
import com.tawakkul.core.prayertimes.City
import com.tawakkul.core.prayertimes.Coordinates
import com.tawakkul.core.prayertimes.IqamaTimes
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.prayertimes.PrayerSettings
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
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AdhkarAlarmsTest {
    private val london = place(
        City("London", "لندن", "GB", "", ZoneId.of("Europe/London"), Coordinates(51.51, -0.13)),
    )
    private val saudiIqama = IqamaTimes.parse(
        """{"updated": "2026-12-25", "countries": [{"country": "SA", "source": "https://example.com",
        "iqama": {"fajr": 25, "dhuhr": 20, "asr": 20, "maghrib": 10, "isha": 20}, "khutbah": "12:15"}]}""",
    )
    private val places = FakePlaceRepository(place(Cities.Riyadh))
    private val calculation = FakePrayerSettingsRepository()
    private var iqama = saudiIqama
    private val settings = FakeAdhkarSettingsRepository()
    private val progress = FakeAdhkarProgressRepository()
    private val sink = FakeAlarmSink()
    private val announcer = FakeAnnouncer()
    private val clock = SettableClock(at("2026-12-28T02:00"))
    private var phoneZone = Cities.Riyadh.zone

    @Test
    fun byDefaultOneComesAfterFajrAndOneAfterAsr() = test {
        assertEquals(
            mapOf(
                setOf(AdhkarReminder.Morning) to adhan(Prayer.Fajr) + minutes(35),
                setOf(AdhkarReminder.Evening) to adhan(Prayer.Asr) + minutes(30),
            ),
            sink.alarms.associate { it.reminders to it.at },
        )
    }

    @Test
    fun whereNoIqamaIsKnownTheyComeHalfAnHourAfterTheAdhan() {
        iqama = IqamaTimes.None
        test { assertEquals(adhan(Prayer.Asr) + minutes(30), at(AdhkarReminder.Evening)) }
    }

    @Test
    fun aLateMosqueMovesTheReminder() = test {
        calculation.update { it.withMosqueIqama(Prayer.Asr, 45) }

        assertEquals(adhan(Prayer.Asr) + minutes(55), at(AdhkarReminder.Evening))
    }

    @Test
    fun onFridayTheDhuhrReminderFollowsTheKhutbah() = test {
        clock.now = at("2027-01-01T02:00")
        choose(AdhkarReminder.AfterDhuhr)

        assertEquals(at("2027-01-01T12:55"), at(AdhkarReminder.AfterDhuhr))
    }

    @Test
    fun theUnfinishedEveningIsHalfAnHourBeforeMaghrib() = test {
        choose(AdhkarReminder.EveningUnfinished)

        val nudge = sink.alarms.single()
        assertEquals(AlarmKind.EveningUnfinished, nudge.kind)
        assertEquals(adhan(Prayer.Maghrib) - minutes(30), nudge.at)
        assertEquals(adhan(Prayer.Maghrib), nudge.prayerTime)
    }

    @Test
    fun noReminderComesWithinTenMinutesOfAnAdhan() = test {
        choose(AdhkarReminder.Sleep)
        val isha = adhan(Prayer.Isha)

        listOf(-9L to -10L, -3L to -10L, 3L to 10L, 9L to 10L, 10L to 10L).forEach { (chosen, moved) ->
            val time = (isha + minutes(chosen)).atZone(Cities.Riyadh.zone).toLocalTime()
            settings.update { it.copy(sleepTime = time) }
            assertEquals("$chosen", isha + minutes(moved), at(AdhkarReminder.Sleep))
        }
    }

    @Test
    fun remindersDueWithinAQuarterOfAnHourComeTogether() = test {
        choose(AdhkarReminder.AfterIsha, AdhkarReminder.Sleep)
        val afterIsha = adhan(Prayer.Isha) + minutes(30)
        settings.update { it.copy(sleepTime = (afterIsha + minutes(15)).atZone(Cities.Riyadh.zone).toLocalTime()) }

        val together = sink.alarms.single()
        assertEquals(setOf(AdhkarReminder.AfterIsha, AdhkarReminder.Sleep), together.reminders)
        assertEquals(afterIsha + minutes(15), together.at)

        settings.update { it.copy(sleepTime = it.sleepTime.plusMinutes(1)) }
        assertEquals(2, sink.alarms.size)
    }

    @Test
    fun theRemindersFollowTheSeasonsAllYear() {
        choose(*AdhkarReminder.entries.toTypedArray())
        val year = (0L until 365L).map { LocalDate.parse("2026-01-01").plusDays(it) }
        listOf(
            Timetable(place(Cities.Riyadh), PrayerSettings(), saudiIqama),
            Timetable(london, PrayerSettings(), IqamaTimes.None),
        ).forEach { timetable ->
            val alarms = adhkarAlarms(settings.settings.value, timetable, timetable.place.zone, year)
            val adhans = year.flatMap { timetable.day(it).adhan.values }
            val tooClose = alarms.filter { alarm ->
                adhans.any { Duration.between(it, alarm.at).abs() < minutes(10) }
            }

            assertEquals(emptyList<PrayerAlarm>(), tooClose)
            assertTrue(alarms.zipWithNext().all { (one, next) -> Duration.between(one.at, next.at) > minutes(15) })
            AdhkarReminder.AroundTheDay.forEach { reminder ->
                assertEquals(year.size, alarms.count { reminder in it.reminders })
            }
        }
    }

    @Test
    fun inRamadanTheLateIshaIsFollowed() {
        val timetable = Timetable(place(Cities.Riyadh), PrayerSettings(), saudiIqama)
        val ramadan = LocalDate.parse("2026-03-01")
        choose(AdhkarReminder.AfterIsha)

        val alarm = adhkarAlarms(settings.settings.value, timetable, phoneZone, listOf(ramadan)).single()

        assertEquals(timetable.standsAt(timetable.day(ramadan), Prayer.Isha) + minutes(10), alarm.at)
    }

    @Test
    fun theDayTheClocksChangeKeepsTheChosenTimeForSleep() = test {
        places.place.value = london
        phoneZone = london.zone
        choose(AdhkarReminder.Sleep)

        listOf("2026-03-28", "2026-03-29", "2026-10-24", "2026-10-25").forEach {
            clock.now = LocalDateTime.parse("${it}T13:00").atZone(london.zone).toInstant()
            settings.update { chosen -> chosen.copy(timesSleepOffered = chosen.timesSleepOffered + 1) }
            assertEquals(
                LocalDateTime.parse("${it}T22:30"),
                at(AdhkarReminder.Sleep).atZone(london.zone).toLocalDateTime(),
            )
        }
    }

    @Test
    fun onATravelDayTheNewCityDecides() = test {
        places.choose(Cities.Dubai)
        phoneZone = Cities.Dubai.zone

        val asr = Timetable(place(Cities.Dubai), PrayerSettings(), saudiIqama)
            .day(LocalDate.parse("2026-12-28")).adhan.getValue(Prayer.Asr)
        assertEquals(asr + minutes(30), at(AdhkarReminder.Evening))
    }

    @Test
    fun awayFromTheCityTheReminderIsQuiet() = test { alarms ->
        phoneZone = london.zone

        ring(alarms, AdhkarReminder.Evening)

        assertEquals(false, announcer.reminded.single().second)
    }

    @Test
    fun withoutACityOnlySleepCanCome() = test {
        places.place.value = null
        settings.update { it.copy(reminders = AdhkarReminder.entries.toSet()) }

        val sleep = sink.alarms.single()
        assertEquals(setOf(AdhkarReminder.Sleep), sleep.reminders)
        assertEquals(LocalTime.of(22, 30), sleep.at.atZone(phoneZone).toLocalTime())
    }

    @Test
    fun theReminderNamesItsSetsAndTheNextOneIsSet() = test { alarms ->
        ring(alarms, AdhkarReminder.Evening)

        val (notice, withSound) = announcer.reminded.single()
        assertEquals(listOf(AdhkarSet.AfterPrayer, AdhkarSet.Evening), notice.sets)
        assertTrue(withSound)
        assertEquals("2026-12-29", at(AdhkarReminder.Evening).atZone(Cities.Riyadh.zone).toLocalDate().toString())
    }

    @Test
    fun aFinishedSetIsNotRemindedOf() = test { alarms ->
        progress.markDone(AdhkarSet.AfterPrayer, true)
        ring(alarms, AdhkarReminder.Morning)
        assertEquals(listOf(AdhkarSet.Morning), announcer.reminded.single().first.sets)

        progress.markDone(AdhkarSet.Evening, true)
        ring(alarms, AdhkarReminder.Evening)
        assertEquals(1, announcer.reminded.size)
    }

    @Test
    fun aReminderTurnedOffMeanwhileStaysOff() = test { alarms ->
        val evening = alarm(AdhkarReminder.Evening)
        settings.update { it.copy(reminders = emptySet()) }

        clock.now = evening.at
        alarms.onAlarm(evening)

        assertEquals(emptyList<Any>(), announcer.reminded)
    }

    @Test
    fun theUnfinishedEveningIsNeverMentionedAfterMaghrib() = test { alarms ->
        choose(AdhkarReminder.EveningUnfinished)
        val nudge = sink.alarms.single()

        clock.now = nudge.prayerTime
        alarms.onAlarm(nudge)

        assertEquals(emptyList<Any>(), announcer.reminded)
    }

    @Test
    fun everyReminderFindsItsOfferInThePill() {
        val year = (0L until 365L).map { LocalDate.parse("2026-01-01").plusDays(it) }
        listOf(LocalTime.of(22, 30), LocalTime.of(21, 0), LocalTime.of(20, 25)).forEach { sleepTime ->
            val chosen = AdhkarSettings(reminders = AdhkarReminder.entries.toSet(), sleepTime = sleepTime)
            listOf(
                Timetable(place(Cities.Riyadh), PrayerSettings(), saudiIqama),
                Timetable(london, PrayerSettings(), IqamaTimes.None),
                null,
            ).forEach { timetable ->
                val zone = timetable?.place?.zone ?: london.zone
                val rounds = AdhkarRounds(timetable, zone, sleepTime)
                val lost = adhkarAlarms(chosen, timetable, zone, year).filter { alarm ->
                    val offers = rounds.offersOnceItStands(alarm.at)
                    alarm.reminders.none { it.set in offers }
                }
                assertEquals("$sleepTime ${timetable?.place}", emptyList<PrayerAlarm>(), lost)
            }
        }
    }

    @Test
    fun aNightsSleepSetNeverSilencesTheNextNightsReminder() {
        val year = (0L until 365L).map { LocalDate.parse("2026-01-01").plusDays(it) }
        val timetables = listOf(Timetable(london, PrayerSettings(), IqamaTimes.None), null)
        listOf(LocalTime.of(22, 30), LocalTime.of(21, 0)).forEach { sleepTime ->
            val chosen = AdhkarSettings(reminders = setOf(AdhkarReminder.Sleep), sleepTime = sleepTime)
            timetables.forEach { timetable ->
                val rounds = AdhkarRounds(timetable, london.zone, sleepTime)
                val silenced = adhkarAlarms(chosen, timetable, london.zone, year).zipWithNext { last, tonight ->
                    (0L..3L).any { last.at + Duration.ofHours(it) in rounds.round(AdhkarSet.Sleep, tonight.at) }
                }
                assertTrue("$sleepTime ${timetable?.place}", silenced.none { it })
            }
        }
    }

    @Test
    fun aTravellerWithOnlyAdhkarRemindersIsAskedToUpdateTheCity() = test { alarms ->
        phoneZone = london.zone
        alarms.onTimeZoneChanged()
        assertEquals(Cities.Riyadh, announcer.question)
    }

    private fun test(body: suspend TestScope.(PrayerAlarms) -> Unit) = runTest(UnconfinedTestDispatcher()) {
        val alarms = PrayerAlarms(
            timetables = FakeTimetableRepository(places, calculation, iqama),
            places = places,
            settings = FakeAlertSettingsRepository(),
            adhkarSettings = settings,
            adhkar = progress,
            sink = sink,
            ringer = FakeRinger(),
            announcer = announcer,
            downloads = FakeAdhanDownloads(),
            arrivals = FakeAlertArrivalsRepository(),
            phoneZone = { phoneZone },
            phoneStart = { Instant.EPOCH },
            clock = clock,
            scope = backgroundScope,
        )
        alarms.start()
        body(alarms)
    }

    private suspend fun ring(alarms: PrayerAlarms, reminder: AdhkarReminder) {
        val alarm = alarm(reminder)
        clock.now = alarm.at
        sink.deliver(alarm)
        alarms.onAlarm(alarm)
    }

    private fun choose(vararg reminders: AdhkarReminder) {
        settings.settings.value = AdhkarSettings(reminders = reminders.toSet())
    }

    private fun alarm(reminder: AdhkarReminder) = sink.alarms.single { reminder in it.reminders }

    private fun at(reminder: AdhkarReminder) = alarm(reminder).at

    private fun adhan(prayer: Prayer) = Timetable(place(Cities.Riyadh), PrayerSettings(), saudiIqama)
        .day(LocalDate.parse("2026-12-28")).adhan.getValue(prayer)

    private fun minutes(count: Long) = Duration.ofMinutes(count)

    private fun place(city: City) = Place(city, city.coordinates, chosenByHand = true)

    private fun at(time: String) = LocalDateTime.parse(time).atZone(Cities.Riyadh.zone).toInstant()
}
