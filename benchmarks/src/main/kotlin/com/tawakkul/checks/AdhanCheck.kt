package com.tawakkul.checks

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import java.time.Instant
import java.util.regex.Pattern
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AdhanCheck : PrayerCheck() {
    private lateinit var nextAdhan: Instant

    override fun prepare() {
        listOf("Fajr" to "Fajr adhan", "Asr" to "Adhan sound").forEach { (prayer, voice) ->
            find(By.descStartsWith("$prayer, ")).click()
            find(By.text(voice)).click()
            find(By.text("Downloaded"))
            repeat(2) { device.pressBack() }
        }
        nextAdhan = checkNotNull(timeOfTheNextPrayer("adhan"))
    }

    @Test
    fun ringsWithTheScreenOffInAirplaneModeUntilStopped() {
        shell("cmd connectivity airplane-mode enable")
        device.sleep()

        waitForTheAdhan()

        assertTrue("The adhan did not ring", waitUntil { isRinging() })
        device.wakeUp()
        shell("wm dismiss-keyguard")
        device.openNotification()
        find(By.text(Pattern.compile("stop", Pattern.CASE_INSENSITIVE))).click()
        assertTrue("Stop did not stop it", waitUntil { !isRinging() })
    }

    @Test
    fun ringsWhenThePhoneHasSleptAndTheAppIsGone() {
        shell("am kill $PACKAGE")
        assertTrue("The app is still running", waitUntil { shell("pidof $PACKAGE").isBlank() })
        device.sleep()
        shell("dumpsys battery unplug")
        shell("cmd deviceidle force-idle")

        waitForTheAdhan()

        assertTrue("The adhan did not ring", waitUntil { isRinging() })
    }

    @Test
    fun ringsAfterARestartUntilAVolumeKeyIsPressed() {
        shell("am force-stop $PACKAGE")
        shell("su 0 am broadcast -f 32 -a android.intent.action.BOOT_COMPLETED -p $PACKAGE")
        assertTrue("No alarm was set again", waitUntil { shell("dumpsys alarm").contains("Adhan.") })

        waitForTheAdhan()

        assertTrue("The adhan did not ring", waitUntil { isRinging() })
        shell("input keyevent VOLUME_DOWN")
        assertTrue("The volume key did not stop it", waitUntil { !isRinging() })
    }

    @Test
    fun staysQuietOnDoNotDisturb() {
        shell("cmd notification set_dnd priority")

        waitForTheAdhan()

        assertTrue("No notification came", waitUntil { shell("dumpsys notification").contains("channel=Silent") })
        assertFalse("It rang on Do Not Disturb", isRinging())
    }

    @Test
    fun theNotificationStaysWhenTheAdhanEnds() {
        waitForTheAdhan()
        assertTrue("The adhan did not ring", waitUntil { isRinging() })

        assertTrue("It never ended", device.wait({ !isRinging() }, LONGEST_ADHAN_MILLIS) == true)

        assertTrue("Its notification is gone", shell("cmd notification list").contains(PACKAGE))
    }

    private fun waitForTheAdhan() = setTheClock(nextAdhan.minusSeconds(SECONDS_BEFORE))

    private fun isRinging() = shell("dumpsys audio").lineSequence()
        .any { "USAGE_ALARM" in it && "state:started" in it }

    private companion object {
        const val LONGEST_ADHAN_MILLIS = 360_000L
    }
}
