package com.tawakkul.checks

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SilentModeCheck : PrayerCheck() {
    private lateinit var start: Instant

    override fun prepare() {
        shell("cmd notification allow_dnd $PACKAGE")
        start = timeOfTheNextPrayer("iqama") ?: (checkNotNull(timeOfTheNextPrayer("adhan")) + AfterTheAdhan)
        find(By.desc("Settings")).click()
        find(By.text("Reading"))
        find(By.scrollable(true)).scrollUntil(Direction.DOWN, Until.findObject(By.text(TITLE)))
        find(By.text(TITLE)).click()
        find(By.checkable(true)).click()
        find(By.text("Silent for"))
    }

    @Test
    fun thePhoneIsQuietForTwentyMinutesFromTheIqama() {
        assertTrue("It was quiet too early", !isQuiet())

        setTheClock(start.minusSeconds(SECONDS_BEFORE))
        assertTrue("It did not go quiet", waitUntil { isQuiet() })

        setTheClock((start + Length).minusSeconds(SECONDS_BEFORE))
        assertTrue("It did not come back", waitUntil { !isQuiet() })
    }

    @Test
    fun takingThePermissionAwayEndsTheSilence() {
        setTheClock(start.minusSeconds(SECONDS_BEFORE))
        assertTrue("It did not go quiet", waitUntil { isQuiet() })

        shell("am start -W -a android.settings.NOTIFICATION_POLICY_ACCESS_DETAIL_SETTINGS -d package:$PACKAGE")
        find(By.checkable(true)).click()
        find(By.res("android:id/button1")).click()

        assertTrue("It stayed quiet", waitUntil { !isQuiet() })
    }

    private fun isQuiet() = shell("settings get global zen_mode").trim() != "0"

    private companion object {
        const val TITLE = "Automatic silent mode"
        val AfterTheAdhan: Duration = Duration.ofMinutes(5)
        val Length: Duration = Duration.ofMinutes(20)
    }
}
