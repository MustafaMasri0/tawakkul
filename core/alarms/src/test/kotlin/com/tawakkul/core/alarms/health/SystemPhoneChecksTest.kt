package com.tawakkul.core.alarms.health

import android.app.ActivityManager
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.media.AudioManager
import androidx.core.content.getSystemService
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.alarms.notify.AlertChannel
import com.tawakkul.core.model.AdhkarReminder
import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.model.AlertSettings
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.PrayerAlerts
import com.tawakkul.core.model.PrayerSound
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowBuild

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 35])
class SystemPhoneChecksTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val notifications = checkNotNull(app.getSystemService<NotificationManager>())
    private val checks = SystemPhoneChecks(app)
    private val adhan = AlertSettings(prayers = mapOf(Prayer.Fajr to PrayerAlerts(PrayerSound.Adhan)))

    @Test
    fun turningTheAppsNotificationsOffIsSeen() {
        shadowOf(notifications).setNotificationsEnabled(true)
        assertTrue(check(adhan).showsNotifications)

        shadowOf(notifications).setNotificationsEnabled(false)
        assertFalse(check(adhan).showsNotifications)
    }

    @Test
    fun turningOneKindOffMattersOnlyIfAnAlertUsesIt() {
        turnOff(AlertChannel.Silent)
        assertEquals(PhoneState(), check(adhan).copy(alarmVolumeIsOff = false, pausesUnusedApps = false))

        val silent = AlertSettings(prayers = adhan.prayers + (Prayer.Asr to PrayerAlerts(PrayerSound.Silent)))
        val phone = check(silent)
        assertTrue(phone.showsNotifications)
        assertTrue(phone.hidesSomeNotifications)
        assertEquals(setOf(Prayer.Asr), phone.hiddenPrayers)
    }

    @Test
    fun turningOnlyRemindersOffKeepsTheAdhan() {
        turnOff(AlertChannel.Reminders)
        val both = PrayerAlerts(PrayerSound.Adhan, reminderMinutes = 15)

        val phone = check(AlertSettings(prayers = mapOf(Prayer.Fajr to both)))

        assertTrue(phone.showsNotifications)
        assertTrue(phone.hidesSomeNotifications)
        assertEquals(emptySet<Prayer>(), phone.hiddenPrayers)
    }

    @Test
    fun aMutedAlarmVolumeIsSeen() {
        val audio = checkNotNull(app.getSystemService<AudioManager>())
        audio.setStreamVolume(AudioManager.STREAM_ALARM, 1, 0)
        assertFalse(check(adhan).alarmVolumeIsOff)

        audio.setStreamVolume(AudioManager.STREAM_ALARM, 0, 0)

        assertTrue(check(adhan).alarmVolumeIsOff)
    }

    @Test
    @Config(sdk = [35])
    fun aRestrictedBatteryIsSeen() {
        assertFalse(check(adhan).restrictsBattery)

        shadowOf(app.getSystemService<ActivityManager>()).setBackgroundRestricted(true)

        assertTrue(check(adhan).restrictsBattery)
    }

    @Test
    fun onlyMakersWithTheirOwnRulesGetAdvice() {
        val makers = listOf("samsung", "Xiaomi", "HONOR", "OnePlus", "vivo", "Google").map {
            ShadowBuild.setManufacturer(it)
            check(adhan).maker
        }

        assertEquals(PhoneMaker.entries, makers.dropLast(1))
        assertNull(makers.last())
    }

    @Test
    fun turningAdhkarRemindersOffMattersOnlyIfSomeAreOn() {
        turnOff(AlertChannel.Adhkar)

        assertFalse(check(adhan).hidesSomeNotifications)

        val phone = check(adhan, AdhkarSettings(reminders = setOf(AdhkarReminder.Evening)))
        assertTrue(phone.hidesSomeNotifications)
        assertEquals(emptySet<Prayer>(), phone.hiddenPrayers)
    }

    private fun check(alerts: AlertSettings, adhkar: AdhkarSettings = AdhkarSettings(reminders = emptySet())) =
        checks.check(alerts, adhkar)

    private fun turnOff(channel: AlertChannel) {
        shadowOf(notifications).setNotificationsEnabled(true)
        val none = NotificationManager.IMPORTANCE_NONE
        notifications.createNotificationChannel(NotificationChannel(channel.name, channel.name, none))
    }
}
