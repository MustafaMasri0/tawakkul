package com.tawakkul.feature.reader

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.tawakkul.core.model.VerseKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w390dp-h844dp-xxhdpi")
class ReaderScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun readsEachVerseWithItsNumber() {
        compose.setContent { ReaderScreen(state = realReaderState(42), actions = ReaderActions()) }

        compose.onNodeWithContentDescription(", verse 255", substring = true).assertExists()
    }

    @Test
    fun opensContentsWithTheShownPageAndReadingPosition() {
        var opened: Pair<VerseKey, VerseKey>? = null
        val state = realReaderState(42).copy(readingPosition = VerseKey(2, 1))
        compose.setContent {
            ReaderScreen(
                state = state,
                actions = ReaderActions(onOpenContents = { shown, saved ->
                    opened =
                        shown to saved
                }),
            )
        }

        compose.onNodeWithContentDescription("Open contents", substring = true).performClick()

        assertEquals(VerseKey(2, 253) to VerseKey(2, 1), opened)
    }

    @Test
    fun tappingThePageHidesTheBars() {
        compose.setContent { ReaderScreen(state = realReaderState(42), actions = ReaderActions()) }
        compose.onNodeWithContentDescription("Search").assertIsDisplayed()

        compose.onRoot().performTouchInput { click(center) }
        compose.waitForIdle()

        assertTrue(compose.onAllNodesWithContentDescription("Search").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun offersTheWayBackAfterAJump() {
        var back: Int? = null
        val state = realReaderState(42).copy(backToPage = 7)
        compose.setContent {
            ReaderScreen(state = state, actions = ReaderActions(onBackToPageShown = { back = 7 }))
        }

        compose.onNodeWithText("Back to page 7").performClick()

        assertEquals(7, back)
    }
}
