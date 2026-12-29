package com.tawakkul.feature.prayer

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.tawakkul.core.alarms.health.HealthReport
import com.tawakkul.core.alarms.health.PhoneMaker
import com.tawakkul.core.alarms.health.PhoneState
import com.tawakkul.core.designsystem.theme.ReadingMode
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.AlertProblem
import com.tawakkul.core.model.ExpectedAlert
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.testing.Cities
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h1250dp-xhdpi", sdk = [35])
class AlertHealthScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val fixed = mutableListOf<AlertProblem>()

    @Test
    fun everyProblemHasItsOwnButton() {
        val problems = AlertProblem.entries - AlertProblem.SomeNotifications
        show(
            HealthReport(
                on = Prayer.entries.toSet(),
                isAudible = true,
                city = Cities.Riyadh,
                problems = problems,
                missed = ExpectedAlert("Adhan", Prayer.Asr, Instant.EPOCH),
            ),
        )

        listOf(
            "Choose: Prayers with alerts",
            "Choose: City",
            "Allow: Notifications",
            "Allow: Battery",
            "Allow: Alarms and reminders",
            "Change city: Time zone",
            "Turn up: Alarm volume",
            "Open settings: An alert didn't arrive",
        ).forEach { compose.onNodeWithContentDescription(it).performClick() }

        assertEquals(problems, fixed)
    }

    @Test
    fun oneBlockedKindIsToldApart() {
        show(HealthReport(on = setOf(Prayer.Fajr), problems = listOf(AlertProblem.SomeNotifications)))

        compose.onNodeWithText("Some alerts can't show").assertExists()
        compose.onNodeWithContentDescription("Allow: Notifications").performClick()

        assertEquals(listOf(AlertProblem.SomeNotifications), fixed)
    }

    @Test
    fun adviceLeadsToTheAppsSettings() {
        var opened = false
        val phone = PhoneState(maker = PhoneMaker.Samsung, pausesUnusedApps = true)
        show(HealthReport(phone = phone), onOpenApp = { opened = true })

        compose.onNodeWithText("No prayer alerts are on.", substring = true).assertExists()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("On Samsung phones"))
        compose.onNodeWithText("On Samsung phones").performClick()

        assertTrue(opened)
    }

    @Test
    fun itNamesThePrayersThatWillAlert() {
        show(HealthReport(on = setOf(Prayer.Fajr, Prayer.Isha)))
        compose.onNodeWithText("Fajr and Isha").assertExists()
    }

    @Test
    fun withEveryAlertOffItNeverLooksFine() {
        show(HealthReport(problems = listOf(AlertProblem.NoneOn)))
        compose.onNodeWithText("None, so no adhan or prayer alert will arrive").assertExists()
        compose.onNodeWithContentDescription("Choose: Prayers with alerts").performClick()
        assertEquals(listOf(AlertProblem.NoneOn), fixed)
    }

    private fun show(report: HealthReport, onOpenApp: () -> Unit = {}) = compose.setContent {
        TawakkulTheme(ReadingMode.Light) {
            AlertHealthScreen(report, AlertHealthActions(onFix = { fixed += it }, onOpenApp = onOpenApp))
        }
    }
}
