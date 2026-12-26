package com.tawakkul.feature.prayer

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import com.tawakkul.core.designsystem.theme.ReadingMode
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.prayertimes.Calculation
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.prayertimes.PrayerSettings
import com.tawakkul.core.testing.Cities
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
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
@Config(sdk = [35])
class CalculationLargeTextTest(private val language: String, private val width: Int) {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun noWordOrTimeIsSplit() {
        show(Prayer.entries.fold(PrayerSettings()) { settings, prayer -> settings.moveAdhan(prayer, 12) })

        val split = layouts().filter { it.breaksAWord() || it.isATimeOverLines() }.map { it.layoutInput.text.text }
        assertEquals(emptyList<String>(), split)
    }

    @Test
    fun eachButtonIsThereOnceAndWorks() {
        val moves = mutableListOf<Pair<Prayer, Int>>()
        show(PrayerSettings(), CalculationActions(onMoveAdhan = { prayer, by -> moves += prayer to by }))

        val labels = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription))
            .fetchSemanticsNodes()
            .flatMap { it.config[SemanticsProperties.ContentDescription] }
        assertEquals(labels.distinct(), labels)

        compose.onNodeWithContentDescription(if (language == "ar") "تأخير المغرب دقيقة" else "Maghrib one minute later")
            .performClick()
        assertEquals(listOf(Prayer.Maghrib to 1), moves)
    }

    private fun TextLayoutResult.breaksAWord(): Boolean {
        val text = layoutInput.text.text
        return (0 until lineCount - 1).map { getLineEnd(it) }.any { end ->
            end in 1 until text.length && !text[end - 1].isWhitespace() && !text[end].isWhitespace()
        }
    }

    private fun TextLayoutResult.isATimeOverLines() = lineCount > 1 && layoutInput.text.text.any(Char::isDigit) &&
        layoutInput.text.text.contains(':')

    private fun layouts() =
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .flatMap { node ->
                mutableListOf<TextLayoutResult>().also {
                    node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(it)
                }
            }

    private fun show(settings: PrayerSettings, actions: CalculationActions = CalculationActions()) {
        RuntimeEnvironment.setQualifiers("w${width}dp-h3200dp-xhdpi")
        RuntimeEnvironment.setQualifiers(if (language == "ar") "+ar-ldrtl" else "+en")
        RuntimeEnvironment.setFontScale(2f)
        ShadowSettings.set24HourTimeFormat(false)
        val city = Cities.Amman
        val state = CalculationUiState.Ready(
            place = Place(city, city.coordinates, chosenByHand = true),
            settings = settings,
            calculation = settings.calculationIn(city.country),
            usual = Calculation.forCountry(city.country),
            adhan = Prayer.entries.zip(Times).toMap(),
            hijriDate = LocalDate.parse("2026-12-26"),
        )
        compose.setContent { TawakkulTheme(readingMode = ReadingMode.Light) { CalculationScreen(state, actions) } }
    }

    companion object {
        private val Times = listOf(5 to 9, 11 to 37, 14 to 20, 16 to 39, 18 to 0).map { (h, m) -> LocalTime.of(h, m) }

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0} {1}dp")
        fun looks(): List<Array<Any>> = listOf("en", "ar").flatMap { l ->
            listOf(320, 360, 411).map { arrayOf<Any>(l, it) }
        }
    }
}
