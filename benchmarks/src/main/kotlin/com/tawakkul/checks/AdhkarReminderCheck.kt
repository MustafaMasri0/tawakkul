package com.tawakkul.checks

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import java.time.Duration
import java.time.Instant
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AdhkarReminderCheck : PrayerCheck() {
    private lateinit var reminder: Instant

    override fun prepare() {
        reminder = checkNotNull(nextTime(By.descStartsWith("Asr, "), "iqama", later = AfterTheIqama))
        device.pressBack()
        find(By.descContains("Open contents"))
    }

    @Test
    fun theReminderAfterAsrComesWithTheScreenOff() {
        device.sleep()

        setTheClock(reminder.minusSeconds(SECONDS_BEFORE))

        assertTrue("No reminder came", waitUntil(::isReminded))
    }

    @Test
    fun theReminderAfterAsrComesAfterARestart() {
        shell("am force-stop $PACKAGE")
        shell("su 0 am broadcast -f 32 -a android.intent.action.BOOT_COMPLETED -p $PACKAGE")
        assertTrue("No reminder was set again", waitUntil { shell("dumpsys alarm").contains("Adhkar.") })

        setTheClock(reminder.minusSeconds(SECONDS_BEFORE))

        assertTrue("No reminder came", waitUntil(::isReminded))
    }

    @Test
    fun noReminderComesForAFinishedEvening() {
        showPopUps(false)
        setTheClock(reminder - AfterTheIqama + Duration.ofMinutes(1))
        openTheApp()
        tapOnceItSettles(By.text("After prayer"))
        markAsDone()
        tapOnceItSettles(By.text("Continue to evening adhkar"))
        find(By.text("Evening adhkar"))
        markAsDone()
        find(By.text("You have finished this set"))
        device.pressHome()

        setTheClock(reminder.minusSeconds(SECONDS_BEFORE))

        assertFalse("A reminder came for a finished set", waitUntil(::isReminded))
    }

    @After
    fun bringPopUpsBack() = showPopUps(true)

    private fun showPopUps(shown: Boolean) {
        shell("settings put global heads_up_notifications_enabled ${if (shown) 1 else 0}")
    }

    private fun markAsDone() {
        tapOnceItSettles(By.desc("More options"))
        tapOnceItSettles(By.text("Mark as done"))
    }

    private fun isReminded() = shell("cmd notification list").contains("$PACKAGE|$ADHKAR_ID|")

    private companion object {
        const val ADHKAR_ID = 3_005
        val AfterTheIqama: Duration = Duration.ofMinutes(10)
    }
}
