package com.tawakkul.feature.prayer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import com.tawakkul.core.designsystem.theme.ReadingMode
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.Muezzin
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.PrayerAlerts
import com.tawakkul.core.model.PrayerSound
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowSettings

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h1200dp-xhdpi", sdk = [35])
class PrayerAlertsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val times = AlertTimes(false, LocalTime.of(17, 12), LocalTime.of(17, 22), khutbah = null, hasIqama = true)
    private val opened = mutableListOf<String>()
    private var alerts by mutableStateOf(PrayerAlerts())

    @Before
    fun useThe24HourClock() = ShadowSettings.set24HourTimeFormat(true)

    @Test
    fun onlyAnAudibleAlertOffersTheVoice() {
        show()
        compose.onNodeWithText("Adhan sound").assertDoesNotExist()
        compose.onNodeWithText("Play on silent").assertDoesNotExist()

        compose.onNodeWithText("Short").performClick()
        compose.onNodeWithText("Only the opening takbir.").assertExists()
        compose.onNodeWithText("Adhan sound").assertExists()
        compose.onNodeWithText("Play on silent").performClick()
        assertEquals(PrayerAlerts(PrayerSound.Short, playsOnSilent = true), alerts)

        compose.onNodeWithText("Silent").performClick()
        compose.onNodeWithText("Play on silent").assertDoesNotExist()
    }

    @Test
    fun theReminderMovesInFiveMinuteSteps() {
        show()
        compose.onNodeWithText("Reminder before").performClick()
        compose.onNodeWithText("Reminder before").assertIsOn()

        compose.onNodeWithContentDescription("Remind earlier").performClick()
        assertEquals(20, alerts.reminderMinutes)
        repeat(3) { compose.onNodeWithContentDescription("Remind later").performClick() }

        assertEquals(5, alerts.reminderMinutes)
        compose.onNodeWithContentDescription("Remind later").assertIsNotEnabled()
    }

    @Test
    fun withoutIqamaTimesThereIsNoIqamaReminderButTheMosqueCanBeSet() {
        show(times.copy(iqama = null, hasIqama = false))

        compose.onNodeWithText("Adhan 17:12", substring = true).assertExists()
        compose.onNodeWithText("Iqama reminder").assertDoesNotExist()

        compose.onNodeWithText("Use my mosque's time").performClick()
        compose.onNodeWithText("Adjust adhan times").performClick()
        assertEquals(listOf("iqama", "calculation"), opened)
    }

    @Test
    fun aVoiceIsChosenAndItsVolumeSet() {
        var chosen by mutableStateOf(Muezzin.Alafasy)
        val volumes = mutableListOf<Float>()
        compose.setContent {
            TawakkulTheme(ReadingMode.Light) {
                AdhanVoiceScreen(
                    state = AdhanVoiceUiState.Ready(
                        Prayer.Isha,
                        Muezzin.entries.map { VoiceRow(it, 2_000_000, isChosen = it == chosen) },
                        volume = 0.8f,
                    ),
                    onBack = {},
                    onChoose = { chosen = it },
                    onToggleSample = {},
                    onVolumeChange = { volumes += it },
                )
            }
        }

        compose.onNodeWithText("Ali Ahmed Mulla, Makkah").performClick()
        compose.onNodeWithText("Ali Ahmed Mulla, Makkah").assertIsSelected()

        compose.onNode(hasStateDescription("80%")).performSemanticsAction(SemanticsActions.SetProgress) { it(3f) }
        compose.onNode(hasStateDescription("30%")).assertExists()
        assertEquals(listOf(0.3f), volumes)
    }

    @Test
    fun aSampleSaysWhenItIsLoadingAndWhenItCannotPlay() {
        var sample by mutableStateOf(SampleState(isPlaying = true, isLoading = true))
        compose.setContent {
            TawakkulTheme(ReadingMode.Light) {
                PrayerAlertsScreen(
                    PrayerAlertsUiState.Ready(Prayer.Maghrib, times, PrayerAlerts(PrayerSound.Adhan), sample = sample),
                    PrayerAlertsActions(),
                )
            }
        }
        compose.onNodeWithContentDescription("Stop the sample").assert(hasStateDescription("Loading"))

        sample = SampleState(hasFailed = true)

        compose.onNodeWithText("The sample couldn't play", substring = true).assertExists()
        compose.onNodeWithContentDescription("Play a sample", substring = true).assertExists()
    }

    @Test
    fun theAdhkarReminderIsThereEvenWithAlertsOff() {
        alerts = PrayerAlerts()
        show()

        compose.onNodeWithText("Adhkar after prayer").performScrollTo().performClick()

        assertEquals(listOf("adhkar true"), opened)
    }

    private fun show(shown: AlertTimes = times) = compose.setContent {
        TawakkulTheme(ReadingMode.Light) {
            PrayerAlertsScreen(
                PrayerAlertsUiState.Ready(Prayer.Maghrib, shown, alerts),
                PrayerAlertsActions(
                    onSoundChange = { alerts = alerts.copy(sound = it) },
                    onPlayOnSilentChange = { alerts = alerts.copy(playsOnSilent = it) },
                    onReminderChange = { alerts = alerts.copy(reminderMinutes = if (it) 15 else null) },
                    onReminderMinutesChange = { alerts = alerts.copy(reminderMinutes = it) },
                    onIqamaReminderChange = { alerts = alerts.copy(iqamaReminder = it) },
                    onAdhkarReminderChange = { opened += "adhkar $it" },
                    onOpenIqama = { opened += "iqama" },
                    onOpenCalculation = { opened += "calculation" },
                ),
            )
        }
    }
}
