package com.tawakkul.feature.calendar

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextLayoutResult
import com.tawakkul.core.designsystem.theme.ReadingMode
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.Prayer
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowSettings

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1700dp-xhdpi", sdk = [35])
class CalendarLargeTextTest(private val language: String, private val scale: Float) {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun aTitleOverTwoYearsIsWhole() {
        show(LocalDate.parse("2027-06-10"))

        val cut = compose.onAllNodes(hasText("–", substring = true)).fetchSemanticsNodes().flatMap { node ->
            val layouts = mutableListOf<TextLayoutResult>()
            node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
            layouts.filter { it.hasVisualOverflow }.map { it.layoutInput.text.text }
        }
        assertFalse("Cut: $cut", cut.isNotEmpty())
    }

    @Test
    fun morningAndAfternoonTimesLookDifferent() {
        val date = LocalDate.parse("2026-12-22")
        val picture = show(date)
        val morning = picture(LocalTime.of(11, 36))
        val night = picture(LocalTime.of(23, 36))

        assertFalse("AM and PM look the same", morning.sameAs(night))
    }

    private fun show(date: LocalDate): (LocalTime) -> Bitmap {
        RuntimeEnvironment.setQualifiers(if (language == "ar") "+ar-ldrtl" else "+en")
        RuntimeEnvironment.setFontScale(scale)
        ShadowSettings.set24HourTimeFormat(false)
        var time by mutableStateOf(LocalTime.of(11, 36))
        compose.setContent {
            val times = Prayer.entries.associateWith { time }
            val state = CalendarUiState.Ready(
                system = CalendarSystem.Gregorian,
                month = CalendarMonth.around(date, CalendarSystem.Gregorian, hijriDays = 0),
                today = date,
                selected = SelectedDay(date, times, time, times, null),
            )
            TawakkulTheme(readingMode = ReadingMode.Light) { CalendarScreen(state, CalendarActions()) }
        }
        return {
            time = it
            compose.waitForIdle()
            compose.onRoot().captureToImage().asAndroidBitmap()
        }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0} {1}")
        fun looks(): List<Array<Any>> =
            listOf("en", "ar").flatMap { l -> listOf(1f, 1.3f, 1.5f, 1.8f, 2f).map { arrayOf<Any>(l, it) } }
    }
}
