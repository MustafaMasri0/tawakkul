package com.tawakkul.core.alarms.silence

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
class SystemSilenceAlarmTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val manager = shadowOf(checkNotNull(app.getSystemService<AlarmManager>()))
    private val alarm = SystemSilenceAlarm(app)
    private val iqama = Instant.parse("2026-12-26T14:22:00Z")

    @Test
    fun theNextChangeReplacesTheOldOneAndHasALaterCheck() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)

        alarm.set(iqama)
        alarm.set(iqama + Duration.ofMinutes(20))

        assertEquals(listOf(20L, 21L).map { (iqama + Duration.ofMinutes(it)).toEpochMilli() }, times())
        assertEquals(setOf(AlarmManager.RTC_WAKEUP), manager.scheduledAlarms.map { it.getType() }.toSet())

        alarm.set(null)
        assertEquals(emptyList<Long>(), times())
    }

    @Test
    fun withoutExactAlarmsItIsStillSet() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)

        alarm.set(iqama)

        assertEquals(iqama.toEpochMilli(), times().first())
    }

    private fun times() = manager.scheduledAlarms.map { it.triggerAtMs }.sorted()
}
