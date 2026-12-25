package com.tawakkul.feature.settings

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.model.ReadingSettings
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

    private fun show(savedSurahs: Int) = compose.setContent {
        SettingsScreen(
            state = SettingsUiState.Ready(ReadingSettings(), Recitation.Husary, savedSurahs),
            onBack = {},
            onKeepScreenOnChange = {},
            onVolumeKeysTurnPagesChange = {},
            onOpenDownloads = { opened = true },
        )
    }
}
