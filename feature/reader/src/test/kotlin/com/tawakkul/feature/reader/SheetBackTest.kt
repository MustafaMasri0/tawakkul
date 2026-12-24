package com.tawakkul.feature.reader

import androidx.activity.BackEventCompat
import androidx.activity.ComponentDialog
import androidx.activity.OnBackPressedDispatcher
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.tawakkul.core.model.VerseKey
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xxhdpi", sdk = [35])
class SheetBackTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun backClosesTheReadingSheetAtAnyPointWhileItOpens() {
        compose.setContent { ReaderScreen(state = realReaderState(42), actions = ReaderActions()) }

        assertBackAlwaysCloses("Page colour") {
            compose.onNodeWithContentDescription("Reading view and text size").performClick()
        }
    }

    @Test
    fun backClosesTheVerseActionsAtAnyPointWhileTheyOpen() {
        val selection = realSelection(VerseKey(2, 255))
        var state by mutableStateOf(realReaderState(42))
        val actions = ReaderActions(onClearSelection = { state = state.copy(selection = null) })
        compose.setContent { ReaderScreen(state = state, actions = actions) }

        assertBackAlwaysCloses("Select more") {
            compose.runOnIdle { state = state.copy(selection = selection) }
        }
    }

    @Test
    fun aBackGestureStartedWhileTheSheetOpensClosesIt() {
        compose.setContent { ReaderScreen(state = realReaderState(42), actions = ReaderActions()) }
        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription("Reading view and text size").performClick()
        compose.mainClock.advanceTimeUntil { isShown("Page colour") }

        val edge = BackEventCompat(0f, 0f, 0f, BackEventCompat.EDGE_LEFT)
        onSheetBack { dispatchOnBackStarted(edge) }
        compose.mainClock.advanceTimeBy(OPENING)
        onSheetBack { onBackPressed() }
        compose.mainClock.autoAdvance = true

        compose.waitForIdle()
        assertFalse(isShown("Page colour"))
    }

    private fun assertBackAlwaysCloses(content: String, open: () -> Unit) {
        for (time in 0..OPENING step FRAME) {
            compose.mainClock.autoAdvance = false
            open()
            compose.mainClock.advanceTimeUntil { isShown(content) }
            compose.mainClock.advanceTimeBy(time)
            onSheetBack { onBackPressed() }
            compose.mainClock.autoAdvance = true
            compose.waitForIdle()
            assertFalse("Still open after Back at $time ms", isShown(content))
        }
    }

    private fun onSheetBack(press: OnBackPressedDispatcher.() -> Unit) = compose.runOnUiThread {
        (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.press()
    }

    private fun isShown(content: String) = compose.onAllNodesWithText(content).fetchSemanticsNodes().isNotEmpty()

    private companion object {
        const val FRAME = 16L
        const val OPENING = 480L
    }
}
