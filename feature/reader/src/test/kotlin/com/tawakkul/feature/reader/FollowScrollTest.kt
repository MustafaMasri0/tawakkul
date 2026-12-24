package com.tawakkul.feature.reader

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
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
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xxhdpi", sdk = [35])
class FollowScrollTest {
    @get:Rule
    val compose = createComposeRule()

    private var state by mutableStateOf<ReaderUiState.Ready?>(null)
    private val moved = mutableListOf<Any>()
    private val settled = mutableListOf<Int>()
    private val listened = mutableListOf<String>()

    @Test
    fun theMushafTurnsWithTheRecitation() = follows(ReadingView.Mushaf)

    @Test
    fun flowingScrollsWithTheRecitation() = follows(ReadingView.Flowing)

    @Test
    fun verseByVerseScrollsWithTheRecitation() = follows(ReadingView.VerseByVerse)

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun theLandscapeColumnScrollsToTheLine() = follows(ReadingView.Mushaf)

    @Test
    fun aHandTurnIsReportedOnce() {
        show(ReadingView.Mushaf)

        compose.onRoot().performTouchInput { swipeRight() }
        compose.waitForIdle()

        assertEquals(listOf<Any>(43), moved)
    }

    @Test
    fun scrollingAwayIsReportedButAShortScrollIsNot() {
        show(ReadingView.VerseByVerse)

        compose.onRoot().performTouchInput { swipeUp(startY = centerY, endY = centerY - 60f, durationMillis = 400) }
        compose.waitForIdle()
        assertTrue(moved.isEmpty())

        repeat(3) { compose.onRoot().performTouchInput { swipeUp() } }
        compose.waitForIdle()
        assertTrue(moved.isNotEmpty())
    }

    @Test
    fun theToolbarPlaysPausesAndResumes() {
        show(ReadingView.Mushaf, recited = null)

        compose.onNodeWithContentDescription("Play").performClick()
        recite(VerseKey(2, 255))
        compose.onNodeWithContentDescription("Pause").performClick()
        recite(VerseKey(2, 255), PlaybackStatus.Paused)
        compose.onNodeWithContentDescription("Play").performClick()
        recite(VerseKey(2, 258), PlaybackStatus.Paused, following = false)
        compose.onNodeWithContentDescription("Play").performClick()

        assertEquals(listOf("play 42", "pause", "resume", "play 42"), listened)
    }

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun inLandscapePlayContinuesTheVerseThatIsScrolledOffThePage() {
        show(ReadingView.Mushaf, recited = null)
        recite(VerseKey(2, 256), PlaybackStatus.Paused, following = false)
        assertFalse(isShown(VerseKey(2, 256)))

        compose.onNodeWithContentDescription("Play").performClick()

        assertEquals(listOf("resume"), listened)
    }

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun inLandscapeScrollingTheVerseOffThePageIsReported() {
        show(ReadingView.Mushaf)
        recite(VerseKey(2, 256))
        settled.clear()

        repeat(3) {
            compose.onRoot().performTouchInput {
                swipeDown(startY = height * 0.3f, endY = height * 0.7f, durationMillis = 1_500)
            }
        }
        compose.waitForIdle()

        assertFalse(isShown(VerseKey(2, 256)))
        assertEquals(PAGE, settled.last())
    }

    @Test
    fun openingThePageReportsNothing() {
        show(ReadingView.Mushaf, recited = null)

        assertEquals(emptyList<Int>(), settled)
    }

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun openingInLandscapeReportsNothing() {
        show(ReadingView.Mushaf, recited = null)

        assertEquals(emptyList<Int>(), settled)
    }

    @Test
    fun switchingToFlowingKeepsFollowing() {
        show(ReadingView.VerseByVerse, recited = null)

        checkNotNull(state).pages.getValue(PAGE).page.verses.forEach { verse ->
            recite(verse)
            state = state?.copy(anchor = verse)
            switchTo(ReadingView.Flowing)
            assertTrue("$verse is not on screen", isShown(verse))
            switchTo(ReadingView.VerseByVerse)
        }

        assertEquals(emptyList<Any>(), moved)
    }

    @Test
    fun theChipShowsOnlyWhileNotFollowing() {
        show(ReadingView.Mushaf)
        compose.onNodeWithText(CHIP).assertDoesNotExist()

        recite(VerseKey(2, 255), following = false)
        compose.onNodeWithText(CHIP).performClick()

        assertEquals(listOf("back"), listened)
    }

    @Test
    fun thePillSaysWhatIsPlayingOrMissing() {
        show(ReadingView.Mushaf)
        compose.onNodeWithContentDescription("Al-Baqarah 253. Open the player").assertExists()

        recite(VerseKey(2, 254), PlaybackStatus.Waiting)
        compose.onNodeWithContentDescription("Waiting for internet. Open the player").assertExists()
        compose.onNodeWithContentDescription("Pause").assertExists()
    }

    private fun follows(view: ReadingView) {
        show(view)
        listOf(VerseKey(2, 254), VerseKey(2, 256), VerseKey(2, 257), VerseKey(2, 258)).forEach { verse ->
            recite(verse)
            assertTrue("$verse is not on screen in $view", isShown(verse))
        }
        assertEquals(emptyList<Any>(), moved)
    }

    private fun isShown(verse: VerseKey): Boolean {
        val screen = compose.onRoot().fetchSemanticsNode().boundsInRoot
        val end = "verse ${verse.ayah}"
        return compose.onAllNodes(hasContentDescription(end, substring = true, ignoreCase = true))
            .fetchSemanticsNodes()
            .filter { node ->
                node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().any { it.endsWith(end, true) }
            }
            .any { it.boundsInRoot.overlaps(screen) && it.boundsInRoot.height > 0f }
    }

    private fun show(view: ReadingView, recited: VerseKey? = VerseKey(2, 253)) {
        val ready = realReaderState(PAGE, ReadingSettings(view = view))
        state = if (recited == null) ready else ready.reciting(recited)
        compose.setContent {
            ReaderScreen(
                state = checkNotNull(state),
                actions = ReaderActions(
                    onPageSettled = { page ->
                        settled += page
                        if (page != state?.page) moved += page
                    },
                    onVerseSettled = { moved += it },
                    listening = ListeningActions(
                        onPlay = { page, _ -> listened += "play $page" },
                        onPause = { listened += "pause" },
                        onResume = { listened += "resume" },
                        onBackToRecitation = { listened += "back" },
                    ),
                ),
            )
        }
        compose.waitForIdle()
    }

    private fun switchTo(view: ReadingView) {
        state = state?.run { copy(settings = settings.copy(view = view)) }
        compose.waitForIdle()
    }

    private fun recite(verse: VerseKey, status: PlaybackStatus = PlaybackStatus.Playing, following: Boolean = true) {
        val current = checkNotNull(state).reciting(verse, status, following)
        val page = checkNotNull(current.recitation).spot.verse.page
        state = if (following) current.copy(page = page) else current
        compose.waitForIdle()
    }

    private companion object {
        const val PAGE = 42
        const val LANDSCAPE = "w844dp-h390dp-land-xxhdpi"
        const val CHIP = "Back to the recitation"
    }
}
