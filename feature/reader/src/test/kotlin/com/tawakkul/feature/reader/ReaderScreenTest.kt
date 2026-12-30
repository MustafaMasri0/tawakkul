package com.tawakkul.feature.reader

import android.app.Application
import android.content.ClipboardManager
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.core.content.IntentCompat
import androidx.core.content.getSystemService
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.navigation.AdhkarSetRoute
import com.tawakkul.core.navigation.LiveState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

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
        var back = false
        val state = realReaderState(42).copy(backTo = verseOn(7, VerseKey(2, 38)))
        compose.setContent {
            ReaderScreen(state = state, actions = ReaderActions(onBackShown = { back = true }))
        }

        compose.onNodeWithText("Back to page 7").performClick()

        assertTrue(back)
    }

    @Test
    fun thePillOpensTheAdhkarOrPutsThemAside() {
        val evening = LiveState.Adhkar(AdhkarSet.Evening, said = 14, size = 22)
        val done = mutableListOf<Any>()
        compose.setContent {
            ReaderScreen(
                state = realReaderState(42).copy(liveState = evening),
                actions = ReaderActions(onOpen = { done += it }, onDismissLiveState = { done += it }),
            )
        }
        compose.onNodeWithText("Evening · 14 of 22").performClick()
        compose.onNodeWithText("Evening · 14 of 22").performTouchInput { longClick(center) }
        compose.onNodeWithText("Not now").performClick()

        assertEquals(listOf(AdhkarSetRoute(AdhkarSet.Evening), evening), done)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "w360dp-h740dp-xhdpi", sdk = [35])
    fun thePillShowsTheWholeCountOnASmallPhone() {
        var live by mutableStateOf(LiveState.Adhkar(AdhkarSet.AfterPrayer, said = 12, size = 13))
        compose.setContent {
            ReaderScreen(state = realReaderState(42).copy(liveState = live), actions = ReaderActions())
        }
        assertFits("After prayer · 12 of 13")

        live = LiveState.Adhkar(AdhkarSet.Sleep, said = 12, size = 15)

        assertFits("Before sleep · 12 of 15")
    }

    private fun assertFits(label: String) {
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(label, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertFalse(layouts.single().isLineEllipsized(0))
    }

    @Test
    fun longPressingAVerseSelectsIt() {
        var selected: VerseKey? = null
        compose.setContent {
            ReaderScreen(state = realReaderState(42), actions = ReaderActions(onSelectVerse = { selected = it }))
        }

        compose.onNodeWithContentDescription(", verse 255", substring = true).performTouchInput { longClick(center) }

        assertEquals(VerseKey(2, 255), selected)
    }

    @Test
    fun theToolbarBookmarkTogglesThePageOnScreen() {
        var toggled: Int? = null
        compose.setContent {
            ReaderScreen(
                state = realReaderState(42),
                actions = ReaderActions(onTogglePageBookmark = { toggled = it }),
            )
        }

        compose.onNodeWithContentDescription("Bookmark this page").assertIsOff().performClick()

        assertEquals(42, toggled)
    }

    @Test
    fun aSavedPageShowsAFilledBookmark() {
        compose.setContent {
            ReaderScreen(
                state = realReaderState(42).copy(bookmarkedPages = setOf(VerseKey(2, 253))),
                actions = ReaderActions(),
            )
        }

        compose.onNodeWithContentDescription("Bookmark this page").assertIsOn()
    }

    @Test
    fun theSheetCopiesTheVerseWithItsReference() {
        var cleared = false
        val selection = realSelection(VerseKey(2, 255))
        val state = realReaderState(42).copy(selection = selection)
        compose.setContent {
            ReaderScreen(state = state, actions = ReaderActions(onClearSelection = { cleared = true }))
        }

        compose.onNodeWithText("Copy").performClick()

        assertEquals("﴿${selection.verses.single().textUthmani}﴾ [Al-Baqarah 2:255]", clipboard())
        assertTrue(cleared)
    }

    @Test
    fun theSheetSharesTheSameText() {
        val state = realReaderState(42).copy(selection = realSelection(VerseKey(2, 255)))
        compose.setContent { ReaderScreen(state = state, actions = ReaderActions()) }

        compose.onNodeWithText("Share").performClick()

        val chooser = shadowOf(ApplicationProvider.getApplicationContext<Application>()).nextStartedActivity
        val send = IntentCompat.getParcelableExtra(chooser, Intent.EXTRA_INTENT, Intent::class.java)
        assertEquals(Intent.ACTION_SEND, send?.action)
        assertTrue(send?.getStringExtra(Intent.EXTRA_TEXT).orEmpty().endsWith("[Al-Baqarah 2:255]"))
    }

    @Test
    fun theSheetBookmarksTheVerse() {
        var bookmarked: VerseKey? = null
        val state = realReaderState(42).copy(selection = realSelection(VerseKey(2, 255)))
        compose.setContent {
            ReaderScreen(state = state, actions = ReaderActions(onToggleVerseBookmark = { bookmarked = it }))
        }

        compose.onNodeWithText("Bookmark").performClick()

        assertEquals(VerseKey(2, 255), bookmarked)
    }

    @Test
    fun theWordUnderASheetIconWorksToo() {
        var bookmarked: VerseKey? = null
        val state = realReaderState(42).copy(selection = realSelection(VerseKey(2, 255)))
        compose.setContent {
            ReaderScreen(state = state, actions = ReaderActions(onToggleVerseBookmark = { bookmarked = it }))
        }

        compose.onNodeWithText("Bookmark", useUnmergedTree = true).performTouchInput { click(center) }
        assertEquals(VerseKey(2, 255), bookmarked)
        compose.onNodeWithText("Copy", useUnmergedTree = true).performTouchInput { click(center) }

        assertTrue(clipboard().endsWith("[Al-Baqarah 2:255]"))
    }

    @Test
    fun severalSelectedVersesCopyAsOneBlock() {
        val selection = realSelection(VerseKey(2, 255), VerseKey(2, 256), VerseKey(2, 257), extending = true)
        compose.setContent {
            ReaderScreen(state = realReaderState(42).copy(selection = selection), actions = ReaderActions())
        }

        compose.onNodeWithText("3 verses selected").assertIsDisplayed()
        compose.onNodeWithContentDescription("Copy").performClick()

        val clip = clipboard()
        assertTrue(clip.contains("(٢٥٥) "))
        assertTrue(clip.endsWith("(٢٥٧)﴾ [Al-Baqarah 2:255–257]"))
    }

    @Test
    fun talkBackOffersBookmarkCopyAndShareOnEachVerse() {
        compose.setContent {
            ReaderScreen(
                state = realReaderState(42).copy(bookmarkedVerses = setOf(VerseKey(2, 255))),
                actions = ReaderActions(),
            )
        }

        val node = compose.onNodeWithContentDescription(", verse 255", substring = true).fetchSemanticsNode()
        val labels = node.config[SemanticsActions.CustomActions].map { it.label }
        assertTrue(labels.containsAll(listOf("Remove bookmark", "Copy", "Share")))
    }

    @Test
    fun talkBackRelabelsTheBookmarkActionOnceTheVerseIsSaved() {
        var state by mutableStateOf(realReaderState(42))
        compose.setContent { ReaderScreen(state = state, actions = ReaderActions()) }
        val verse = compose.onNodeWithContentDescription(", verse 255", substring = true)
        assertTrue(verse.fetchSemanticsNode().config[SemanticsActions.CustomActions].any { it.label == "Bookmark" })

        state = state.copy(bookmarkedVerses = setOf(VerseKey(2, 255)))
        compose.waitForIdle()

        val labels = verse.fetchSemanticsNode().config[SemanticsActions.CustomActions].map { it.label }
        assertTrue("Remove bookmark" in labels)
    }

    private fun clipboard(): String {
        val manager = ApplicationProvider.getApplicationContext<Application>().getSystemService<ClipboardManager>()
        return manager?.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
    }
}
