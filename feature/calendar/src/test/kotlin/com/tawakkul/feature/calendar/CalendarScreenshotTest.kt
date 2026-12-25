package com.tawakkul.feature.calendar

import android.app.Application
import android.content.pm.ApplicationInfo
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.tawakkul.core.designsystem.theme.ReadingMode
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.Prayer
import java.time.LocalDate
import java.time.LocalTime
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
@Config(qualifiers = "w390dp-h1000dp-xhdpi", sdk = [35])
class CalendarScreenshotTest(private val language: String, private val mode: ReadingMode) {
    @Before
    fun useThe24HourClock() = ShadowSettings.set24HourTimeFormat(true)

    @Test
    fun gregorian() = capture("gregorian", CalendarSystem.Gregorian, selected = "2026-12-22")

    @Test
    fun hijri() = capture("hijri", CalendarSystem.Hijri, selected = "2026-12-19")

    @Test
    fun aFridayWithoutIqama() =
        capture("friday", CalendarSystem.Gregorian, "2026-12-25", iqama = false, khutbah = LocalTime.of(12, 45))

    @Test
    @Config(qualifiers = "w360dp-h800dp-xhdpi")
    fun twoYearsInAPanel() = capture("two_years", CalendarSystem.Gregorian, selected = "2027-06-10")

    @Test
    @Config(qualifiers = "w360dp-h1500dp-xhdpi")
    fun largeText() {
        RuntimeEnvironment.setFontScale(1.8f)
        ShadowSettings.set24HourTimeFormat(false)
        capture("large_text", CalendarSystem.Gregorian, selected = "2026-12-22")
    }

    private fun capture(
        name: String,
        system: CalendarSystem,
        selected: String,
        iqama: Boolean = true,
        khutbah: LocalTime? = null,
    ) {
        RuntimeEnvironment.setQualifiers(if (language == "ar") "+ar-ldrtl" else "+en")
        ApplicationProvider.getApplicationContext<Application>().applicationInfo.run {
            flags = flags or ApplicationInfo.FLAG_SUPPORTS_RTL
        }
        val direction = if (language == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
        val date = LocalDate.parse(selected)
        val state = CalendarUiState.Ready(
            system = system,
            month = CalendarMonth.around(date, system, hijriDays = 0),
            today = LocalDate.parse("2026-12-19"),
            selected = SelectedDay(
                date = date,
                adhan = adhan,
                sunrise = LocalTime.of(6, 33),
                iqama = if (iqama) adhan.mapValues { it.value.plusMinutes(15) } else null,
                khutbah = khutbah,
            ),
        )
        captureRoboImage("build/outputs/roborazzi/calendar_${name}_${mode.name.lowercase()}_$language.png") {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                TawakkulTheme(readingMode = mode) { CalendarScreen(state, CalendarActions()) }
            }
        }
    }

    companion object {
        private val adhan = Prayer.entries.zip(
            listOf(
                LocalTime.of(5, 6),
                LocalTime.of(11, 36),
                LocalTime.of(14, 18),
                LocalTime.of(16, 37),
                LocalTime.of(17, 59),
            ),
        ).toMap()

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0} {1}")
        fun looks(): List<Array<Any>> =
            listOf(arrayOf<Any>("en", ReadingMode.Light), arrayOf<Any>("ar", ReadingMode.Dark))
    }
}
