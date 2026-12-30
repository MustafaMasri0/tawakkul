package com.tawakkul.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.prayertimes.Calculation
import com.tawakkul.core.prayertimes.City
import com.tawakkul.core.testing.Cities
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
@Config(qualifiers = "w390dp-h844dp-xxhdpi", sdk = [35])
class SettingsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var opened = false
    private var alertActions = AlertActions()

    @Test
    fun leadsToTheRecitersAndDownloads() {
        show(savedSurahs = 12)

        compose.onNodeWithText("Mahmoud Khalil Al-Husary · 12 of 114 surahs").assertExists()
        compose.onNodeWithText("Reciters and downloads").performClick()

        assertTrue(opened)
    }

    @Test
    fun creditsEveryReciter() {
        show(savedSurahs = 0)

        compose.onNode(hasScrollAction()).performScrollToNode(
            hasText("Mishary Rashid Alafasy", substring = true) and hasText("quranicaudio.com", substring = true),
        )
    }

    @Test
    fun creditsHisnAlMuslimAndItsEditions() {
        show(savedSurahs = 0)

        compose.onNode(hasScrollAction()).performScrollToNode(
            listOf("al-Qahtani", "IslamHouse.com", "2522", "5.0", "وقف لله تعالى")
                .map { hasText(it, substring = true) }
                .reduce { all, one -> all and one },
        )
    }

    @Test
    fun saysWhereTheIqamaComesFrom() {
        var prayer by mutableStateOf<PrayerSummary?>(null)
        compose.setContent { Settings(savedSurahs = 0, prayer = prayer) }
        val scroll = compose.onNode(hasScrollAction())
        scroll.performScrollToNode(hasText("Iqama times"))
        compose.onAllNodesWithText("No city yet").assertCountEquals(2)

        fun summary(city: City, iqama: IqamaOrigin) = PrayerSummary(city, Calculation.forCountry(city.country), iqama)
        listOf(
            summary(Cities.Riyadh, IqamaOrigin.Country) to "Country default · Saudi Arabia",
            summary(Cities.Amman, IqamaOrigin.None) to "No published times in Jordan",
            summary(Cities.Riyadh.copy(country = ""), IqamaOrigin.None) to "No published times",
            summary(Cities.Amman, IqamaOrigin.Mosque) to "My mosque's times",
        ).forEach { (summary, detail) ->
            prayer = summary
            compose.onNodeWithText(detail).assertExists()
        }
        compose.onNodeWithText("Amman · Muslim World League · Shafi'i Asr").assertExists()
    }

    @Test
    fun saysHowTheAlertsAreDoing() {
        val chosen = mutableListOf<String>()
        alertActions = AlertActions(
            onOpenSilentMode = { chosen += "silent mode" },
            onCountdownChange = { chosen += "countdown $it" },
            onOpenHealth = { chosen += "health" },
        )
        var alerts by mutableStateOf(AlertSummary())
        compose.setContent { Settings(savedSurahs = 0, prayer = null, alerts = alerts) }
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Notification health check"))
        listOf("Automatic silent mode", "Next prayer in notifications", "Notification health check").forEach {
            compose.onNodeWithText(it).performClick()
        }
        assertEquals(listOf("silent mode", "countdown true", "health"), chosen)
        listOf("Off", "No alerts are on").forEach { compose.onNodeWithText(it).assertExists() }

        alerts = AlertSummary(silentMinutes = 25, maySilence = false, health = AlertsHealth.Blocked)
        listOf("Needs your permission", "Some alerts may not arrive").forEach {
            compose.onNodeWithText(it).assertExists()
        }

        alerts = AlertSummary(silentMinutes = 25, health = AlertsHealth.Fine)
        listOf("25\u00A0min", "All alerts can ring on time").forEach { compose.onNodeWithText(it).assertExists() }
    }

    private fun show(savedSurahs: Int) = compose.setContent { Settings(savedSurahs, prayer = null) }

    @Composable
    private fun Settings(savedSurahs: Int, prayer: PrayerSummary?, alerts: AlertSummary = AlertSummary()) {
        SettingsScreen(
            state = SettingsUiState.Ready(ReadingSettings(), Recitation.Husary, savedSurahs, prayer, alerts),
            onBack = {},
            onKeepScreenOnChange = {},
            onVolumeKeysTurnPagesChange = {},
            onOpenDownloads = { opened = true },
            onOpenCalculation = {},
            onOpenIqama = {},
            onOpenAdhkar = { opened = true },
            alerts = alertActions,
        )
    }
}
