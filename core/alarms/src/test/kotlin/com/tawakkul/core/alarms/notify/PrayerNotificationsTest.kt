package com.tawakkul.core.alarms.notify

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import androidx.core.content.getSystemService
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.alarms.AlarmKind
import com.tawakkul.core.alarms.PrayerAlarm
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.testing.Cities
import java.time.Duration
import java.time.LocalDateTime
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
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
        val notifications = PrayerNotifications(app)

        notifications.askToUpdateTimes(Cities.Riyadh)
        assertEquals("Update your prayer times?", shown().first)
        assertTrue(shown().second, "Riyadh" in shown().second)

        notifications.forgetUpdateQuestion()
        assertEquals(emptyList<Notification>(), posted())
    }

    private fun show(kind: AlarmKind, before: Duration = Duration.ZERO, withSound: Boolean = true) {
        val time = LocalDateTime.parse("2026-12-26T17:12").atZone(Cities.Riyadh.zone).toInstant()
        PrayerNotifications(app).show(PrayerAlarm(kind, Prayer.Maghrib, false, time - before, time), withSound)
    }

    private fun shown() = texts().single()

    private fun texts() = posted().map {
        it.extras.getCharSequence(Notification.EXTRA_TITLE).toString().replace('\u00A0', ' ') to
            it.extras.getCharSequence(Notification.EXTRA_TEXT).toString()
    }

    private fun posted(): List<Notification> = manager.activeNotifications.map { it.notification }
}
