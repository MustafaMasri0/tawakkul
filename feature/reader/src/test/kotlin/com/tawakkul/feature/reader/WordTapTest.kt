package com.tawakkul.feature.reader

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import com.tawakkul.core.audio.PlaybackStatus
import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.model.ReadingView
import com.tawakkul.core.model.VerseKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xxhdpi", sdk = [35])
class WordTapTest(private val view: ReadingView) {
    @get:Rule
    val compose = createComposeRule()

    private val tapped = mutableListOf<Pair<VerseKey, Int>>()
    private var state by mutableStateOf<ReaderUiState.Ready?>(null)

    @Test
    fun tappingAWordMovesTheRecitationAndKeepsTheBars() {
        show { reciting(VERSE, word = 1) }

        tapVerse()

        assertEquals(VERSE, tapped.single().first)
        assertTrue(barsShown())
    }

    @Test
    fun tappingAnEmptyAreaHidesTheBars() {
        show { reciting(VERSE, word = 1) }

        tapMargin()

        assertTrue(tapped.isEmpty())
        assertFalse(barsShown())
    }

    @Test
    fun withTheBarsHiddenAnyTapOnlyBringsThemBack() {
        show { reciting(VERSE, word = 1) }
        tapMargin()

        tapVerse()

        assertTrue(tapped.isEmpty())
        assertTrue(barsShown())
    }

    @Test
    fun aPausedRecitationLeavesWordTapsToTheBars() {
        show { reciting(VERSE, PlaybackStatus.Paused, word = 1) }

        tapVerse()

        assertTrue(tapped.isEmpty())
        assertFalse(barsShown())
    }

    @Test
    fun aRecitationWithoutTimingsLeavesWordTapsToTheBars() {
        show { reciting(VERSE) }

        tapVerse()

        assertTrue(tapped.isEmpty())
        assertFalse(barsShown())
    }

    private fun show(recitation: ReaderUiState.Ready.() -> ReaderUiState.Ready) {
        state = realReaderState(42, ReadingSettings(view = view)).copy(anchor = VERSE).recitation()
        val listening = ListeningActions(onTapWord = { verse, word -> tapped += verse to word })
        compose.setContent {
            state?.let { ReaderScreen(state = it, actions = ReaderActions(listening = listening)) }
        }
        compose.waitForIdle()
    }

    private fun tapVerse() {
        compose.onNodeWithContentDescription(", verse 254", substring = true).performTouchInput { click(center) }
        compose.waitForIdle()
    }

    private fun tapMargin() {
        compose.onRoot().performTouchInput { click(Offset(2f, centerY)) }
        compose.waitForIdle()
    }

    private fun barsShown() = compose.onAllNodesWithContentDescription("Search").fetchSemanticsNodes().isNotEmpty()

    companion object {
        private val VERSE = VerseKey(2, 254)

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun views() = ReadingView.entries.map { arrayOf<Any>(it) }
    }
}
