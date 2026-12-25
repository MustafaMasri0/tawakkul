package com.tawakkul.core.data

import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.navigation.LiveState
import com.tawakkul.core.prayertimes.City
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.testing.Cities
import com.tawakkul.core.testing.FakePlaceRepository
import com.tawakkul.core.testing.FakePrayerSettingsRepository
import com.tawakkul.core.testing.SettableClock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OfflinePrayerTimesRepositoryTest {
    private val places = FakePlaceRepository()
    private val settings = FakePrayerSettingsRepository()
    private val clock = SettableClock(Instant.EPOCH)

    @Test
    fun saysThereIsNoPlaceUntilACityIsSet() = runTest {
        assertEquals(PrayerTimes.NoPlace, repository().prayerTimes.first())
        assertEquals(LiveState.SetPrayerTimes, PrayerLiveState(repository()).state.first())
    }

    @Test
    fun addsTheMinistrysIqamaInSaudiArabia() = runTest {
        val times = timesIn(Cities.Riyadh, "2026-12-23T08:00")
        val minutes = Prayer.entries.map { times.iqamaMinutes(it) }

        assertEquals(listOf(25L, 20L, 20L, 10L, 20L), minutes)
        assertNull(times.khutbah)
    }

    @Test
    fun guessesNoIqamaWhereNothingIsPublished() = runTest {
        assertNull(timesIn(Cities.Amman, "2026-12-23T08:00").iqama)
    }

    @Test
    fun fridayHasAKhutbahInsteadOfDhuhrsIqama() = runTest {
        val riyadh = timesIn(Cities.Riyadh, "2026-12-25T08:00")
        val dubai = timesIn(Cities.Dubai, "2026-12-25T08:00")

        assertTrue(riyadh.isFriday && riyadh.next.isJumuah)
        assertNull(riyadh.iqama?.get(Prayer.Dhuhr))
        assertNull(dubai.iqama)
        assertEquals(LocalTime.of(12, 45), dubai.khutbah)
        assertNull(timesIn(Cities.Dubai, "2026-12-24T08:00").khutbah)
    }

    @Test
    fun thePillCountsDownOnlyInTheLastHalfHour() = runTest {
        val maghrib = timesIn(Cities.Amman, "2026-12-23T16:00").next.time
        val pill = PrayerLiveState(repository()).state

        suspend fun countdown(before: Duration): Duration? {
            clock.now = maghrib - before
            return (pill.first() as LiveState.NextPrayer).countdown
        }

        assertNull(countdown(Duration.ofMinutes(31)))
        assertEquals(Duration.ofMinutes(30), countdown(Duration.ofMinutes(30)))
        assertEquals(Duration.ofMinutes(12), countdown(Duration.ofSeconds(11 * 60 + 5)))
        assertEquals(Duration.ofMinutes(2), countdown(Duration.ofSeconds(61)))
        assertEquals(Duration.ofSeconds(60), countdown(Duration.ofSeconds(60)))
        assertEquals(Duration.ofSeconds(1), countdown(Duration.ofMillis(10)))
    }

    @Test
    fun movesToTheNextPrayerByItself() = runTest {
        val maghrib = timesIn(Cities.Amman, "2026-12-23T16:00").next.time
        clock.now = maghrib.minusSeconds(2)
        val seen = mutableListOf<LiveState?>()
        backgroundScope.launch { PrayerLiveState(repository()).state.toList(seen) }
        runCurrent()

        repeat(2) {
            clock.advance(Duration.ofSeconds(1))
            advanceTimeBy(1_001)
        }

        assertEquals(
            listOf(Prayer.Maghrib, Prayer.Maghrib, Prayer.Isha),
            seen.map { (it as LiveState.NextPrayer).prayer },
        )
    }

    @Test
    fun aNewCityChangesTheTimesAtOnce() = runTest {
        timesIn(Cities.Amman, "2026-12-23T08:00")
        val seen = mutableListOf<PrayerTimes>()
        backgroundScope.launch { repository().prayerTimes.toList(seen) }
        runCurrent()

        places.choose(Cities.Dubai)
        runCurrent()

        assertEquals(listOf(Cities.Amman, Cities.Dubai), seen.map { (it as PrayerTimes.Ready).place.city })
    }

    @Test
    fun aChangedSettingShowsAtOnce() = runTest {
        timesIn(Cities.Amman, "2026-12-23T08:00")
        val seen = mutableListOf<PrayerTimes.Ready>()
        backgroundScope.launch { repository().prayerTimes.collect { seen += it as PrayerTimes.Ready } }
        runCurrent()

        settings.update { it.withMosqueIqama(Prayer.Asr, 12).moveHijri(1) }
        runCurrent()

        assertNull(seen.first().iqama)
        assertEquals(12L, seen.last().iqamaMinutes(Prayer.Asr))
        assertEquals(LocalDate.parse("2026-12-24"), seen.last().hijriDate)
    }

    private suspend fun TestScope.timesIn(city: City, time: String): PrayerTimes.Ready {
        places.place.value = Place(city, city.coordinates, chosenByHand = true)
        clock.now = LocalDateTime.parse(time).atZone(city.zone).toInstant()
        return repository().prayerTimes.first() as PrayerTimes.Ready
    }

    private fun PrayerTimes.Ready.iqamaMinutes(prayer: Prayer) =
        Duration.between(today.adhan.getValue(prayer), iqama?.get(prayer)).toMinutes()

    private fun TestScope.repository(): OfflinePrayerTimesRepository {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val iqama = IqamaFile(ApplicationProvider.getApplicationContext()) { error("No download here") }
        return OfflinePrayerTimesRepository(
            OfflineTimetableRepository(places, settings, iqama, dispatcher),
            clock,
            dispatcher,
        )
    }
}
