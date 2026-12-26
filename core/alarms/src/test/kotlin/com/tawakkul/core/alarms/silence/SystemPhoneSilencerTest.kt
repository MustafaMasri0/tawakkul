package com.tawakkul.core.alarms.silence

import android.app.Application
import android.app.NotificationManager
import android.media.AudioManager
import android.os.Build
import android.service.notification.Condition
import androidx.annotation.RequiresApi
import androidx.core.content.getSystemService
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class SystemPhoneSilencerTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val notifications = checkNotNull(app.getSystemService<NotificationManager>())
    private val audio = checkNotNull(app.getSystemService<AudioManager>())
    private val silencer = SystemPhoneSilencer(app)

    @Test
    @Config(sdk = [29, 35])
    fun oneRuleGoesOnAndOffAndLetsAlarmsRing() {
        allow()

        silencer.silence()
        silencer.restore()
        silencer.silence()

        val rule = notifications.automaticZenRules.values.single()
        assertEquals("Prayer", rule.name)
        assertEquals(NotificationManager.INTERRUPTION_FILTER_ALARMS, rule.interruptionFilter)
        assertEquals(AudioManager.RINGER_MODE_NORMAL, audio.ringerMode)
    }

    @Test
    @Config(sdk = [35])
    fun theRuleIsOnOnlyDuringThePrayer() {
        allow()

        silencer.silence()
        assertEquals(Condition.STATE_TRUE, state())

        silencer.restore()
        assertEquals(Condition.STATE_FALSE, state())
    }

    @Test
    @Config(sdk = [26, 28])
    fun olderPhonesUseTheRinger() {
        allow()

        silencer.silence()
        assertEquals(AudioManager.RINGER_MODE_SILENT, audio.ringerMode)

        silencer.restore()
        assertEquals(AudioManager.RINGER_MODE_NORMAL, audio.ringerMode)
    }

    @Test
    @Config(sdk = [28])
    fun aRingerChangedByHandIsNotTouchedAtTheEnd() {
        allow()
        silencer.silence()
        audio.ringerMode = AudioManager.RINGER_MODE_VIBRATE

        silencer.restore()

        assertEquals(AudioManager.RINGER_MODE_VIBRATE, audio.ringerMode)
    }

    @Test
    @Config(sdk = [26, 28])
    fun aRingerSilencedBeforeAccessWasTakenAwayIsRestoredOnceItIsBack() {
        allow()
        silencer.silence()
        shadowOf(notifications).setNotificationPolicyAccessGranted(false)

        assertFalse(silencer.restore())
        assertEquals(AudioManager.RINGER_MODE_SILENT, audio.ringerMode)

        allow()
        assertTrue(silencer.restore())
        assertEquals(AudioManager.RINGER_MODE_NORMAL, audio.ringerMode)
    }

    @Test
    @Config(sdk = [28, 35])
    fun withoutPermissionNothingHappens() {
        silencer.silence()
        silencer.restore()

        assertEquals(AudioManager.RINGER_MODE_NORMAL, audio.ringerMode)
        shadowOf(notifications).setNotificationPolicyAccessGranted(true)
        assertTrue(notifications.automaticZenRules.isEmpty())
    }

    private fun allow() = shadowOf(notifications).setNotificationPolicyAccessGranted(true)

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun state() = notifications.getAutomaticZenRuleState(notifications.automaticZenRules.keys.single())
}
