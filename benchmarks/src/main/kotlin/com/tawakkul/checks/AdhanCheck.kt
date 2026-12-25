package com.tawakkul.checks

import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AdhanCheck : AppCheck() {
    private val riyadh = ZoneId.of("Asia/Riyadh")
    private val startedAt = System.currentTimeMillis()
    private val startedUpFor = SystemClock.elapsedRealtime()
    private lateinit var nextAdhan: Instant

    @Before
    fun askForTheAdhanInRiyadh() {
        shell("settings put global auto_time 0")
        shell("settings put global auto_time_zone 0")
        shell("cmd alarm set-timezone $riyadh")
        shell("settings put system time_12_24 24")
        installAfresh()
        shell("appops set $PACKAGE SCHEDULE_EXACT_ALARM allow")
        openTheApp()
        find(By.textContains("Set prayer times")).click()
        find(By.text("Choose city")).click()
        find(By.clazz("android.widget.EditText")).text = "riyad"
        find(By.text("Riyadh")).click()
        find(By.text("Yes")).click()
        listOf("Fajr" to "Fajr adhan", "Asr" to "Adhan sound").forEach { (prayer, voice) ->
            find(By.descStartsWith("$prayer, ")).click()
            find(By.text(voice)).click()
            find(By.text("Downloaded"))
            repeat(2) { device.pressBack() }
        }
        nextAdhan = readTheNextAdhan()
        device.pressHome()
    }

    @After
    fun leaveTheDeviceAsItWas() {
        takeAPicture()
        setTheClock(Instant.ofEpochMilli(startedAt + SystemClock.elapsedRealtime() - startedUpFor))
        shell("cmd connectivity airplane-mode disable")
        shell("cmd notification set_dnd off")
        shell("settings put global auto_time 1")
        shell("settings put global auto_time_zone 1")
        device.wakeUp()
        closeTheApp()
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
        find(By.text("Stop")).click()
        assertTrue("Stop did not stop it", waitUntil { !isRinging() })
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

    private fun readTheNextAdhan(): Instant {
        val row = find(By.descContains(", Next")).contentDescription
        val time = LocalTime.parse(checkNotNull(Regex("adhan (\\d\\d:\\d\\d)").find(row)) { row }.groupValues[1])
        val now = ZonedDateTime.now(riyadh)
        val today = now.with(time)
        return (if (today > now) today else today.plusDays(1)).withSecond(0).toInstant()
    }

    private fun waitForTheAdhan() = setTheClock(nextAdhan.minusSeconds(SECONDS_BEFORE))

    private fun setTheClock(time: Instant) {
        shell("su 0 date @${time.epochSecond}")
    }

    private fun isRinging() = shell("dumpsys audio").lineSequence()
        .any { "USAGE_ALARM" in it && "state:started" in it }

    private companion object {
        const val SECONDS_BEFORE = 10L
    }
}
