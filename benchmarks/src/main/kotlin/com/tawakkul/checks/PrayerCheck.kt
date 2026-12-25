package com.tawakkul.checks

import android.os.SystemClock
import androidx.test.uiautomator.By
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.After
import org.junit.Before

abstract class PrayerCheck : AppCheck() {
    private val riyadh = ZoneId.of("Asia/Riyadh")
    private val startedAt = System.currentTimeMillis()
    private val startedUpFor = SystemClock.elapsedRealtime()

    @Before
    fun moveToRiyadh() {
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
        prepare()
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

    protected abstract fun prepare()

    protected fun timeOfTheNextPrayer(kind: String): Instant? {
        val row = find(By.descContains(", Next")).contentDescription
        val time = LocalTime.parse(Regex("$kind (\\d\\d:\\d\\d)").find(row)?.groupValues?.get(1) ?: return null)
        val now = ZonedDateTime.now(riyadh)
        val today = now.with(time)
        return (if (today > now) today else today.plusDays(1)).withSecond(0).toInstant()
    }

    protected fun setTheClock(time: Instant) {
        shell("su 0 date @${time.epochSecond}")
    }

    protected companion object {
        const val SECONDS_BEFORE = 10L
    }
}
