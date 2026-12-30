package com.tawakkul.feature.adhkar

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.AdhkarReminder
import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.testing.Cities
import com.tawakkul.core.testing.FakeAdhkarSettingsRepository
import com.tawakkul.core.testing.FakePlaceRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h1400dp-xhdpi", sdk = [35])
class AdhkarSettingsTest {
    @get:Rule
    val compose = createComposeRule()

    private val settings = FakeAdhkarSettingsRepository()
    private val places = FakePlaceRepository(Place(Cities.Riyadh, Cities.Riyadh.coordinates, chosenByHand = true))
    private val viewModel by lazy { AdhkarSettingsViewModel(settings, places) }

    @Test
    fun morningAndEveningAreOnAndTheRestCanBeAdded() {
        show()
        compose.onNode(switch("Morning adhkar")).assertIsOn()
        compose.onNode(switch("After Dhuhr")).assertIsOff().performClick()
        compose.onNode(switch("Morning adhkar")).performClick()

        assertEquals(setOf(AdhkarReminder.Evening, AdhkarReminder.AfterDhuhr), settings.settings.value.reminders)
        compose.onNode(switch("After Dhuhr")).assertIsOn()
    }

    @Test
    fun withoutNotificationsTheDefaultsShowOffUntilOneIsChosen() {
        viewModel.onNotificationsAllowed(false)
        show()
        compose.onNode(switch("Morning adhkar")).assertIsOff()
        compose.onNodeWithText("Reminders can't show").assertDoesNotExist()

        compose.onNode(switch("Morning adhkar")).performClick()

        compose.onNode(switch("Morning adhkar")).assertIsOn()
        compose.onNodeWithText("Reminders can't show").assertExists()
        assertEquals(setOf(AdhkarReminder.Morning), settings.settings.value.reminders)
    }

    @Test
    fun anAcceptedSleepReminderShowsAndStaysWithoutNotifications() {
        viewModel.onNotificationsAllowed(false)
        settings.settings.value = settings.settings.value.answeringSleep(yes = true)
        show()
        compose.onNode(switch("Every night")).assertIsOn()
        compose.onNodeWithText("Reminders can't show").assertExists()

        compose.onNode(switch("Morning adhkar")).performClick()

        assertEquals(setOf(AdhkarReminder.Sleep, AdhkarReminder.Morning), settings.settings.value.reminders)
    }

    @Test
    fun theBedtimeCanBeChangedOnceItIsOn() {
        show()
        compose.onNodeWithText("Bedtime reminder").assertDoesNotExist()
        compose.onNode(switch("Every night")).performClick()

        compose.onNodeWithText("Bedtime reminder").performClick()
        compose.onNodeWithText("Save").performClick()

        assertEquals(AdhkarSettings.SleepTime, settings.settings.value.sleepTime)
        compose.onNodeWithText("Save").assertDoesNotExist()
    }

    @Test
    fun theBedtimeTitleSitsAtTheStartInArabic() {
        settings.settings.value = settings.settings.value.answeringSleep(yes = true)
        show(LayoutDirection.Rtl)
        compose.onNodeWithText("Bedtime reminder").performClick()

        val title = compose.onNode(hasText("Bedtime reminder") and hasAnyAncestor(isDialog()))
            .fetchSemanticsNode().boundsInRoot
        val dialog = compose.onNode(isDialog()).fetchSemanticsNode().boundsInRoot
        assertTrue(dialog.right - title.right <= title.left - dialog.left)
    }

    @Test
    fun withoutACityItSaysWhatIsMissing() {
        places.place.value = null
        show()

        compose.onNodeWithText("Reminders need your city").assertExists()
    }

    @Test
    fun vibrationCanBeTurnedOff() {
        show()

        compose.onNode(switch("Vibration")).performClick()

        assertFalse(settings.settings.value.vibration)
    }

    private fun switch(text: String) = isToggleable() and hasText(text)

    private fun show(direction: LayoutDirection = LayoutDirection.Ltr) = compose.setContent {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            TawakkulTheme {
                AdhkarSettingsScreen(
                    viewModel.uiState.collectAsStateWithLifecycle().value,
                    AdhkarSettingsActions(
                        onReminderChange = viewModel::onReminderChange,
                        onSettingsChange = viewModel::onSettingsChange,
                    ),
                )
            }
        }
    }
}
