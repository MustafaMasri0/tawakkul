package com.tawakkul.core.alarms.notify

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.getSystemService
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.alarms.AdhkarNotice
import com.tawakkul.core.alarms.AlarmKind
import com.tawakkul.core.alarms.PrayerAlarm
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.testing.Cities
import com.tawakkul.core.testing.SettableClock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
class PrayerNotificationsTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val manager = checkNotNull(app.getSystemService<NotificationManager>())
    private val usualZone = TimeZone.getDefault()

    @Before
    fun beInRiyadhWithNotificationsAllowed() {
        TimeZone.setDefault(TimeZone.getTimeZone(Cities.Riyadh.zone))
        ShadowSettings.set24HourTimeFormat(true)
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    @After
    fun returnToTheUsualZone() = TimeZone.setDefault(usualZone)

    @Test
    fun eachAlertSaysWhatItIsAndWhen() {
        show(AlarmKind.Reminder, before = Duration.ofMinutes(15))
        assertEquals("Maghrib in 15 min" to "Adhan at 17:12", shown())

        show(AlarmKind.Adhan)
        assertEquals("Maghrib" to "It's time to pray · 17:12", shown())

        show(AlarmKind.Iqama)
        assertTrue(texts().contains("Maghrib iqama" to "The congregation stands at 17:12"))
    }

    @Test
    @Config(qualifiers = "ar")
    fun theyAreWrittenInArabic() {
        show(AlarmKind.Reminder, before = Duration.ofMinutes(15))

        assertTrue(shown().first, "١٥" in shown().first)
        assertTrue(shown().second, "١٧:١٢" in shown().second)
    }

    @Test
    fun aQuietAlertUsesAChannelWithoutSound() {
        show(AlarmKind.Adhan, withSound = false)
        val quiet = manager.getNotificationChannel(posted().single().channelId)
        assertNull(quiet.sound)
        assertEquals(NotificationManager.IMPORTANCE_LOW, quiet.importance)

        show(AlarmKind.Adhan, withSound = true)
        val loud = manager.getNotificationChannel(posted().single().channelId)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, loud.importance)
        assertTrue(loud.sound != null)
    }

    @Test
    fun theUpdateQuestionNamesTheCityAndGoesAway() {
        val notifications = PrayerNotifications(app, SettableClock(Instant.EPOCH))

        notifications.askToUpdateTimes(Cities.Riyadh)
        assertEquals("Update your prayer times?", shown().first)
        assertTrue(shown().second, "Riyadh" in shown().second)

        notifications.forgetUpdateQuestion()
        assertEquals(emptyList<Notification>(), posted())
    }

    @Test
    fun aLateReminderCountsFromNow() {
        show(AlarmKind.Reminder, before = Duration.ofMinutes(15), late = Duration.ofSeconds(1))
        assertEquals("Maghrib in 15 min", shown().first)

        show(AlarmKind.Reminder, before = Duration.ofMinutes(15), late = Duration.ofMinutes(9))
        assertEquals("Maghrib in 6 min", shown().first)
    }

    @Test
    fun aTapOpensTheAppTheWayItsIconDoes() {
        val main = ComponentName(app, "com.tawakkul.MainActivity")
        val launcher = IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        shadowOf(app.packageManager).addActivityIfNotPresent(main)
        shadowOf(app.packageManager).addIntentFilterForActivity(main, launcher)
        val icon = checkNotNull(app.packageManager.getLaunchIntentForPackage(app.packageName))

        show(AlarmKind.Adhan)
        PrayerNotifications(app, SettableClock(Instant.EPOCH)).askToUpdateTimes(Cities.Riyadh)

        val taps = posted().map { shadowOf(it.contentIntent).savedIntent }
        assertTrue("$taps", taps.all { it.filterEquals(icon) })
        assertEquals(1, taps.count { it.hasExtra(EXTRA_OPEN_READER) })
        assertEquals(1, taps.count { it.hasExtra(EXTRA_OPEN_PRAYER_TIMES) })
    }

    @Test
    fun anAdhkarReminderNamesItsSet() {
        remind(listOf(AdhkarSet.AfterPrayer, AdhkarSet.Evening), Prayer.Asr)
        assertEquals("Evening adhkar" to "After-prayer and evening adhkar", shown())

        remind(listOf(AdhkarSet.Evening), Prayer.Asr)
        assertEquals("Evening adhkar" to "After Asr", shown())

        remind(listOf(AdhkarSet.AfterPrayer), Prayer.Dhuhr)
        assertEquals("Adhkar after prayer" to "After Dhuhr", shown())

        remind(listOf(AdhkarSet.Sleep), Prayer.Isha, AlarmKind.Sleep)
        assertEquals("Before you sleep", shown().second)

        remind(listOf(AdhkarSet.Evening), Prayer.Maghrib, AlarmKind.EveningUnfinished)
        assertEquals("Evening adhkar are still open" to "Their time lasts until Maghrib at 17:12", shown())
    }

    @Test
    @Config(qualifiers = "ar")
    fun adhkarRemindersAreWrittenInArabic() {
        remind(listOf(AdhkarSet.AfterPrayer, AdhkarSet.Evening), Prayer.Asr)
        assertEquals("أذكار المساء", shown().first)

        remind(listOf(AdhkarSet.Evening), Prayer.Maghrib, AlarmKind.EveningUnfinished)
        assertTrue(shown().second, "١٧:١٢" in shown().second)
    }

    @Test
    fun anAdhkarReminderIsAnOrdinaryNotificationThatOpensTheReader() {
        val main = ComponentName(app, "com.tawakkul.MainActivity")
        shadowOf(app.packageManager).addActivityIfNotPresent(main)
        shadowOf(app.packageManager).addIntentFilterForActivity(
            main,
            IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) },
        )

        remind(listOf(AdhkarSet.AfterPrayer, AdhkarSet.Evening), Prayer.Asr)

        val channel = manager.getNotificationChannel(posted().single().channelId)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, channel.importance)
        assertFalse(channel.canBypassDnd())
        val tap = shadowOf(posted().single().contentIntent).savedIntent
        assertTrue(tap.hasExtra(EXTRA_OPEN_READER))
        assertEquals(listOf("AfterPrayer", "Evening"), tap.getStringArrayExtra(EXTRA_OFFERED_ADHKAR)?.toList())
    }

    private fun remind(sets: List<AdhkarSet>, prayer: Prayer, kind: AlarmKind = AlarmKind.Adhkar) {
        val time = LocalDateTime.parse("2026-12-26T17:12").atZone(Cities.Riyadh.zone).toInstant()
        val alarm = PrayerAlarm(kind, prayer, LocalDate.parse("2026-12-26"), time, time)
        PrayerNotifications(app, SettableClock(time)).remind(AdhkarNotice(alarm, sets), withSound = true)
    }

    private fun show(
        kind: AlarmKind,
        before: Duration = Duration.ZERO,
        late: Duration = Duration.ZERO,
        withSound: Boolean = true,
    ) {
        val time = LocalDateTime.parse("2026-12-26T17:12").atZone(Cities.Riyadh.zone).toInstant()
        val alarm = PrayerAlarm(kind, Prayer.Maghrib, LocalDate.parse("2026-12-26"), time - before, time)
        PrayerNotifications(app, SettableClock(alarm.at + late)).show(alarm, withSound)
    }

    private fun shown() = texts().single()

    private fun texts() = posted().map {
        it.extras.getCharSequence(Notification.EXTRA_TITLE).toString().replace('\u00A0', ' ') to
            it.extras.getCharSequence(Notification.EXTRA_TEXT).toString()
    }

    private fun posted(): List<Notification> = manager.activeNotifications.map { it.notification }
}
