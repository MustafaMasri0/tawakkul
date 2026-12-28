package com.tawakkul.widgets

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.ContextWrapper
import android.content.pm.ApplicationInfo
import android.content.res.Configuration
import android.graphics.Rect
import android.os.Bundle
import android.os.PowerManager
import android.os.SystemClock
import android.util.Size
import android.view.View
import android.view.ViewGroup
import android.widget.Chronometer
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.data.TimetableRepository
import com.tawakkul.core.prayertimes.Timetable
import com.tawakkul.core.testing.Cities
import com.tawakkul.core.testing.FakeAlarmSink
import com.tawakkul.core.testing.SettableClock
import java.time.Clock
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowSettings

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [26, 30, 35], qualifiers = "w411dp-h891dp-xhdpi")
class PrayerWidgetsTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val manager = AppWidgetManager.getInstance(app)
    private val timetables = object : TimetableRepository {
        override val timetable: MutableStateFlow<Timetable?> = MutableStateFlow(Cities.Amman.timetable())
    }
    private val sink = FakeAlarmSink()
    private val clock = SettableClock(Cities.Amman.at("2026-12-20T16:05"))
    private val widgets by lazy { PrayerWidgets(app, timetables, sink, clock, BatterySaver(app)) }

    private var nextId = 1

    @Before
    fun useThe24HourClock() = ShadowSettings.set24HourTimeFormat(true)

    @Test
    fun aPlacedWidgetIsWatchedUntilItIsRemoved() = runTest {
        assertFalse(widgets.isWatching.first())

        val id = place(WidgetKind.NextPrayer)
        widgets.onPlacedChanged()
        assertTrue(widgets.isWatching.first())
        assertEquals(listOf("Maghrib", "17:36", "in 1 h 31 min"), texts(id))

        shadowOf(manager).bindAppWidgetId(id, ComponentName(app, "another.app.Widget"))
        widgets.onPlacedChanged()
        assertFalse(widgets.isWatching.first())
    }

    @Test
    fun aFailedDrawIsTriedAgainAtTheNextMinute() = runTest {
        var failures = 1
        val flaky = object : Clock() {
            override fun instant(): Instant = if (failures-- > 0) error("The widget service is gone") else clock.now
            override fun getZone(): ZoneId = clock.zone
            override fun withZone(zone: ZoneId): Clock = this
        }
        val widgets = PrayerWidgets(app, timetables, sink, flaky, BatterySaver(app))
        val id = place(WidgetKind.NextPrayer)

        widgets.onMinute()
        widgets.onMinute()

        assertEquals("Maghrib", texts(id).first())
    }

    @Test
    fun eachMinuteMovesTheCountdownAndThePrayerMovesOnWhenItsTimeComes() = runTest {
        val id = place(WidgetKind.NextPrayer)

        clock.now = Cities.Amman.at("2026-12-20T17:34")
        widgets.onMinute()
        assertEquals("in 2 min", texts(id).last())

        clock.now = Cities.Amman.at("2026-12-20T17:35")
        widgets.onMinute()
        val seconds = views(id).filterIsInstance<Chronometer>().single()
        assertTrue(seconds.isCountDown)
        assertEquals(60_000L, seconds.base - SystemClock.elapsedRealtime())

        clock.now = Cities.Amman.at("2026-12-20T17:36")
        widgets.onMinute()
        assertEquals(listOf("Isha", "18:58", "in 1 h 22 min"), texts(id))
    }

    @Test
    fun withoutExactAlarmsTheTimeStandsAlone() = runTest {
        sink.exactAllowed.value = false
        val id = place(WidgetKind.NextPrayer)

        widgets.onMinute()

        assertEquals(listOf("Maghrib", "17:36"), texts(id))
    }

    @Test
    @Config(sdk = [30])
    fun batterySaverStopsTheCountdownWhereItHoldsAlarmsBack() = runTest {
        shadowOf(app.getSystemService(PowerManager::class.java)).setIsPowerSaveMode(true)
        val id = place(WidgetKind.NextPrayer)

        widgets.onMinute()

        assertEquals(listOf("Maghrib", "17:36"), texts(id))
    }

    @Test
    fun withoutACityItAsksForOne() = runTest {
        timetables.timetable.value = null
        val ids = WidgetKind.entries.map { place(it) }

        widgets.onMinute()

        ids.forEach { assertEquals(listOf("Set your city", "to see prayer times"), texts(it)) }
    }

    @Test
    fun afterIshaTheDayShownIsTomorrow() = runTest {
        clock.now = Cities.Amman.at("2026-12-20T21:40")
        val id = place(WidgetKind.Today)

        widgets.onMinute()

        assertEquals(listOf("Tomorrow", "12 Rajab", "Fajr", "06:05"), texts(id).take(4))
        assertTrue("in 8 h 25 min" in texts(id))
    }

    @Test
    fun afterMidnightTheDayIsTodayAgain() = runTest {
        clock.now = Cities.Amman.at("2026-12-21T00:10")
        val id = place(WidgetKind.Today)

        widgets.onMinute()

        assertEquals(listOf("Amman", "12 Rajab", "Fajr"), texts(id).take(3))
    }

    @Test
    fun onFridayJumuahTakesTheKhutbahOnlyInTheList() = runTest {
        timetables.timetable.value = Cities.Dubai.timetable(khutbah = LocalTime.of(12, 45))
        clock.now = Cities.Dubai.at("2026-12-25T11:50")
        val small = place(WidgetKind.Today)
        val list = place(WidgetKind.Today, height = 308)

        widgets.onMinute()

        assertTrue("Jumu'ah" in texts(small))
        assertFalse("12:45" in texts(small))
        assertTrue("12:45" in texts(list))
        assertFalse("Dhuhr" in texts(list))
    }

    @Test
    fun largeTextLeavesTheNextPrayerAlone() = runTest {
        RuntimeEnvironment.setFontScale(1.3f)
        val id = place(WidgetKind.Today)

        widgets.onMinute()

        assertEquals(listOf("Maghrib", "17:36", "in 1 h 31 min"), texts(id))
    }

    @Test
    fun theHijriDateFollowsThePersonsAdjustment() = runTest {
        timetables.timetable.value = Cities.Amman.timetable(hijriDays = 1)
        val id = place(WidgetKind.Today)

        widgets.onMinute()

        assertTrue("12 Rajab" in texts(id))
    }

    @Test
    @Config(sdk = [35])
    fun arabicRunsFromTheRightEvenWhenThePhoneDoesNot() = runTest {
        app.applicationInfo.flags = app.applicationInfo.flags or ApplicationInfo.FLAG_SUPPORTS_RTL
        val halfArabic = Configuration(app.resources.configuration).apply {
            setLocale(Locale.forLanguageTag("ar"))
            setLayoutDirection(Locale.ENGLISH)
        }
        val arabicApp = object : ContextWrapper(app) {
            override fun getResources() = app.createConfigurationContext(halfArabic).resources
        }
        val sizes = listOf(
            WidgetKind.Today to Size(360, 200),
            WidgetKind.Today to Size(360, 300),
            WidgetKind.Today to Size(250, 200),
            WidgetKind.NextPrayer to Size(172, 200),
            WidgetKind.NextPrayer to Size(360, 90),
        )
        val ids = sizes.map { (kind, size) -> place(kind, size.height, size.width) }

        PrayerWidgets(arabicApp, timetables, sink, clock, BatterySaver(app)).onMinute()

        ids.zip(sizes).forEach { (id, widget) ->
            layOut(id, widget.second)
            assertEquals(emptyList<View>(), views(id).filter { it.layoutDirection != View.LAYOUT_DIRECTION_RTL })
            val drawnFromTheLeft = views(id).filterIsInstance<TextView>()
                .filter { it.text.isNotBlank() && it.width - it.layout.getLineRight(0) > 2 }
            assertEquals("$widget", emptyList<CharSequence>(), drawnFromTheLeft.map { it.text })
        }
        assertEquals(listOf("العشاء", "المغرب", "العصر", "الظهر", "الفجر"), prayersFromTheLeft(ids.first()))
    }

    @Test
    fun talkBackReadsTheWholeWidget() = runTest {
        val id = place(WidgetKind.Today)

        widgets.onMinute()

        val spoken = views(id).firstNotNullOf { it.contentDescription }.toString().replace('\u00A0', ' ')
        assertEquals(
            "Next prayer: Maghrib, 17:36, in 1 h 31 min, " +
                "Fajr, 06:04, Dhuhr, 12:35, Asr, 15:17, Maghrib, 17:36, Isha, 18:58",
            spoken,
        )
    }

    private fun layOut(id: Int, size: Size) {
        val density = app.resources.displayMetrics.density.toInt()
        val (width, height) = size.width * density to size.height * density
        val widget = shadowOf(manager).getViewFor(id)
        widget.measure(exactly(width), exactly(height))
        widget.layout(0, 0, width, height)
    }

    private fun prayersFromTheLeft(id: Int): List<String> {
        val widget = shadowOf(manager).getViewFor(id) as ViewGroup
        return listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء").sortedBy { name ->
            val label = views(id).filterIsInstance<TextView>().first { it.text.toString() == name }
            Rect().also { widget.offsetDescendantRectToMyCoords(label, it) }.left
        }
    }

    private fun exactly(size: Int) = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)

    private fun place(
        kind: WidgetKind,
        height: Int = 200,
        width: Int = if (kind == WidgetKind.NextPrayer) 172 else 360,
    ): Int {
        val id = nextId++
        shadowOf(manager).bindAppWidgetId(id, ComponentName(app, kind.provider))
        val options = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, width)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, width)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, height)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, height)
        }
        manager.updateAppWidgetOptions(id, options)
        return id
    }

    private fun texts(id: Int): List<String> = views(id).filterIsInstance<TextView>()
        .map { it.text.toString().replace('\u00A0', ' ').trim() }
        .filter { it.isNotEmpty() }

    private fun views(id: Int): List<View> = shadowOf(manager).getViewFor(id).withChildren()

    private fun View.withChildren(): List<View> = listOf(this) +
        if (this is ViewGroup) (0 until childCount).flatMap { getChildAt(it).withChildren() } else emptyList()
}
