package com.tawakkul.widgets

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.Canvas
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import androidx.core.graphics.createBitmap
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.tawakkul.core.prayertimes.Timetable
import com.tawakkul.core.testing.Cities
import java.time.Instant
import java.time.LocalTime
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowSettings

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class WidgetScreenshotTest(private val language: String, private val look: String) {
    @Before
    fun setTheLook() {
        RuntimeEnvironment.setQualifiers("$language-w411dp-h891dp-$look-xhdpi")
        ShadowSettings.set24HourTimeFormat(true)
        ApplicationProvider.getApplicationContext<Context>().applicationInfo.run {
            flags = flags or ApplicationInfo.FLAG_SUPPORTS_RTL
        }
    }

    @Test
    fun nextInEverySize() = listOf(172 to 92, 172 to 200, 360 to 92, 360 to 200, 260 to 200, 130 to 110)
        .forEach { capture("next", WidgetKind.NextPrayer, it, amman) }

    @Test
    fun todayInEverySize() = listOf(360 to 92, 360 to 200, 360 to 308, 276 to 200, 276 to 92, 276 to 308, 420 to 240)
        .forEach { capture("today", WidgetKind.Today, it, amman) }

    @Test
    fun withIqama() = listOf(360 to 200, 360 to 308).forEach {
        capture("today_iqama", WidgetKind.Today, it, Cities.Amman.timetable(iqama = true))
    }

    @Test
    fun lastMinute() {
        capture("next_seconds", WidgetKind.NextPrayer, 172 to 200, amman, LAST_MINUTE)
        capture("today_seconds", WidgetKind.Today, 360 to 200, amman, LAST_MINUTE)
        capture("today_seconds", WidgetKind.Today, 360 to 308, amman, LAST_MINUTE)
    }

    @Test
    fun withoutACountdown() {
        capture("next_still", WidgetKind.NextPrayer, 172 to 200, amman, countsDown = false)
        capture("next_still", WidgetKind.NextPrayer, 360 to 92, amman, countsDown = false)
        capture("today_still", WidgetKind.Today, 360 to 200, amman, countsDown = false)
        capture("today_still", WidgetKind.Today, 360 to 308, amman, countsDown = false)
    }

    @Test
    fun noCity() {
        listOf(172 to 92, 172 to 200, 360 to 92).forEach { capture("next_no_city", WidgetKind.NextPrayer, it, null) }
        listOf(360 to 92, 360 to 200, 360 to 308).forEach { capture("today_no_city", WidgetKind.Today, it, null) }
    }

    @Test
    fun afterIsha() {
        capture("next_night", WidgetKind.NextPrayer, 172 to 200, amman, NIGHT)
        listOf(360 to 200, 360 to 308).forEach { capture("today_night", WidgetKind.Today, it, amman, NIGHT) }
    }

    @Test
    fun friday() = listOf(360 to 92, 360 to 200, 360 to 308).forEach {
        capture("today_friday", WidgetKind.Today, it, friday, "2026-12-25T11:50")
    }

    @Test
    fun largeText() {
        RuntimeEnvironment.setFontScale(2f)
        listOf(172 to 92, 172 to 200, 360 to 92).forEach { capture("next_large", WidgetKind.NextPrayer, it, amman) }
        listOf(360 to 92, 360 to 200, 360 to 308).forEach { capture("today_large", WidgetKind.Today, it, amman) }
        listOf(172 to 92, 172 to 200, 360 to 200).forEach { capture("large_no_city", WidgetKind.NextPrayer, it, null) }
    }

    @Test
    fun slightlyLargerText() {
        RuntimeEnvironment.setFontScale(1.15f)
        listOf(360 to 92, 360 to 200, 276 to 200, 360 to 308)
            .forEach { capture("today_larger", WidgetKind.Today, it, Cities.Amman.timetable(iqama = true)) }
    }

    @Test
    fun twelveHourClock() {
        ShadowSettings.set24HourTimeFormat(false)
        listOf(360 to 200, 360 to 308).forEach { capture("today_12_hour", WidgetKind.Today, it, amman) }
    }

    @Test
    fun inThePicker() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val next = View.inflate(context, R.layout.widget_next_preview, null)
        val today = View.inflate(context, R.layout.widget_today_preview, null)
        listOf(next, today).forEach { it.layoutDirection = context.resources.configuration.layoutDirection }
        save("picker_next", next, 172 to 200)
        save("picker_today", today, 360 to 200)
    }

    private fun capture(
        name: String,
        kind: WidgetKind,
        size: Pair<Int, Int>,
        timetable: Timetable?,
        time: String = "2026-12-20T16:05",
        countsDown: Boolean = true,
    ) = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val now = timetable?.place?.city?.at(time) ?: Instant.EPOCH
        val state = widgetState(timetable, now, countsDown, context)
        val views = WidgetViews(context).draw(kind, state, options(size))
        save(name, views.apply(context, FrameLayout(context)), size)
    }

    private fun save(name: String, view: View, size: Pair<Int, Int>) {
        val density = view.resources.displayMetrics.density
        val (width, height) = size.toList().map { (it * density).toInt() }
        val exactly = View.MeasureSpec.EXACTLY
        view.measure(
            View.MeasureSpec.makeMeasureSpec(width, exactly),
            View.MeasureSpec.makeMeasureSpec(height, exactly),
        )
        view.layout(0, 0, width, height)
        val picture = createBitmap(width, height)
        view.draw(Canvas(picture))
        picture.captureRoboImage("build/outputs/roborazzi/${name}_${size.first}x${size.second}_${language.take(2)}.png")
    }

    private fun options(size: Pair<Int, Int>) = Bundle().apply {
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, size.first)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, size.first)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, size.second)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, size.second)
    }

    companion object {
        private const val LAST_MINUTE = "2026-12-20T17:35:18"
        private const val NIGHT = "2026-12-20T21:40"
        private val amman = Cities.Amman.timetable()
        private val friday = Cities.Dubai.timetable(khutbah = LocalTime.of(12, 45))

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0} {1}")
        fun looks(): List<Array<Any>> = listOf(arrayOf<Any>("en-ldltr", "notnight"), arrayOf<Any>("ar-ldrtl", "night"))
    }
}
