package com.tawakkul.core.data

import android.database.sqlite.SQLiteFullException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.database.UserDatabase
import com.tawakkul.core.database.dao.AdhkarProgressDao
import com.tawakkul.core.model.AdhkarReminder
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.BookText
import com.tawakkul.core.model.Dhikr
import com.tawakkul.core.model.DhikrCount
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.SetDhikr
import com.tawakkul.core.model.SetProgress
import com.tawakkul.core.prayertimes.IqamaTimes
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.prayertimes.PrayerSettings
import com.tawakkul.core.prayertimes.Timetable
import com.tawakkul.core.testing.Cities
import com.tawakkul.core.testing.FakeAdhkarRepository
import com.tawakkul.core.testing.FakeAdhkarSettingsRepository
import com.tawakkul.core.testing.FakePlaceRepository
import com.tawakkul.core.testing.FakeTimetableRepository
import com.tawakkul.core.testing.SettableClock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OfflineAdhkarProgressRepositoryTest {
    private val settings = FakeAdhkarSettingsRepository()
    private val database = Room
        .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), UserDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    private val dao = database.adhkarProgressDao()
    private val monday = LocalDate.parse("2026-12-28")
    private val riyadh = Place(Cities.Riyadh, Cities.Riyadh.coordinates, chosenByHand = true)
    private val places = FakePlaceRepository(riyadh)
    private val clock = SettableClock(Instant.EPOCH, Cities.Riyadh.zone)

    private val once = dhikr(1, DhikrCount(1))
    private val thrice = dhikr(2, DhikrCount(3))
    private val tenOrOnce = dhikr(3, DhikrCount(full = 10, enough = 1))
    private val hundredADay = dhikr(4, DhikrCount(full = 2, isSharedForTheDay = true))
    private val afterFajr = dhikr(5, DhikrCount(1))

    private val repository = repository(dao)

    @After
    fun close() = database.close()

    @Test
    fun aSetIsFinishedWhenEveryDhikrIsSaid() = runTest {
        clock.now = adhan(Prayer.Fajr)
        repository.say(AdhkarSet.Morning, once)
        repeat(3) { repository.say(AdhkarSet.Morning, thrice) }
        repository.say(AdhkarSet.Morning, tenOrOnce)
        assertEquals(listOf(hundredADay), progress(AdhkarSet.Morning).missed.map(SetDhikr::dhikr))

        repeat(2) { repository.say(AdhkarSet.Morning, hundredADay) }

        assertTrue(progress(AdhkarSet.Morning).isFinished)
        assertFalse(progress(AdhkarSet.Evening).isFinished)
    }

    @Test
    fun theExactPlaceIsKeptUntilTheNextRound() = runTest {
        clock.now = adhan(Prayer.Fajr)
        repository.moveTo(AdhkarSet.Morning, thrice)
        repeat(2) { repository.say(AdhkarSet.Morning, thrice) }

        clock.now = adhan(Prayer.Fajr, monday.plusDays(1)).minusSeconds(1)
        assertEquals(thrice.id to 2, progress(AdhkarSet.Morning).run { place to said[thrice.id] })

        clock.now = adhan(Prayer.Fajr, monday.plusDays(1))
        assertEquals(null to null, progress(AdhkarSet.Morning).run { place to said[thrice.id] })
    }

    @Test
    fun oldRoundsAreForgottenRatherThanKeptAsAHistory() = runTest {
        clock.now = adhan(Prayer.Fajr)
        repository.say(AdhkarSet.Morning, once)
        repository.markDone(AdhkarSet.Morning, true)

        clock.now = adhan(Prayer.Fajr, monday.plusDays(1))
        repository.say(AdhkarSet.Morning, thrice)

        assertEquals(listOf(thrice.id to 1), dao.observeSaid().first().map { it.dhikr to it.times })
        assertTrue(dao.observePlaces().first().isEmpty())
    }

    @Test
    fun aSetMarkedAsDoneCanBeUnmarked() = runTest {
        clock.now = adhan(Prayer.Fajr)
        repository.say(AdhkarSet.Morning, once)

        repository.markDone(AdhkarSet.Morning, true)
        assertTrue(progress(AdhkarSet.Morning).isFinished)

        repository.markDone(AdhkarSet.Morning, false)
        assertFalse(progress(AdhkarSet.Morning).isFinished)
        assertEquals(1, progress(AdhkarSet.Morning).said[once.id])
    }

    @Test
    fun aHundredTimesADayIsCountedOnceForMorningAndEvening() = runTest {
        clock.now = adhan(Prayer.Fajr)
        repository.say(AdhkarSet.Morning, hundredADay)
        clock.now = adhan(Prayer.Asr)
        repository.say(AdhkarSet.Evening, hundredADay)
        clock.now = adhan(Prayer.Isha)

        assertEquals(2, progress(AdhkarSet.Evening).said[hundredADay.id])
        assertEquals(2, progress(AdhkarSet.Morning).said[hundredADay.id])

        clock.now = adhan(Prayer.Fajr, monday.plusDays(1))
        assertNull(progress(AdhkarSet.Morning).said[hundredADay.id])
        clock.now = adhan(Prayer.Asr, monday.plusDays(1))
        assertNull(progress(AdhkarSet.Evening).said[hundredADay.id])
    }

    @Test
    fun aFinishedEveningKeepsItsStarUntilAsr() = runTest {
        clock.now = adhan(Prayer.Fajr)
        repeat(2) { repository.say(AdhkarSet.Morning, hundredADay) }
        clock.now = adhan(Prayer.Asr)
        repository.say(AdhkarSet.Evening, once)
        assertTrue(progress(AdhkarSet.Evening).isFinished)

        clock.now = adhan(Prayer.Fajr, monday.plusDays(1))
        repository.say(AdhkarSet.Morning, hundredADay)
        assertTrue(progress(AdhkarSet.Evening).isFinished)
        assertEquals(1, progress(AdhkarSet.Morning).said[hundredADay.id])

        clock.now = adhan(Prayer.Asr, monday.plusDays(1))
        assertFalse(progress(AdhkarSet.Evening).isStarted)
        assertEquals(1, progress(AdhkarSet.Evening).said[hundredADay.id])
    }

    @Test
    fun anEveningFinishedFromTheMorningSetKeepsItsStarAfterFajr() = runTest {
        clock.now = adhan(Prayer.Asr)
        repository.say(AdhkarSet.Evening, once)
        repeat(2) { repository.say(AdhkarSet.Morning, hundredADay) }

        clock.now = adhan(Prayer.Fajr, monday.plusDays(1))
        assertTrue(progress(AdhkarSet.Evening).isFinished)
    }

    @Test
    fun yesterdaysEveningCanBeFinishedAfterFajr() = runTest {
        clock.now = adhan(Prayer.Asr)
        repository.say(AdhkarSet.Evening, once)
        repository.say(AdhkarSet.Evening, hundredADay)

        clock.now = adhan(Prayer.Fajr, monday.plusDays(1))
        repository.say(AdhkarSet.Evening, hundredADay)

        assertTrue(progress(AdhkarSet.Evening).isFinished)
        assertNull(progress(AdhkarSet.Morning).said[hundredADay.id])
    }

    @Test
    fun sayingTheSharedDhikrInTheMorningDoesNotStartTheEvening() = runTest {
        clock.now = adhan(Prayer.Fajr)
        repeat(2) { repository.say(AdhkarSet.Morning, hundredADay) }
        clock.now = adhan(Prayer.Asr)

        assertFalse(progress(AdhkarSet.Evening).isStarted)
        assertEquals(2, progress(AdhkarSet.Evening).said[hundredADay.id])
    }

    @Test
    fun theAfterPrayerSetFollowsThePrayer() = runTest {
        clock.now = adhan(Prayer.Fajr)
        assertEquals(listOf(once, afterFajr), progress(AdhkarSet.AfterPrayer).dhikr.map(SetDhikr::dhikr))
        repository.say(AdhkarSet.AfterPrayer, once)

        clock.now = adhan(Prayer.Dhuhr)
        val dhuhr = progress(AdhkarSet.AfterPrayer)
        assertEquals(listOf(once), dhuhr.dhikr.map(SetDhikr::dhikr))
        assertFalse(dhuhr.isStarted)
    }

    @Test
    fun withoutACityTheAfterPrayerSetLastsThreeHoursAfterItWasTouched() = runTest {
        places.place.value = null
        clock.now = Instant.parse("2026-12-28T10:00:00Z")
        repository.say(AdhkarSet.AfterPrayer, once)
        assertTrue(progress(AdhkarSet.AfterPrayer).isFinished)

        clock.advance(Duration.ofHours(2))
        repository.moveTo(AdhkarSet.AfterPrayer, once)
        clock.advance(Duration.ofHours(2))
        assertTrue(progress(AdhkarSet.AfterPrayer).isFinished)

        clock.advance(Duration.ofMinutes(61))
        assertFalse(progress(AdhkarSet.AfterPrayer).isStarted)
    }

    @Test
    fun aFinishedOfferLeadsToTheNextOne() = runTest {
        clock.now = adhan(Prayer.Fajr).plus(Duration.ofMinutes(30))
        assertEquals(AdhkarSet.AfterPrayer, repository.daily.first().moment)

        repository.markDone(AdhkarSet.AfterPrayer, true)
        assertEquals(AdhkarSet.Morning, repository.daily.first().moment)

        repository.markDone(AdhkarSet.Morning, true)
        assertEquals(AdhkarSet.Morning, repository.daily.first().moment)
    }

    @Test
    fun theLastTouchOfASetIsKnownButNotFromTheSharedDhikr() = runTest {
        clock.now = adhan(Prayer.Asr).plusSeconds(60)
        repository.say(AdhkarSet.Evening, hundredADay)
        assertNull(progress(AdhkarSet.Evening).touchedAt)

        repository.say(AdhkarSet.Evening, once)
        assertEquals(clock.now, progress(AdhkarSet.Evening).touchedAt)
        assertNull(progress(AdhkarSet.Morning).touchedAt)
        assertEquals(adhan(Prayer.Asr), repository.daily.first().dailyTimes[AdhkarSet.Evening])
    }

    @Test
    fun anEarlyBedtimeReminderIsFollowedByTheOffers() = runTest {
        settings.update { it.copy(reminders = setOf(AdhkarReminder.Sleep), sleepTime = LocalTime.of(20, 0)) }
        clock.now = LocalDateTime.of(monday, LocalTime.of(20, 5)).atZone(Cities.Riyadh.zone).toInstant()

        assertEquals(listOf(AdhkarSet.Sleep), repository.daily.first().offers)

        settings.update { it.copy(reminders = emptySet()) }
        assertEquals(emptyList<AdhkarSet>(), repository.daily.first().offers)
    }

    @Test
    fun lastNightsSleepSetIsOverAtTonightsReminder() = runTest {
        settings.update { it.copy(reminders = setOf(AdhkarReminder.Sleep), sleepTime = LocalTime.of(16, 0)) }
        clock.now = LocalDateTime.of(monday, LocalTime.of(22, 0)).atZone(Cities.Riyadh.zone).toInstant()
        repository.markDone(AdhkarSet.Sleep, true)
        assertTrue(progress(AdhkarSet.Sleep).isFinished)

        clock.now = LocalDateTime.of(monday.plusDays(1), LocalTime.of(16, 0)).atZone(Cities.Riyadh.zone).toInstant()
        assertFalse(progress(AdhkarSet.Sleep).isFinished)
        repository.markDone(AdhkarSet.Sleep, true)
        assertTrue(progress(AdhkarSet.Sleep).isFinished)
    }

    @Test
    fun withoutACityASleepSetFinishedAfterMidnightIsOverByTheEvening() = runTest {
        places.place.value = null
        clock.now = LocalDateTime.of(monday, LocalTime.of(0, 20)).atZone(Cities.Riyadh.zone).toInstant()
        repository.markDone(AdhkarSet.Sleep, true)
        assertTrue(progress(AdhkarSet.Sleep).isFinished)

        clock.now = LocalDateTime.of(monday, LocalTime.of(22, 30)).atZone(Cities.Riyadh.zone).toInstant()
        assertFalse(progress(AdhkarSet.Sleep).isFinished)
    }

    @Test
    fun aSleepSetStartedEarlyKeepsItsPlaceAtBedtime() = runTest {
        listOf(riyadh, null).forEach { place ->
            places.place.value = place
            clock.now = LocalDateTime.of(monday, LocalTime.of(20, 30)).atZone(Cities.Riyadh.zone).toInstant()
            repository.say(AdhkarSet.Sleep, once)

            clock.now = LocalDateTime.of(monday, LocalTime.of(21, 1)).atZone(Cities.Riyadh.zone).toInstant()
            assertEquals(AdhkarSet.Sleep, repository.daily.first().unfinished(emptyMap())?.set)
        }
    }

    @Test
    fun aFullPhoneKeepsWhatWasSaidAndDoesNotFail() = runTest {
        clock.now = adhan(Prayer.Fajr)
        repository.say(AdhkarSet.Morning, once)
        val full = object : AdhkarProgressDao by dao {
            override suspend fun say(set: String, dhikr: Int, now: Long, round: LongRange) = throw SQLiteFullException()
        }

        repository(full).say(AdhkarSet.Morning, thrice)

        assertEquals(mapOf(once.id to 1), progress(AdhkarSet.Morning).said)
    }

    private suspend fun progress(set: AdhkarSet): SetProgress = repository.daily.first().sets.first { it.set == set }

    private fun repository(dao: AdhkarProgressDao) = OfflineAdhkarProgressRepository(
        adhkar = FakeAdhkarRepository(
            sets = mapOf(
                AdhkarSet.Sleep to listOf(once, thrice).map { SetDhikr(it) },
                AdhkarSet.Morning to listOf(once, thrice, tenOrOnce, hundredADay).map { SetDhikr(it) },
                AdhkarSet.Evening to listOf(once, hundredADay).map { SetDhikr(it) },
                AdhkarSet.AfterPrayer to listOf(SetDhikr(once), SetDhikr(afterFajr, setOf(Prayer.Fajr))),
            ),
        ),
        dao = dao,
        timetables = FakeTimetableRepository(places),
        settings = settings,
        clock = clock,
        dispatcher = Dispatchers.Unconfined,
    )

    private fun adhan(prayer: Prayer, date: LocalDate = monday): Instant =
        Timetable(riyadh, PrayerSettings(), IqamaTimes.None).day(date).adhan.getValue(prayer)

    private fun dhikr(id: Int, count: DhikrCount) =
        Dhikr(id, chapter = 27, parts = emptyList(), count = count, source = BookText("", ""))
}
