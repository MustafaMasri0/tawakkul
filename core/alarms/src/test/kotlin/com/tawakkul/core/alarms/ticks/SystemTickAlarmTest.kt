package com.tawakkul.core.alarms.ticks

import android.app.AlarmManager
import android.app.Application
import androidx.core.content.getSystemService
import androidx.test.core.app.ApplicationProvider
import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 28, 30, 35])
class SystemTickAlarmTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val manager = shadowOf(checkNotNull(app.getSystemService<AlarmManager>()))
    private val alarm = SystemTickAlarm(app)
    private val minute = Instant.parse("2026-12-26T13:01:00Z")
    private val prayer = minute + Duration.ofHours(4)

    @Test
    fun aMinuteNeverWakesThePhoneAndIsCheckedLater() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)

        alarm.set(Tick.Exact(minute, prayer))
        alarm.set(Tick.Exact(minute, prayer))

        val check = minute + Duration.ofMinutes(15)
        assertEquals(listOf(minute, check).map { it.toEpochMilli() }, times())
        assertEquals(setOf(AlarmManager.RTC), manager.scheduledAlarms.map { it.getType() }.toSet())
    }

    @Test
    fun aLateTickReplacesTheMinuteAndNothingIsLeftAfterwards() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        alarm.set(Tick.Exact(minute, prayer))

        alarm.set(Tick.Late(prayer))
        assertEquals(setOf(prayer.toEpochMilli()), times().toSet())

        alarm.set(null)
        assertEquals(emptyList<Long>(), times())
    }

    @Test
    fun aLateTickHasAShortWindow() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)

        alarm.set(Tick.Late(prayer))

        val window = manager.scheduledAlarms.single { !it.isAllowWhileIdle }.windowLengthMs
        assertEquals(Duration.ofMinutes(10).toMillis(), window)
    }

    @Test
    fun aPrayerComesInOnBatterySaver() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        val soon = minute + Duration.ofMinutes(5)

        alarm.set(Tick.Exact(minute, soon))
        assertTrue(soon.toEpochMilli() in timesThroughBatterySaver())

        alarm.set(Tick.Late(prayer))
        assertEquals(listOf(prayer.toEpochMilli()), timesThroughBatterySaver())
    }

    private fun timesThroughBatterySaver() = manager.scheduledAlarms.filter {
        it.isAllowWhileIdle
    }.map { it.triggerAtMs }

    private fun times() = manager.scheduledAlarms.map { it.triggerAtMs }.sorted()
}
