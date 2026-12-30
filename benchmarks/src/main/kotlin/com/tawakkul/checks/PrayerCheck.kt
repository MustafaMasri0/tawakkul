package com.tawakkul.checks

import android.media.AudioManager
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Until
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.After
import org.junit.Before

abstract class PrayerCheck : AppCheck() {
    private val riyadh = ZoneId.of("Asia/Riyadh")
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val audio = instrumentation.context.getSystemService(AudioManager::class.java)
    private val startedAt = System.currentTimeMillis()
    private val startedUpFor = SystemClock.elapsedRealtime()

    @Before
    fun moveToRiyadh() {
        shell("settings put global auto_time 0")
        shell("settings put global auto_time_zone 0")
        shell("cmd alarm set-timezone $riyadh")
        shell("settings put system time_12_24 24")
        turnTheRingerOn()
        installAfresh()
        shell("appops set $PACKAGE SCHEDULE_EXACT_ALARM allow")
        openTheApp()
        chooseRiyadh()
        find(By.text("Yes")).click()
        check(device.wait(Until.gone(By.text("Yes")), TIMEOUT_MILLIS) == true) { "The adhan question stayed" }
        prepare()
        device.pressHome()
    }

    @After
    fun leaveTheDeviceAsItWas() {
        takeAPicture()
        setTheClock(Instant.ofEpochMilli(startedAt + SystemClock.elapsedRealtime() - startedUpFor))
        shell("cmd connectivity airplane-mode disable")
        shell("cmd notification set_dnd off")
        shell("cmd deviceidle unforce")
        shell("dumpsys battery reset")
        shell("settings put global auto_time 1")
        shell("settings put global auto_time_zone 1")
        device.wakeUp()
        closeTheApp()
    }

    private fun turnTheRingerOn() {
        shell("cmd notification set_dnd off")
        shell("cmd notification allow_dnd ${instrumentation.context.packageName}")
        audio.ringerMode = AudioManager.RINGER_MODE_NORMAL
        check(waitUntil { audio.ringerMode == AudioManager.RINGER_MODE_NORMAL }) { "The phone stayed on silent" }
    }

    protected fun ringer() = "Ringer mode ${audio.ringerMode}, audio mode ${audio.mode}, " +
        "Do Not Disturb ${shell("settings get global zen_mode").trim()}."

    protected abstract fun prepare()

    protected fun timeOfTheNextPrayer(kind: String): Instant? = nextTime(By.descContains(", Next"), kind)

    protected fun nextTime(prayer: BySelector, kind: String, later: Duration = Duration.ZERO): Instant? {
        val row = find(prayer).contentDescription
        val shown = Regex("$kind (\\d\\d:\\d\\d)").find(row)?.groupValues?.get(1) ?: return null
        val time = LocalTime.parse(shown) + later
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
