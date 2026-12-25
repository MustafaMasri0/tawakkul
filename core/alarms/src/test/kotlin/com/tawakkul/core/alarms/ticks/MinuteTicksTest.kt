package com.tawakkul.core.alarms.ticks

import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.testing.Cities
import com.tawakkul.core.testing.FakeAlarmSink
import com.tawakkul.core.testing.FakePlaceRepository
import com.tawakkul.core.testing.FakeTickAlarm
import com.tawakkul.core.testing.FakeTimetableRepository
import com.tawakkul.core.testing.SettableClock
import java.time.LocalDateTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MinuteTicksTest {
    private val places = FakePlaceRepository(Place(Cities.Riyadh, Cities.Riyadh.coordinates, chosenByHand = true))
    private val sink = FakeAlarmSink()
    private val alarm = FakeTickAlarm()
    private val clock = SettableClock(riyadhAt("2026-12-26T16:00:20"))
    private val maghrib = riyadhAt("2026-12-26T17:12")
    private val countdown = Watcher()
    private val widget = Watcher()

    @Test
    fun nothingTicksUntilSomeoneWatches() = test {
        assertNull(alarm.tick)

        widget.isWatching.value = true
        assertEquals(Tick.Exact(riyadhAt("2026-12-26T16:01"), maghrib), alarm.tick)
        assertEquals(listOf(0, 1), listOf(countdown.minutes, widget.minutes))

        widget.isWatching.value = false
        assertNull(alarm.tick)
    }

    @Test
    fun oneAlarmServesEveryWatcherAndSetsTheNext() = test { ticks ->
        countdown.isWatching.value = true
        widget.isWatching.value = true
        val before = countdown.minutes to widget.minutes

        clock.now = riyadhAt("2026-12-26T16:01")
        ticks.tick()

        assertEquals(before.first + 1 to before.second + 1, countdown.minutes to widget.minutes)
        assertEquals(Tick.Exact(riyadhAt("2026-12-26T16:02"), maghrib), alarm.tick)
    }

    @Test
    fun withoutExactAlarmsItTicksAtTheNextPrayerAndAtMidnight() = test { ticks ->
        widget.isWatching.value = true
        sink.exactAllowed.value = false
        assertEquals(Tick.Late(maghrib), alarm.tick)

        clock.now = riyadhAt("2026-12-26T22:00")
        ticks.tick()
        assertEquals(Tick.Late(riyadhAt("2026-12-27T00:00")), alarm.tick)
    }

    @Test
    fun aNewCityRedrawsAndNoCityStops() = test {
        widget.isWatching.value = true
        val drawn = widget.minutes

        places.choose(Cities.Dubai)
        assertEquals(drawn + 1, widget.minutes)

        places.place.value = null
        assertEquals(drawn + 2, widget.minutes)
        assertNull(alarm.tick)
    }

    private fun test(body: suspend TestScope.(MinuteTicks) -> Unit) = runTest(UnconfinedTestDispatcher()) {
        val ticks = MinuteTicks(
            watchers = linkedSetOf(countdown, widget),
            alarm = alarm,
            clock = clock,
            timetables = FakeTimetableRepository(places),
            sink = sink,
            scope = backgroundScope,
        )
        ticks.start()
        body(ticks)
    }

    private fun riyadhAt(time: String) = LocalDateTime.parse(time).atZone(Cities.Riyadh.zone).toInstant()

    private class Watcher : MinuteWatcher {
        override val isWatching = MutableStateFlow(false)
        var minutes = 0
            private set

        override suspend fun onMinute() {
            minutes++
        }
    }
}
