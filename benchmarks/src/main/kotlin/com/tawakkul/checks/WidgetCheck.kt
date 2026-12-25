package com.tawakkul.checks

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Rect
import android.os.Bundle
import android.os.SystemClock
import android.util.SizeF
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WidgetCheck : AppCheck() {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.context
    private val host = AppWidgetHost(context, HOST)
    private val startedAt = System.currentTimeMillis()
    private val startedUpFor = SystemClock.elapsedRealtime()
    private lateinit var widget: AppWidgetHostView

    @Before
    fun placeTheWidgetInRiyadh() {
        shell("settings put global auto_time 0")
        shell("settings put global auto_time_zone 0")
        shell("cmd alarm set-timezone Asia/Riyadh")
        shell("settings put system time_12_24 24")
        setTheClock(Instant.parse("2026-12-20T10:00:00Z"))
        installAfresh()
        shell("appops set $PACKAGE SCHEDULE_EXACT_ALARM allow")
        openTheApp()
        chooseRiyadh()
        find(By.descStartsWith("Riyadh. "))
        placeTheWidget()
        device.pressHome()
    }

    @After
    fun leaveTheDeviceAsItWas() {
        instrumentation.runOnMainSync {
            host.stopListening()
            host.deleteHost()
        }
        shell("cmd locale set-app-locales $PACKAGE --user 0 --locales")
        shell("cmd power set-mode 0")
        shell("dumpsys battery reset")
        shell("appops set $PACKAGE SCHEDULE_EXACT_ALARM default")
        setTheClock(Instant.ofEpochMilli(startedAt + SystemClock.elapsedRealtime() - startedUpFor))
        shell("settings put global auto_time 1")
        shell("settings put global auto_time_zone 1")
        device.wakeUp()
        closeTheApp()
    }

    @Test
    fun countsDownEveryMinuteWithoutWakingThePhone() {
        shell("am set-standby-bucket $PACKAGE rare")
        repeat(3) { assertTheNextMinuteShows() }

        assertTrue(alarms(), alarms().contains("*alarm*:$TICK"))
        assertFalse(alarms(), alarms().contains("*walarm*:$TICK"))
        device.sleep()
        moveToTheEndOfTheMinute()
        SystemClock.sleep(2 * MILLIS_BEFORE)
        device.wakeUp()
        assertTrue("Old after the screen came on: ${left()}", waitUntil { left() == expected() })
    }

    @Test
    fun countsDownOnBatterySaver() {
        shell("dumpsys battery unplug")
        shell("cmd power set-mode 1")

        repeat(2) { assertTheNextMinuteShows() }
    }

    @Test
    fun showsOnlyTheTimeWithoutThePermission() {
        shell("appops set $PACKAGE SCHEDULE_EXACT_ALARM deny")
        shell("am start -W -n $PACKAGE/$ACTIVITY")

        assertTrue("Still counting: ${texts()}", waitUntil { texts().size == 2 })
        assertEquals("Asr", texts().first())
    }

    @Test
    fun movesToTheNextPrayerOnBatterySaverWithoutThePermission() {
        shell("appops set $PACKAGE SCHEDULE_EXACT_ALARM deny")
        shell("am start -W -n $PACKAGE/$ACTIVITY")
        assertTrue("Still counting: ${texts()}", waitUntil { texts().size == 2 })
        device.pressHome()
        shell("dumpsys battery unplug")
        shell("cmd power set-mode 1")

        val asr = LocalDate.now(Riyadh).atTime(LocalTime.parse(texts().last())).atZone(Riyadh).toInstant()
        setTheClock(asr.minusMillis(MILLIS_BEFORE))

        assertTrue("Still on ${texts()}. ${alarms()}", waitUntil { texts().first() == "Maghrib" })
    }

    @Test
    fun runsFromTheRightWhenOnlyTheAppIsInArabic() {
        place("TodayWidget", SizeF(WIDTH, HEIGHT))
        shell("cmd locale set-app-locales $PACKAGE --user 0 --locales ar")
        moveToTheEndOfTheMinute()

        assertTrue("From the left: ${prayersFromTheLeft()}", waitUntil { prayersFromTheLeft() == Prayers.reversed() })
        assertEquals("The city is not at the right edge", 1f, rightEdgeOf("الرياض"), EDGE)
    }

    private fun placeTheWidget() {
        shell("appwidget grantbind --package ${context.packageName} --user 0")
        place("NextPrayerWidget")
        assertTrue("Not drawn: ${texts()}", waitUntil { left() == expected() })
    }

    private fun place(name: String, size: SizeF? = null) {
        val options = Bundle()
        size?.let { options.putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, arrayListOf(it)) }
        val id = host.allocateAppWidgetId()
        val provider = ComponentName(PACKAGE, "com.tawakkul.widgets.$name")
        val manager = AppWidgetManager.getInstance(context)
        assertTrue("The widget was refused", manager.bindAppWidgetIdIfAllowed(id, provider, options))
        instrumentation.runOnMainSync {
            widget = host.createView(context, id, manager.getAppWidgetInfo(id))
            host.startListening()
        }
    }

    private fun prayersFromTheLeft(): List<String> {
        val edges = rightEdges()
        return Prayers.filter { it in edges }.sortedBy { edges[it] }
    }

    private fun rightEdgeOf(text: String) = checkNotNull(rightEdges()[text]) { "Not shown: $text. ${texts()}" }

    private fun rightEdges(): Map<String, Float> {
        val edges = mutableMapOf<String, Float>()
        instrumentation.runOnMainSync {
            val density = context.resources.displayMetrics.density
            val width = (WIDTH * density).toInt()
            val height = (HEIGHT * density).toInt()
            widget.measure(exactly(width), exactly(height))
            widget.layout(0, 0, width, height)
            widget.withChildren().filterIsInstance<TextView>().filter { it.text.isNotBlank() }.forEach { label ->
                val left = Rect().also { widget.offsetDescendantRectToMyCoords(label, it) }.left
                edges[label.text.toString()] = (left + label.layout.getLineRight(0)) / width
            }
        }
        return edges
    }

    private fun exactly(size: Int) = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)

    private fun assertTheNextMinuteShows() {
        moveToTheEndOfTheMinute()
        val before = expected()
        assertTrue("Wrong before the minute: ${left()}, not $before", waitUntil { left() == before })
        SystemClock.sleep(MILLIS_BEFORE)
        assertTrue("Late: ${left()}, not ${expected()}. ${alarms()}", device.wait({ left() == expected() }, SOON) == true)
        assertFalse("The minute did not pass", before == expected())
    }

    private fun moveToTheEndOfTheMinute() =
        setTheClock(Instant.now().truncatedTo(ChronoUnit.MINUTES).plusSeconds(MINUTE).minusMillis(MILLIS_BEFORE))

    private fun setTheClock(time: Instant) {
        shell("su 0 date @${time.epochSecond}")
    }

    private fun alarms() = shell("dumpsys alarm").lineSequence().filter { "com.tawakkul." in it && "tick" in it }.joinToString("\n")

    private fun expected(): String {
        val asr = texts().getOrNull(1) ?: return "a countdown"
        val now = LocalTime.now(Riyadh).truncatedTo(ChronoUnit.MINUTES)
        val minutes = ChronoUnit.MINUTES.between(now, LocalTime.parse(asr))
        return "in ${minutes / MINUTE} h ${minutes % MINUTE} min"
    }

    private fun left() = texts().lastOrNull().orEmpty()

    private fun texts(): List<String> {
        var texts = emptyList<String>()
        instrumentation.runOnMainSync {
            texts = widget.withChildren().filterIsInstance<TextView>()
                .map { it.text.toString().replace('\u00A0', ' ').trim() }
                .filter { it.isNotEmpty() }
        }
        return texts
    }

    private fun View.withChildren(): List<View> =
        listOf(this) + if (this is ViewGroup) (0 until childCount).flatMap { getChildAt(it).withChildren() } else emptyList()

    private companion object {
        const val HOST = 1
        const val TICK = "com.tawakkul.tick"
        const val MINUTE = 60L
        const val MILLIS_BEFORE = 10_000L
        const val SOON = 5_000L
        const val WIDTH = 360f
        const val HEIGHT = 200f
        const val EDGE = 0.1f
        val Prayers = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")
        val Riyadh: ZoneId = ZoneId.of("Asia/Riyadh")
    }
}
