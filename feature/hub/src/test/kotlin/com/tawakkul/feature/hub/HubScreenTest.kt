package com.tawakkul.feature.hub

import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.github.takahirom.roborazzi.captureRoboImage
import com.tawakkul.core.data.LocationSearch
import com.tawakkul.core.data.PrayerTimes
import com.tawakkul.core.designsystem.theme.ReadingMode
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.AlertProblem
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.testing.Cities
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowSettings

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h1200dp-xhdpi", sdk = [35])
class HubScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Before
    fun useThe24HourClock() = ShadowSettings.set24HourTimeFormat(true)

    @Test
    fun moreTimesOpenUnderThePrayers() {
        show(HubFixtures.times(Cities.Riyadh, "2026-12-23T16:05", iqama = true))
        compose.onNodeWithContentDescription("Imsak", substring = true).assertDoesNotExist()

        compose.onNodeWithText("More times").performClick()

        listOf("Imsak", "Duha", "Midnight", "Last third").forEach {
            compose.onNodeWithContentDescription("$it, ", substring = true).assertIsDisplayed()
        }
        compose.onNode(hasStateDescription("Expanded")).assertIsDisplayed()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/hub_more_times.png")
    }

    @Test
    fun aRowIsReadAsOneSentence() {
        show(HubFixtures.times(Cities.Riyadh, "2026-12-23T16:05", iqama = true))

        compose.onNodeWithContentDescription("Maghrib, Next, adhan 17:10, iqama 17:20").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w411dp-h1600dp-xhdpi")
    fun timesStayOnOneLineAtTheLargestText() {
        ShadowSettings.set24HourTimeFormat(false)
        RuntimeEnvironment.setFontScale(2f)
        show(HubFixtures.times(Cities.Riyadh, "2026-12-23T16:05", iqama = true))

        listOf("Fajr", "Dhuhr", "Asr", "Isha").forEach {
            val height = compose.onNodeWithContentDescription("$it, ", substring = true).getBoundsInRoot().height
            assertTrue("$it is $height high", height < 72.dp)
        }
    }

    @Test
    fun theKhutbahTakesThePlaceOfDhuhrsIqama() {
        show(HubFixtures.times(Cities.Dubai, "2026-12-25T11:50", khutbah = LocalTime.of(12, 45)))

        compose.onNodeWithContentDescription("Jumu'ah, Next, adhan 12:22, Khutbah 12:45").assertIsDisplayed()
        compose.onNodeWithText("Iqama").assertDoesNotExist()
    }

    @Test
    fun theButtonsLeadWhereTheySay() {
        val opened = mutableListOf<String>()
        show(
            PrayerTimes.NoPlace,
            HubActions(
                onUseLocation = { opened += "location" },
                onChooseCity = { opened += "city" },
                onContinueReading = { opened += "reader" },
                onOpenAdhkar = { opened += "adhkar" },
                onOpenSettings = { opened += "settings" },
            ),
        )

        listOf("Use my location", "Choose city", "Continue reading", "Adhkar").forEach {
            compose.onNodeWithText(it).performClick()
        }
        compose.onNodeWithContentDescription("Settings").performClick()

        assertEquals(listOf("location", "city", "reader", "adhkar", "settings"), opened)
    }

    @Test
    fun aPrayerOpensItsAlertsAndSaysIfTheyAreOn() {
        val opened = mutableListOf<Prayer>()
        show(
            HubFixtures.times(Cities.Riyadh, "2026-12-23T16:05"),
            HubActions(onOpenAlerts = { opened += it }),
            AlertsState(on = setOf(Prayer.Asr)),
        )

        compose.onNode(hasContentDescription("Asr", substring = true) and hasStateDescription("Alerts on"))
            .performClick()
        compose.onNode(hasContentDescription("Isha", substring = true) and hasStateDescription("Alerts off"))
            .performClick()

        assertEquals(listOf(Prayer.Asr, Prayer.Isha), opened)
        compose.onNodeWithContentDescription("Sunrise", substring = true).assertHasNoClickAction()
    }

    @Test
    fun theQuestionTakesEitherAnswer() {
        val answers = mutableListOf<Boolean>()
        show(
            HubFixtures.times(Cities.Riyadh, "2026-12-23T16:05"),
            HubActions(onAnswerAdhan = { answers += it }),
            AlertsState(asksAboutTheAdhan = true),
        )

        compose.onNodeWithText("No thanks").performClick()
        compose.onNodeWithText("Yes").performClick()

        assertEquals(listOf(false, true), answers)
    }

    @Test
    fun aProblemCanBeFixedOrPutAside() {
        val chosen = mutableListOf<String>()
        show(
            HubFixtures.times(Cities.Riyadh, "2026-12-23T16:05"),
            HubActions(onFixProblem = { chosen += "fix $it" }, onHideProblem = { chosen += "hide $it" }),
            AlertsState(problem = AlertProblem.Notifications),
        )

        compose.onNodeWithText("Prayer alerts are off").assertIsDisplayed()
        compose.onNodeWithText("Open settings").performClick()
        compose.onNodeWithText("Not now").performClick()

        assertEquals(listOf("fix Notifications", "hide Notifications"), chosen)
    }

    @Test
    fun withoutACityNothingIsAsked() {
        show(PrayerTimes.NoPlace, alerts = AlertsState(asksAboutTheAdhan = true))

        compose.onNodeWithText("Hear the adhan at prayer times?").assertDoesNotExist()
    }

    private fun show(times: PrayerTimes, actions: HubActions = HubActions(), alerts: AlertsState = AlertsState()) =
        compose.setContent {
            TawakkulTheme(ReadingMode.Light) {
                HubScreen(HubUiState.Ready(times, HubFixtures.reading, LocationSearch.Idle, alerts), actions)
            }
        }
}
