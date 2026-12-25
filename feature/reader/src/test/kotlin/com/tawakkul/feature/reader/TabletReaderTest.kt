package com.tawakkul.feature.reader

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.audio.PlaybackStatus
import com.tawakkul.core.designsystem.layout.WindowLayout
import com.tawakkul.core.designsystem.layout.windowLayoutFor
import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.model.ReadingView
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.navigation.HubRoute
import com.tawakkul.core.navigation.PlayerRoute
import com.tawakkul.core.navigation.ReaderRoute
import com.tawakkul.core.navigation.SearchRoute
import com.tawakkul.core.navigation.SidePanel
import kotlinx.coroutines.flow.MutableSharedFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w1280dp-h800dp-land-mdpi", sdk = [35])
class TabletReaderTest {
    @get:Rule
    val compose = createComposeRule()

    private var shown: ReaderUiState.Ready? by mutableStateOf(null)
    private val abandoned = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val opened = mutableListOf<String>()

    @Test
    fun picksTheLayoutFromTheWindow() {
        val layouts = mapOf(
            DpSize(390.dp, 844.dp) to WindowLayout.Compact,
            DpSize(915.dp, 412.dp) to WindowLayout.Compact,
            DpSize(1280.dp, 800.dp) to WindowLayout.SidePanel,
            DpSize(841.dp, 701.dp) to WindowLayout.SidePanel,
            DpSize(800.dp, 1280.dp) to WindowLayout.BottomSheet,
            DpSize(673.dp, 841.dp) to WindowLayout.BottomSheet,
        )

        layouts.forEach { (window, layout) -> assertEquals("$window", layout, windowLayoutFor(window)) }
    }

    @Test
    fun landscapeShowsTheOddPageOnTheRight() {
        show(realReaderState(42))

        assertTrue(verse(249).centreX > WIDTH / 2)
        assertTrue(verse(255).centreX < WIDTH / 2)
        compose.onNodeWithContentDescription("pages 41–42, 7 pages left", substring = true).assertExists()
    }

    @Test
    fun theBarsNeverCoverTheText() {
        show(realReaderState(42))
        val bar = compose.onNodeWithContentDescription("Open contents", substring = true).fetchSemanticsNode()
        val toolbar = compose.onNodeWithContentDescription("Bookmark this page").fetchSemanticsNode()
        val barBottom = bar.boundsInRoot.bottom
        val verses = verses()

        assertTrue(verses.all { it.boundsInRoot.top >= barBottom })
        assertTrue(verses.all { it.boundsInRoot.bottom <= toolbar.boundsInRoot.top })
    }

    @Test
    fun hidingTheBarsEnlargesThePages() {
        show(realReaderState(42))
        val before = verse(255).boundsInRoot.width

        compose.onNodeWithContentDescription(", verse 255", substring = true).performTouchInput { click(center) }
        compose.waitForIdle()

        assertTrue(verse(255).boundsInRoot.width > before)
    }

    @Test
    fun bothPagesFitBesideThePanelWithTheBarsHidden() {
        val panel = SidePanel(mutableListOf(ReaderRoute(), HubRoute))
        show(realReaderState(42), panel = panel)

        compose.onNodeWithContentDescription(", verse 255", substring = true).performTouchInput { click(center) }
        compose.waitForIdle()

        val pages = verses().filter { it.boundsInRoot.left < WIDTH - PANEL }
        assertTrue(pages.all { it.boundsInRoot.left >= 0 && it.boundsInRoot.right <= WIDTH - PANEL })
    }

    @Test
    fun turningMovesTwoPages() {
        val settled = mutableListOf<Int>()
        show(realReaderState(42), ReaderActions(onPageSettled = settled::add))

        compose.onRoot().performTouchInput { swipeRight() }
        compose.waitForIdle()

        assertEquals(listOf(43), settled)
    }

    @Test
    fun theBookmarkCoversBothPages() {
        val toggled = mutableListOf<Int>()
        val state = realReaderState(42).copy(bookmarkedPages = setOf(VerseKey(2, 249)))
        show(state, ReaderActions(onTogglePageBookmark = toggled::add))

        compose.onNodeWithContentDescription("Bookmark this page").assertIsOn().performClick()

        assertEquals(listOf(41), toggled)
    }

    @Test
    fun scrollingViewsNameAndBookmarkOnePage() {
        listOf(ReadingView.Flowing, ReadingView.VerseByVerse).forEach { view ->
            shown = realReaderState(42, ReadingSettings(view = view)).copy(bookmarkedPages = setOf(VerseKey(2, 249)))
            if (view == ReadingView.Flowing) compose.setContent { ReaderScreen(checkNotNull(shown), ReaderActions()) }
            compose.waitForIdle()

            compose.onNodeWithContentDescription("page 42, 7 pages left", substring = true).assertExists()
            compose.onNodeWithContentDescription("Bookmark this page").assertIsOff()
        }
    }

    @Test
    fun scrollingViewsShowTheJuzOfTheTopVerse() {
        val state = realReaderState(121).copy(juz = 7)

        assertEquals(7..7, state.juzOn(121..121))
    }

    @Test
    fun aVerseSelectedElsewhereDoesNotMoveTheReader() {
        val opened = mutableListOf<Int>()
        val state = realReaderState(46).copy(selection = realSelection(VerseKey(2, 255)).copy(extending = true))
        show(state, ReaderActions(onPageShown = opened::add, onPageSettled = { opened += -it }))

        assertEquals(listOf(46), opened)
    }

    @Test
    fun aJumpMovesEveryReadingViewWithoutTurningPages() {
        val verse = Verse(VerseKey(2, 255), page = 42, juz = 3, hizbQuarter = 17, textUthmani = "")
        val turned = mutableListOf<Any>()
        var shownJumps = 0
        val actions = ReaderActions(
            onPageSettled = { if (it != 42) turned += it },
            onVerseSettled = { turned += it },
            onJumpShown = {
                shownJumps++
                shown = shown?.copy(jump = null)
            },
        )
        compose.setContent { shown?.let { ReaderScreen(it, actions) } }
        ReadingView.entries.forEach { view ->
            val settings = ReadingSettings(view = view)
            shown = realReaderState(300, settings)
            compose.waitForIdle()
            assertTrue(verses(255).isEmpty())

            shown = realReaderState(42, settings).copy(anchor = verse.key, jump = PendingJump(verse, view.name))
            compose.waitForIdle()

            assertTrue("$view", verses(255).isNotEmpty())
        }
        assertEquals(ReadingView.entries.size, shownJumps)
        assertEquals(emptyList<Any>(), turned)
    }

    @Test
    fun goingBackSettlesOnThePageItNames() {
        val settled = mutableListOf<Int>()
        val there = realReaderState(300)
        val left = realReaderState(42).pages.getValue(42)
        val verse = Verse(VerseKey(2, 255), page = 42, juz = 3, hizbQuarter = 17, textUthmani = "")
        show(
            there.copy(backTo = verse, pages = there.pages + (42 to left)),
            ReaderActions(onPageSettled = settled::add),
        )

        compose.onNodeWithText("Back to page 42").performClick()
        compose.waitForIdle()

        assertEquals(42, settled.last())
    }

    @Test
    fun aJumpForgetsAnEarlierWayBackToTheFacingPage() {
        val settled = mutableListOf<Int>()
        val left = Verse(VerseKey(2, 255), page = 42, juz = 3, hizbQuarter = 17, textUthmani = "")
        val target = Verse(VerseKey(18, 10), page = 294, juz = 15, hizbQuarter = 117, textUthmani = "")
        shown = realReaderState(41).copy(backTo = left)
        compose.setContent { shown?.let { ReaderScreen(it, ReaderActions(onPageSettled = settled::add)) } }
        compose.onNodeWithText("Back to page 42").performClick()
        compose.waitForIdle()

        shown = realReaderState(294).copy(jump = PendingJump(target, "a"))
        compose.waitForIdle()

        assertEquals(294, settled.last())
    }

    @Test
    fun theWayBackNeverCoversTheText() {
        val verse = Verse(VerseKey(2, 255), page = 42, juz = 3, hizbQuarter = 17, textUthmani = "")
        show(realReaderState(300).copy(backTo = verse))

        val chip = compose.onNodeWithText("Back to page 42").fetchSemanticsNode().boundsInRoot
        assertTrue(verses().all { it.boundsInRoot.bottom <= chip.top })
    }

    @Test
    fun verseActionsGoToThePanel() {
        val panel = SidePanel(mutableListOf(ReaderRoute()))
        val state = realReaderState(42).copy(selection = realSelection(VerseKey(2, 255)))
        show(state, panel = panel)

        assertNotNull(panel.readerContent)
        assertTrue(compose.onAllNodesWithText("Copy").fetchSemanticsNodes().isEmpty())
    }

    @Test
    @Config(qualifiers = "w1024dp-h768dp-land-mdpi")
    fun aNarrowerWindowKeepsOnlyTheSelectedPageBesideThePanel() {
        val panel = SidePanel(mutableListOf(ReaderRoute()))
        val state = realReaderState(41).copy(selection = realSelection(VerseKey(2, 255)))
        show(state, panel = panel)

        assertTrue(verses(249).isEmpty())
        assertTrue(verse(255).boundsInRoot.right <= 1024 - 384)
    }

    @Test
    @Config(qualifiers = "w800dp-h1280dp-port-mdpi")
    fun portraitShowsOnePageAndASheet() {
        val panel = SidePanel(mutableListOf<NavKey>(ReaderRoute(), HubRoute))
        val state = realReaderState(42).copy(selection = realSelection(VerseKey(2, 256)))
        show(state, panel = panel)

        assertTrue(verses(249).isEmpty())
        assertNull(panel.readerContent)
        val sheet = compose.onNodeWithText("Al-Baqarah 256").fetchSemanticsNode()
        assertTrue(verse(256).positionOnScreen.y + verse(256).boundsInRoot.height <= sheet.positionOnScreen.y)
    }

    @Test
    fun theSpreadTurnsOnlyAfterItsSecondPage() {
        val opening = realReaderState(41)
        val pages = opening.pages + realReaderState(43).pages
        shown = opening.copy(pages = pages).reciting(VerseKey(2, 249))
        compose.setContent { shown?.let { ReaderScreen(it, ReaderActions()) } }
        val spread = "pages 41–42"

        listOf(VerseKey(2, 252) to 41, VerseKey(2, 253) to 42, VerseKey(2, 256) to 42).forEach { (verse, page) ->
            shown = shown?.reciting(verse)?.copy(page = page)
            compose.waitForIdle()
            compose.onNodeWithContentDescription(spread, substring = true).assertExists()
            assertTrue(verses(249).isNotEmpty() && verses(256).isNotEmpty())
        }
        shown = shown?.reciting(VerseKey(2, 257))?.copy(page = 43)
        compose.waitForIdle()

        compose.onNodeWithContentDescription("pages 43–44", substring = true).assertExists()
        assertTrue(verses(249).isEmpty() && verses(257).isNotEmpty())
    }

    @Test
    @Config(qualifiers = "w800dp-h1280dp-port-mdpi")
    fun theRecitedVerseStaysAboveThePlayer() {
        val panel = SidePanel(mutableListOf(ReaderRoute(), PlayerRoute))
        compose.setContent { shown?.let { ReaderScreen(it, ReaderActions(), panel = panel) } }
        ReadingView.entries.forEach { view ->
            panel.sheetHeight = 0
            shown = realReaderState(42, ReadingSettings(view = view)).reciting(VerseKey(2, 256))
            compose.waitForIdle()
            panel.sheetHeight = SHEET
            compose.waitForIdle()

            assertTrue("$view", verse(256).boundsInRoot.bottom <= PORTRAIT_HEIGHT - SHEET)
        }
    }

    @Test
    fun playOpensThePlayerOnceTheRecitationIsOnThePage() {
        showOpeningPlayer()

        compose.onNodeWithContentDescription("Play").performClick()
        compose.waitForIdle()
        assertEquals(emptyList<String>(), opened)

        recite(PlaybackStatus.Buffering)
        recite(PlaybackStatus.Playing)
        assertEquals(listOf("player"), opened)

        compose.onNodeWithContentDescription("Pause").performClick()
        recite(PlaybackStatus.Paused)
        assertEquals(listOf("player"), opened)

        compose.onNodeWithContentDescription("Play").performClick()
        recite(PlaybackStatus.Playing)
        assertEquals(listOf("player", "player"), opened)
    }

    @Test
    fun anAbandonedPlayDoesNotOpenThePlayerLater() {
        showOpeningPlayer()
        recite(PlaybackStatus.Paused)

        compose.onNodeWithContentDescription("Play").performClick()
        compose.waitForIdle()
        abandoned.tryEmit(Unit)
        recite(PlaybackStatus.Playing)

        assertEquals(emptyList<String>(), opened)
    }

    @Test
    @Config(qualifiers = SMALL_TABLET)
    fun theKeyboardKeepsTheFlowingViewFollowing() = keepsFollowing(ReadingView.Flowing, SHEET, SHEET + KEYBOARD)

    @Test
    @Config(qualifiers = SMALL_TABLET)
    fun theKeyboardKeepsVerseByVerseFollowing() = keepsFollowing(ReadingView.VerseByVerse, SHEET, SHEET + KEYBOARD)

    @Test
    @Config(qualifiers = "w800dp-h640dp-mdpi")
    fun aSheetAsTallAsTheWindowKeepsFollowing() = keepsFollowing(ReadingView.VerseByVerse, SHORT_WINDOW)

    private fun keepsFollowing(view: ReadingView, vararg heights: Int) {
        val left = mutableListOf<VerseKey>()
        val panel = SidePanel(mutableListOf(ReaderRoute(), SearchRoute()))
        val state = realReaderState(42, ReadingSettings(view = view)).reciting(VerseKey(2, 256))
        show(state, ReaderActions(onVerseSettled = left::add), panel)
        heights.forEach {
            panel.sheetHeight = it
            compose.waitForIdle()
        }
        assertEquals(emptyList<VerseKey>(), left)
    }

    private fun showOpeningPlayer() {
        shown = realReaderState(42)
        compose.setContent {
            shown?.let { state ->
                val listening = ListeningActions().openingPlayer(state, abandoned) { opened += "player" }
                ReaderScreen(state, ReaderActions(listening = listening))
            }
        }
    }

    private fun recite(status: PlaybackStatus) {
        shown = shown?.reciting(VerseKey(2, 253), status)
        compose.waitForIdle()
    }

    private fun show(state: ReaderUiState.Ready, actions: ReaderActions = ReaderActions(), panel: SidePanel? = null) {
        compose.setContent { ReaderScreen(state = state, actions = actions, panel = panel) }
        compose.waitForIdle()
    }

    private fun verses(ayah: Int? = null): List<SemanticsNode> =
        compose.onAllNodesWithContentDescription(", verse ${ayah ?: ""}", substring = true).fetchSemanticsNodes()
            .filter { it.boundsInRoot.width > 0 && it.boundsInRoot.right > 0 && it.boundsInRoot.left < WIDTH }

    private fun verse(ayah: Int) = verses(ayah).single()

    private val SemanticsNode.centreX get() = boundsInRoot.center.x

    private companion object {
        const val SMALL_TABLET = "w600dp-h960dp-port-mdpi"
        const val WIDTH = 1280
        const val PANEL = 384
        const val PORTRAIT_HEIGHT = 1280
        const val SHEET = 648
        const val KEYBOARD = 300
        const val SHORT_WINDOW = 640
    }
}
