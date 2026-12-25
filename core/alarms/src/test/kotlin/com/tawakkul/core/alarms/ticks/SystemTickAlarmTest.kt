package com.tawakkul.core.alarms.ticks

import android.app.AlarmManager
import android.app.Application
import androidx.core.content.getSystemService
import androidx.test.core.app.ApplicationProvider
import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 35])
class SystemTickAlarmTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val manager = shadowOf(checkNotNull(app.getSystemService<AlarmManager>()))
    private val alarm = SystemTickAlarm(app)
    private val minute = Instant.parse("2026-12-26T13:01:00Z")

    @Test
    fun aMinuteNeverWakesThePhoneAndHasALaterCheck() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)

        alarm.set(Tick.Exact(minute))
        alarm.set(Tick.Exact(minute))

        val check = minute + Duration.ofMinutes(15)
        assertEquals(listOf(minute, check).map { it.toEpochMilli() }, times())
        assertEquals(setOf(AlarmManager.RTC), manager.scheduledAlarms.map { it.getType() }.toSet())
    }

    @Test
    fun aLateTickReplacesTheMinuteAndNothingIsLeftAfterwards() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        alarm.set(Tick.Exact(minute))

        alarm.set(Tick.Late(minute + Duration.ofHours(1)))
        assertEquals(listOf((minute + Duration.ofHours(1)).toEpochMilli()), times())

        alarm.set(null)
        assertEquals(emptyList<Long>(), times())
    }

    @Test
    fun aLateTickHasAShortWindow() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)

        alarm.set(Tick.Late(minute + Duration.ofHours(4)))

        assertEquals(Duration.ofMinutes(10).toMillis(), manager.scheduledAlarms.single().windowLengthMs)
    }

    private fun times() = manager.scheduledAlarms.map { it.triggerAtMs }.sorted()
}
