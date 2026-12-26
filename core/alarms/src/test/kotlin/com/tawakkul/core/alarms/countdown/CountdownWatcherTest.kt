package com.tawakkul.core.alarms.countdown

import com.tawakkul.core.alarms.health.PhoneState
import com.tawakkul.core.data.PrayerTimes
import com.tawakkul.core.data.PrayerTimesRepository
import com.tawakkul.core.model.AlertSettings
import com.tawakkul.core.model.Countdown
import com.tawakkul.core.prayertimes.Calculation
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.prayertimes.PrayerCalendar
import com.tawakkul.core.testing.Cities
import com.tawakkul.core.testing.FakeAlarmSink
import com.tawakkul.core.testing.FakeAlertSettingsRepository
import com.tawakkul.core.testing.FakeCountdownDisplay
import com.tawakkul.core.testing.FakePhoneChecks
import com.tawakkul.core.testing.FakePlaceRepository
import com.tawakkul.core.testing.FakePrayerTimesRepository
import com.tawakkul.core.testing.SettableClock
import com.tawakkul.core.testing.alertHealth
import java.time.Duration
import java.time.LocalDateTime
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CountdownWatcherTest {
    private val riyadh = Place(Cities.Riyadh, Cities.Riyadh.coordinates, chosenByHand = true)
    private val settings = FakeAlertSettingsRepository(AlertSettings(countdown = Countdown(isOn = true)))
    private val places = FakePlaceRepository(riyadh)
    private val prayerTimes = FakePrayerTimesRepository(times("16:00"))
    private val sink = FakeAlarmSink()
    private val display = FakeCountdownDisplay()
    private val clock = SettableClock(riyadhAt("16:00"))
    private val phone = FakePhoneChecks()
    private val health = alertHealth(settings, places, checks = phone)
    private val watcher = CountdownWatcher(settings, places, health, prayerTimes, sink, display, clock)

    @Test
    fun itCountsDownToTheNextPrayer() = runTest {
        watcher.onMinute()

        assertEquals(times("16:00") to Duration.ofMinutes(72), display.shown)
    }

    @Test
    fun withoutExactAlarmsItLeavesTheCountdownOut() = runTest {
        sink.exactAllowed.value = false

        watcher.onMinute()

        assertEquals(times("16:00") to null, display.shown)
    }

    @Test
    fun swipedAwayItStaysAwayUntilTheNextPrayer() = runTest {
        watcher.onMinute()
        display.hide()
        watcher.onDismissed()

        at("17:00")
        assertNull(display.shown)

        at("17:12")
        assertEquals(times("17:12"), display.shown?.first)
    }

    @Test
    fun turningItOffOrLosingTheCityTakesItAway() = runTest(UnconfinedTestDispatcher()) {
        backgroundScope.launch { watcher.isWatching.collect {} }
        assertTrue(watcher.isWatching.first())
        watcher.onMinute()

        settings.update { it.copy(countdown = Countdown(isOn = false)) }
        assertNull(display.shown)
        assertFalse(watcher.isWatching.first())

        settings.update { it.copy(countdown = Countdown(isOn = true)) }
        watcher.onMinute()
        places.place.value = null
        assertNull(display.shown)
    }

    @Test
    fun turningItOffWhileTheTimesLoadLeavesNothingBehind() = runTest(UnconfinedTestDispatcher()) {
        val loading = CompletableDeferred<Unit>()
        val slow = object : PrayerTimesRepository {
            override val prayerTimes = flow {
                loading.await()
                emit(times("16:00"))
            }
        }
        val watcher = CountdownWatcher(settings, places, health, slow, sink, display, clock)
        backgroundScope.launch { watcher.isWatching.collect {} }
        backgroundScope.launch { watcher.onMinute() }

        settings.update { it.copy(countdown = Countdown(isOn = false)) }
        loading.complete(Unit)

        assertNull(display.shown)
    }

    @Test
    fun itStartsOnceNotificationsAreAllowed() = runTest(UnconfinedTestDispatcher()) {
        phone.phone = PhoneState(showsNotifications = false)
        val watching = mutableListOf<Boolean>()
        backgroundScope.launch { watcher.isWatching.collect(watching::add) }

        phone.phone = PhoneState()
        health.lookAgain()

        assertEquals(listOf(false, true), watching)
    }

    private suspend fun at(time: String) {
        clock.now = riyadhAt(time)
        prayerTimes.prayerTimes.value = times(time)
        watcher.onMinute()
    }

    private fun times(time: String): PrayerTimes.Ready {
        val at = riyadhAt(time)
        val shown = PrayerCalendar(riyadh, Calculation.forCountry("SA")).at(at)
        return PrayerTimes.Ready(
            place = riyadh,
            now = at.atZone(riyadh.zone).toLocalDateTime(),
            today = shown.today,
            next = shown.next,
            countdown = Duration.between(at, shown.next.time),
            iqama = null,
            khutbah = null,
        )
    }

    private fun riyadhAt(time: String) = LocalDateTime.parse("2026-12-26T$time").atZone(Cities.Riyadh.zone).toInstant()
}
