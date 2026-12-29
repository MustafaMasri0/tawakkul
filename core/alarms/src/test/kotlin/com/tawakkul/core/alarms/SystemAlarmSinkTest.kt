package com.tawakkul.core.alarms

import android.app.AlarmManager
import android.app.Application
import androidx.core.content.getSystemService
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.model.AdhkarReminder
import com.tawakkul.core.model.Prayer
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 35])
class SystemAlarmSinkTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val manager = checkNotNull(app.getSystemService<AlarmManager>())
    private val sink = SystemAlarmSink(app)
    private val maghrib = alarm(AlarmKind.Adhan, Prayer.Maghrib, Instant.parse("2026-12-26T14:12:00Z"))

    @Test
    fun setsExactAlarmsThatWakeThePhone() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)

        sink.replaceAll(listOf(maghrib))

        val set = shadowOf(manager).scheduledAlarms.single()
        assertEquals(maghrib.at.toEpochMilli(), set.triggerAtMs)
        assertEquals(AlarmManager.RTC_WAKEUP, set.getType())
        assertEquals(0L, set.windowLengthMs)
        assertEquals(true, set.isAllowWhileIdle)
        assertEquals(maghrib, set.alarm())
    }

    @Test
    @Config(sdk = [35])
    fun withoutPermissionItStillSetsThem() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)

        sink.replaceAll(listOf(maghrib))

        assertEquals(maghrib.at.toEpochMilli(), shadowOf(manager).scheduledAlarms.single().triggerAtMs)
    }

    @Test
    fun eachPrayerHasOneAlarmOfAKind() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        val reminder = alarm(AlarmKind.Reminder, Prayer.Maghrib, maghrib.at - Duration.ofMinutes(15))
        sink.replaceAll(listOf(reminder, maghrib))
        assertEquals(2, shadowOf(manager).scheduledAlarms.size)

        val tomorrow = alarm(AlarmKind.Adhan, Prayer.Maghrib, maghrib.at + Duration.ofDays(1))
        sink.replaceAll(listOf(tomorrow))

        val set = shadowOf(manager).scheduledAlarms.single()
        assertEquals(tomorrow, set.alarm())
    }

    @Test
    fun anAlarmStillDueIsLeftAloneAndNeverMadeAgain() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        val tomorrow = alarm(AlarmKind.Adhan, Prayer.Maghrib, maghrib.at + Duration.ofDays(1))
        sink.replaceAll(listOf(maghrib))

        sink.replaceAll(listOf(tomorrow), stillDue = listOf(maghrib))
        assertEquals(listOf(maghrib, tomorrow), shadowOf(manager).scheduledAlarms.map { it.alarm() })

        sink.replaceAll(emptyList())
        sink.replaceAll(listOf(tomorrow), stillDue = listOf(maghrib))
        assertEquals(listOf(tomorrow), shadowOf(manager).scheduledAlarms.map { it.alarm() })
    }

    @Test
    fun anAdhkarAlarmKeepsWhatItRemindsOf() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        val evening = alarm(AlarmKind.Adhkar, Prayer.Asr, maghrib.at - Duration.ofHours(2))
            .copy(reminders = setOf(AdhkarReminder.Evening, AdhkarReminder.AfterDhuhr))

        sink.replaceAll(listOf(evening, maghrib))
        assertEquals(listOf(evening, maghrib), shadowOf(manager).scheduledAlarms.map { it.alarm() })

        sink.replaceAll(listOf(maghrib))
        assertEquals(listOf(maghrib), shadowOf(manager).scheduledAlarms.map { it.alarm() })
    }

    @Suppress("DEPRECATION")
    private fun ShadowAlarmManager.ScheduledAlarm.alarm() = shadowOf(operation).savedIntent.alarm()

    private fun alarm(kind: AlarmKind, prayer: Prayer, at: Instant) =
        PrayerAlarm(kind, prayer, LocalDate.ofInstant(at, ZoneOffset.UTC), at, at)
}
