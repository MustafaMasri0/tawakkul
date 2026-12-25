package com.tawakkul.core.alarms.notify

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import androidx.core.content.getSystemService
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.data.PrayerTimes
import com.tawakkul.core.prayertimes.Calculation
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.prayertimes.PrayerCalendar
import com.tawakkul.core.testing.Cities
import com.tawakkul.core.testing.SettableClock
import java.time.Duration
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSettings

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CountdownNotificationTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val manager = checkNotNull(app.getSystemService<NotificationManager>())
    private val times = timesInRiyadh("2026-12-26T16:00")
    private val countdown =
        CountdownNotification(app, PrayerNotifications(app, SettableClock(times.next.time)))

    @Before
    fun allowNotifications() {
        ShadowSettings.set24HourTimeFormat(true)
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    @Test
    fun itSaysHowLongIsLeftAndMakesNoSound() {
        countdown.show(times, times.countdown)

        val shown = shown()
        assertEquals("Maghrib in 1 h 12 min", shown.title)
        assertEquals("Adhan at 17:12", shown.extras.getCharSequence(Notification.EXTRA_TEXT).toString())
        assertTrue(shown.flags and Notification.FLAG_ONGOING_EVENT != 0)
        assertFalse(shown.isCountingSeconds)
        assertTrue(
            manager.getNotificationChannel(shown.channelId).importance <= NotificationManager.IMPORTANCE_LOW,
        )
    }

    @Test
    fun theLastMinuteCountsSecondsByItself() {
        countdown.show(times, Duration.ofMinutes(1))

        assertEquals("Maghrib", shown().title)
        assertTrue(shown().isCountingSeconds)
        assertEquals(times.next.time.toEpochMilli(), shown().`when`)
    }

    @Test
    fun withoutACountdownItShowsTheTimeAndItCanBeHidden() {
        countdown.show(times, left = null)
        assertEquals("Maghrib", shown().title)
        assertFalse(shown().isCountingSeconds)

        countdown.hide()
        assertEquals(0, manager.activeNotifications.size)
    }

    private fun shown() = manager.activeNotifications.single().notification

    private val Notification.title get() = extras.getCharSequence(Notification.EXTRA_TITLE).toString().spaced()

    private fun String.spaced() = replace('\u00A0', ' ')

    private val Notification.isCountingSeconds get() = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER)

    private fun timesInRiyadh(time: String): PrayerTimes.Ready {
        val place = Place(Cities.Riyadh, Cities.Riyadh.coordinates, chosenByHand = true)
        val now = LocalDateTime.parse(time)
        val at = now.atZone(place.zone).toInstant()
        val shown = PrayerCalendar(place, Calculation.forCountry("SA")).at(at)
        return PrayerTimes.Ready(
            place = place,
            now = now,
            today = shown.today,
            next = shown.next,
            countdown = Duration.between(at, shown.next.time),
            iqama = null,
            khutbah = null,
        )
    }
}
