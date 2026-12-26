package com.tawakkul.feature.calendar

import com.tawakkul.core.model.Prayer
import com.tawakkul.core.prayertimes.City
import com.tawakkul.core.prayertimes.IqamaTimes
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.testing.Cities
import com.tawakkul.core.testing.FakePlaceRepository
import com.tawakkul.core.testing.FakePrayerSettingsRepository
import com.tawakkul.core.testing.FakeTimetableRepository
import com.tawakkul.core.testing.MainDispatcherRule
import com.tawakkul.core.testing.SettableClock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CalendarViewModelTest {
    @get:Rule
    val main = MainDispatcherRule(StandardTestDispatcher())

    private val places = FakePlaceRepository(Place(Cities.Riyadh, Cities.Riyadh.coordinates, chosenByHand = true))
    private val settings = FakePrayerSettingsRepository()
    private val clock = SettableClock(Instant.parse("2026-12-19T22:00:00Z"))
    private val viewModel by lazy {
        CalendarViewModel(
            FakeTimetableRepository(places, settings, published),
            clock,
        )
    }

    @Test
    fun opensOnTodayInTheCity() = watching {
        assertEquals(date("2026-12-20"), ready().today)
        assertEquals(date("2026-12-20"), ready().selected.date)
        assertMonth("2026-12-01", "2026-12-31")
        assertEquals(11, hijriDay("2026-12-20"))
    }

    @Test
    fun theHijriMonthCrossesGregorianMonths() = watching {
        viewModel.onChooseSystem(CalendarSystem.Hijri)

        assertMonth("2026-12-10", "2027-01-08")
        assertEquals(1, hijriDay("2026-12-10"))
        assertEquals(30, hijriDay("2027-01-08"))
        assertEquals(date("2026-12-20"), ready().selected.date)
    }

    @Test
    fun theHijriAdjustmentMovesTheMonth() = watching {
        settings.update { it.moveHijri(-1) }
        assertEquals(10, hijriDay("2026-12-20", ready()))

        viewModel.onChooseSystem(CalendarSystem.Hijri)

        assertMonth("2026-12-11", "2027-01-09")
    }

    @Test
    fun anotherMonthOpensOnItsFirstDayAndThisOneOnToday() = watching {
        assertMonth("2026-12-01", "2026-12-31")
        viewModel.onNextMonth()
        assertMonth("2027-01-01", "2027-01-31")
        assertEquals(date("2027-01-01"), ready().selected.date)

        viewModel.onPreviousMonth()
        assertEquals(date("2026-12-20"), ready().selected.date)

        viewModel.onPreviousMonth()
        assertMonth("2026-11-01", "2026-11-30")
    }

    @Test
    fun everyHijriMonthOfTwoYearsFollowsTheOneBefore() = watching {
        viewModel.onChooseSystem(CalendarSystem.Hijri)
        var before = ready().month

        repeat(24) {
            viewModel.onNextMonth()
            val month = ready().month
            assertEquals(before.last.plusDays(1), month.first)
            assertEquals((1..month.days.size).toList(), month.days.map { it.hijriDay })
            before = month
        }
    }

    @Test
    fun aTappedDayShowsItsOwnTimes() = watching {
        val today = ready().selected
        viewModel.onChooseDay(date("2026-12-01"))
        val chosen = ready().selected

        assertEquals(date("2026-12-01"), chosen.date)
        assertEquals(-11, Duration.between(today.adhan[Prayer.Fajr], chosen.adhan[Prayer.Fajr]).toMinutes())
        Prayer.entries.forEach {
            val after = Duration.between(chosen.adhan[it], chosen.iqama?.get(it)).toMinutes()
            assertEquals("$it", if (it == Prayer.Maghrib) 10 else 20, after)
        }
    }

    @Test
    fun aFridayShowsTheKhutbahAndAPlaceWithoutIqamaNone() = watching {
        moveTo(Cities.Dubai)
        assertNull(ready().selected.khutbah)

        viewModel.onChooseDay(date("2026-12-25"))
        assertEquals(LocalTime.of(12, 45), ready().selected.khutbah)
        assertNull(ready().selected.iqama)
    }

    @Test
    fun todayMovesOnAtMidnightWhileTheMonthIsOpen() = watching {
        assertEquals(date("2026-12-20"), ready().today)

        pass(untilMidnight.minusMillis(1))
        assertEquals(date("2026-12-20"), ready().today)

        pass(Duration.ofMillis(3))
        assertEquals(date("2026-12-21"), ready().today)
        assertEquals(date("2026-12-21"), ready().selected.date)
    }

    @Test
    fun goingBackToTodayFollowsTodayPastMidnight() = watching {
        viewModel.onChooseDay(date("2026-12-05"))
        ready()
        viewModel.onChooseDay(date("2026-12-20"))
        ready()

        pass(untilMidnight.plusSeconds(1))

        assertEquals(date("2026-12-21"), ready().today)
        assertEquals(date("2026-12-21"), ready().selected.date)
    }

    @Test
    fun anotherTappedDayStaysPastMidnight() = watching {
        viewModel.onChooseDay(date("2026-12-05"))
        ready()

        pass(untilMidnight.plusSeconds(1))

        assertEquals(date("2026-12-21"), ready().today)
        assertEquals(date("2026-12-05"), ready().selected.date)
    }

    @Test
    fun comingBackTomorrowAfterLookingAheadOpensOnTomorrow() = runTest(main.dispatcher) {
        val evening = backgroundScope.launch { viewModel.uiState.collect {} }
        ready()
        viewModel.onNextMonth()
        ready()
        viewModel.onPreviousMonth()
        assertEquals(date("2026-12-20"), ready().selected.date)
        evening.cancel()
        clock.advance(Duration.ofHours(24))
        advanceTimeBy(Duration.ofHours(24).toMillis())

        backgroundScope.launch { viewModel.uiState.collect {} }

        assertEquals(date("2026-12-21"), ready().today)
        assertEquals(date("2026-12-21"), ready().selected.date)
    }

    private fun watching(test: suspend TestScope.() -> Unit) = runTest(main.dispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        test()
    }

    private suspend fun moveTo(city: City) = places.choose(city)

    private fun TestScope.pass(time: Duration) {
        val end = clock.now + time
        while (clock.now < end) {
            val step = minOf(Duration.ofSeconds(1), Duration.between(clock.now, end))
            clock.advance(step)
            advanceTimeBy(step.toMillis())
        }
        runCurrent()
    }

    private fun TestScope.ready(): CalendarUiState.Ready {
        runCurrent()
        return viewModel.uiState.value as CalendarUiState.Ready
    }

    private fun TestScope.assertMonth(first: String, last: String) {
        assertEquals(date(first)..date(last), ready().month.run { this.first..this.last })
    }

    private fun TestScope.hijriDay(date: String, state: CalendarUiState.Ready = ready()) =
        state.month.days.single { it.date == date(date) }.hijriDay

    private fun date(date: String) = LocalDate.parse(date)

    private companion object {
        val untilMidnight: Duration = Duration.between(
            Instant.parse("2026-12-19T22:00:00Z"),
            Instant.parse("2026-12-20T21:00:00Z"),
        )
        val published = IqamaTimes.parse(
            """{"updated": "2026-12-25", "countries": [
                {"country": "AE", "khutbah": "12:45", "source": "https://example.com"},
                {"country": "SA", "source": "https://example.com",
                    "iqama": {"fajr": 20, "dhuhr": 20, "asr": 20, "maghrib": 10, "isha": 20}}]}""",
        )
    }
}
