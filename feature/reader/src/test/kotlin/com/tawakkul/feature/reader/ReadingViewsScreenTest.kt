package com.tawakkul.feature.reader

import android.app.Application
import android.content.ClipboardManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipeWithVelocity
import androidx.core.content.getSystemService
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.model.ReadingView
import com.tawakkul.core.model.VerseKey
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
class ReadingViewsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val settled = mutableListOf<VerseKey>()
    private var state by mutableStateOf<ReaderUiState.Ready?>(null)

    @Test
    fun flowingOpensOnTheAnchorVerseWithoutMovingThePosition() {
        show(ReadingView.Flowing)

        assertAtTheTop(AYAT_AL_KURSI)
        assertTrue(settled.isEmpty())
    }

    @Test
    fun verseByVerseOpensOnTheAnchorVerse() {
        show(ReadingView.VerseByVerse)

        compose.onNodeWithContentDescription("More for Al-Baqarah 255").assertIsDisplayed()
        assertAtTheTop(AYAT_AL_KURSI)
        assertTrue(settled.isEmpty())
    }

    @Test
    fun switchingBetweenTheViewsStaysOnTheVerse() {
        show(ReadingView.Flowing)

        listOf(ReadingView.VerseByVerse, ReadingView.Flowing, ReadingView.VerseByVerse).forEach { view ->
            change { it.copy(view = view) }
            assertAtTheTop(AYAT_AL_KURSI)
        }
        assertTrue(settled.isEmpty())
    }

    @Test
    fun changingTheTextSizeStaysOnTheVerse() {
        listOf(ReadingView.Flowing, ReadingView.VerseByVerse).forEach { view ->
            show(view)
            listOf(48, 24, 40).forEach { size ->
                change { it.copy(textSize = size) }
                assertAtTheTop(AYAT_AL_KURSI)
            }
        }
    }

    @Test
    fun scrollingReportsTheVerseItStopsOn() {
        listOf(ReadingView.Flowing, ReadingView.VerseByVerse).forEach { view ->
            settled.clear()
            show(view)

            compose.onRoot().performTouchInput { swipeWithVelocity(bottomCenter, topCenter, endVelocity = 0f) }
            compose.waitForIdle()

            assertTrue("$view $settled", settled.isNotEmpty())
            assertTrue("$view $settled", settled.last().ayah in 255..260)
        }
    }

    @Test
    fun pinchingOutMakesTheTextLarger() {
        var size = 0
        show(ReadingView.Flowing, ReaderActions(reading = ReadingActions(onTextSizeChange = { size = it })))

        compose.onRoot().performTouchInput {
            pinch(
                start0 = center - Offset(100f, 0f),
                end0 = center - Offset(140f, 0f),
                start1 = center + Offset(100f, 0f),
                end1 = center + Offset(140f, 0f),
            )
        }

        assertTrue("$size", size in 40..48)
    }

    @Test
    fun verseByVerseBookmarksAndOpensTheActionsOfAVerse() {
        val bookmarked = mutableListOf<VerseKey>()
        val selected = mutableListOf<VerseKey>()
        show(
            ReadingView.VerseByVerse,
            ReaderActions(onToggleVerseBookmark = bookmarked::add, onSelectVerse = selected::add),
        )

        compose.onNodeWithContentDescription("Bookmark Al-Baqarah 255").performClick()
        compose.onNodeWithContentDescription("More for Al-Baqarah 255").performClick()

        assertEquals(listOf(AYAT_AL_KURSI), bookmarked)
        assertEquals(listOf(AYAT_AL_KURSI), selected)
    }

    @Test
    fun verseByVerseCopiesTheTranslationToo() {
        show(ReadingView.VerseByVerse)

        val node = compose.onNodeWithContentDescription(", verse 255", substring = true).fetchSemanticsNode()
        compose.runOnUiThread {
            node.config[SemanticsActions.CustomActions].first { it.label == "Copy" }.action()
        }

        val manager = ApplicationProvider.getApplicationContext<Application>().getSystemService<ClipboardManager>()
        val clip = manager?.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
        assertTrue(clip.contains("﴾ [Al-Baqarah 2:255]\n\nAllāh - there is no deity except Him"))
    }

    @Test
    fun theSheetSwitchesTheView() {
        var view: ReadingView? = null
        show(ReadingView.Mushaf, ReaderActions(reading = ReadingActions(onViewChange = { view = it })))
        compose.onNodeWithContentDescription("Reading view and text size").performClick()

        compose.onNodeWithText("Verse by verse").performClick()

        assertEquals(ReadingView.VerseByVerse, view)
    }

    @Test
    fun theSizeControlsAreOffInTheMushafView() {
        show(ReadingView.Mushaf)
        compose.onNodeWithContentDescription("Reading view and text size").performClick()

        compose.onNodeWithContentDescription("Larger text").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Text size").assertIsNotEnabled()
        compose.onNodeWithText("Relaxed").assertIsNotEnabled()
    }

    @Test
    fun quickTapsOnLargerTextAddUp() {
        val sizes = mutableListOf<Int>()
        show(ReadingView.Flowing, ReaderActions(reading = ReadingActions(onTextSizeChange = sizes::add)))
        compose.onNodeWithContentDescription("Reading view and text size").performClick()

        repeat(2) { compose.onNodeWithContentDescription("Larger text").performClick() }

        assertEquals(listOf(36, 40), sizes)
    }

    @Test
    fun shrinkingTheTextDeepInALongVerseStaysInIt() {
        val debt = VerseKey(2, 282)
        val large = ReadingSettings(view = ReadingView.VerseByVerse, textSize = 48)
        state = realReaderState(48, large).copy(shown = debt, anchor = debt)
        compose.setContent { state?.let { ReaderScreen(state = it, actions = ReaderActions()) } }
        repeat(3) {
            compose.onRoot().performTouchInput { swipeWithVelocity(bottomCenter, topCenter, endVelocity = 0f) }
        }

        state = state?.copy(settings = large.copy(textSize = 24))
        compose.waitForIdle()

        val verse = compose.onNodeWithContentDescription(", verse 282", substring = true).fetchSemanticsNode()
        assertTrue("${verse.positionInRoot}", verse.positionInRoot.y < 0)
        assertTrue(
            compose.onNodeWithContentDescription("More for Al-Baqarah 283").fetchSemanticsNode().positionInRoot.y > 480,
        )
    }

    @Test
    fun theSheetChangesTheTextSettings() {
        var size = 0
        var numbers: Boolean? = null
        val reading = ReadingActions(onTextSizeChange = { size = it }, onPageNumbersChange = { numbers = it })
        show(ReadingView.Flowing, ReaderActions(reading = reading))
        compose.onNodeWithContentDescription("Reading view and text size").performClick()

        compose.onNodeWithContentDescription("Larger text").performClick()
        compose.onNodeWithText("Page numbers").performScrollTo().performClick()

        assertEquals(36, size)
        assertEquals(false, numbers)
    }

    private var shown = false

    private fun show(view: ReadingView, actions: ReaderActions = ReaderActions(onVerseSettled = settled::add)) {
        state = realReaderState(42, ReadingSettings(view = view)).copy(
            shown = AYAT_AL_KURSI,
            anchor = AYAT_AL_KURSI,
        )
        if (!shown) compose.setContent { state?.let { ReaderScreen(state = it, actions = actions) } }
        shown = true
        compose.waitForIdle()
    }

    private fun change(settings: (ReadingSettings) -> ReadingSettings) {
        val view = settings(checkNotNull(state).settings)
        state = realReaderState(42, view).copy(shown = AYAT_AL_KURSI, anchor = AYAT_AL_KURSI)
        compose.waitForIdle()
    }

    private fun assertAtTheTop(verse: VerseKey) {
        val top = compose.onNodeWithContentDescription(", verse ${verse.ayah}", substring = true)
            .fetchSemanticsNode().positionInRoot.y
        val density = 3
        assertTrue("$verse is at ${top / density}dp", top / density in 60f..160f)
    }

    private companion object {
        val AYAT_AL_KURSI = VerseKey(2, 255)
    }
}
