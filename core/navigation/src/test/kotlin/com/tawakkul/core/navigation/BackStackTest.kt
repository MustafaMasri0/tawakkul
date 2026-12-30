package com.tawakkul.core.navigation

import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.DuaCollection
import com.tawakkul.core.model.VerseKey
import org.junit.Assert.assertEquals
import org.junit.Test

class BackStackTest {
    @Test
    fun stacksPagesOnTheReader() {
        val backStack = mutableListOf<NavKey>(ReaderRoute())

        backStack.open(HubRoute)

        assertEquals(listOf(ReaderRoute(), HubRoute), backStack)
    }

    @Test
    fun opensAPageOnceWhenAskedTwice() {
        val backStack = mutableListOf<NavKey>(ReaderRoute(), HubRoute)

        backStack.open(HubRoute)
        backStack.open(SearchRoute()) { "a" }
        backStack.open(SearchRoute()) { "b" }

        assertEquals(listOf(ReaderRoute(), HubRoute, SearchRoute("a", asked = "b")), backStack)
    }

    @Test
    fun reopeningAPanelFeatureReturnsToIt() {
        val contents = ContentsRoute(VerseKey(2, 1), VerseKey(2, 1))
        val moved = ContentsRoute(VerseKey(2, 255), VerseKey(2, 1))
        val backStack = mutableListOf<NavKey>(ReaderRoute(), contents, SearchRoute("a"))

        backStack.open(moved)

        assertEquals(listOf(ReaderRoute(), moved), backStack)
    }

    @Test
    fun aJumpBesideThePanelMovesTheSameReaderAndKeepsThePanel() {
        val backStack = mutableListOf<NavKey>(ReaderRoute(jump = "a"), HubRoute, SearchRoute("b"))
        var ids = 0

        repeat(2) { backStack.open(ReaderRoute(VerseKey(2, 255)), besidePanel = true) { "${++ids}" } }

        assertEquals(
            listOf(ReaderRoute(VerseKey(2, 255), jump = "a", move = "2"), HubRoute, SearchRoute("b")),
            backStack,
        )
    }

    @Test
    fun aJumpFromContentsKeepsTheReadingPositionUnderIt() {
        val contents = ContentsRoute(VerseKey(1, 1), VerseKey(1, 1))
        val backStack = mutableListOf<NavKey>(ReaderRoute(), HubRoute, contents)
        var ids = 0

        backStack.open(ReaderRoute(VerseKey(2, 1))) { "${++ids}" }

        assertEquals(listOf(ReaderRoute(jump = "1"), ReaderRoute(VerseKey(2, 1), jump = "2")), backStack)
    }

    @Test
    fun continuingFromContentsLeavesOnlyTheReader() {
        val contents = ContentsRoute(shown = VerseKey(3, 1), readingPosition = VerseKey(2, 1))
        val backStack = mutableListOf<NavKey>(ReaderRoute(), ReaderRoute(VerseKey(3, 1)), contents)

        backStack.open(ReaderRoute(VerseKey(2, 1))) { "a" }

        assertEquals(listOf(ReaderRoute(VerseKey(2, 1), jump = "a")), backStack)
    }

    @Test
    fun aJumpWithNoPanelOpenStartsAFreshReader() {
        val backStack = mutableListOf<NavKey>(ReaderRoute(jump = "a"))

        backStack.open(ReaderRoute(VerseKey(2, 255)), besidePanel = true) { "b" }

        assertEquals(listOf(ReaderRoute(jump = "b"), ReaderRoute(VerseKey(2, 255), jump = "b")), backStack)
    }

    @Test
    fun everyJumpStartsAFreshReaderWithoutPilingUp() {
        val backStack = mutableListOf<NavKey>(ReaderRoute())
        var ids = 0
        val jumpTo = { route: NavKey -> backStack.open(route) { "${++ids}" } }

        jumpTo(ReaderRoute(VerseKey(2, 1)))
        backStack.open(HubRoute)
        jumpTo(ReaderRoute(VerseKey(2, 1)))

        assertEquals(listOf(ReaderRoute(jump = "3"), ReaderRoute(VerseKey(2, 1), jump = "4")), backStack)
    }

    @Test
    fun keepsTheSearchUnderTheResultItOpened() {
        val backStack = mutableListOf<NavKey>(ReaderRoute(), HubRoute, SearchRoute("a"))
        var ids = 0

        backStack.open(ReaderRoute(VerseKey(2, 255))) { "${++ids}" }

        assertEquals(
            listOf(ReaderRoute(jump = "1"), SearchRoute("a"), ReaderRoute(VerseKey(2, 255), jump = "2")),
            backStack,
        )
    }

    @Test
    fun aVerseOpenedFromAdhkarLeadsBackToTheSameDhikr() {
        listOf(
            AdhkarSetRoute(AdhkarSet.Sleep),
            ChapterRoute(27),
            DuaCollectionRoute(DuaCollection.Prophets),
        ).forEach { place ->
            val backStack = mutableListOf<NavKey>(ReaderRoute(), HubRoute, AdhkarRoute, place)
            var ids = 0

            repeat(2) {
                backStack.open(ReaderRoute(VerseKey(2, 255))) { "${++ids}" }
                backStack.removeAt(backStack.lastIndex)
            }

            assertEquals(listOf(ReaderRoute(jump = "3"), HubRoute, AdhkarRoute, place), backStack)
        }
    }

    @Test
    fun aSecondSearchStartsFreshAndLeavesOnlyItselfBehind() {
        val backStack = mutableListOf<NavKey>(ReaderRoute(), SearchRoute("a"), ReaderRoute(VerseKey(2, 255)))

        backStack.open(SearchRoute()) { "b" }
        assertEquals(SearchRoute("b"), backStack.last())
        backStack.open(ReaderRoute(VerseKey(3, 1))) { "c" }

        assertEquals(
            listOf(ReaderRoute(jump = "c"), SearchRoute("b"), ReaderRoute(VerseKey(3, 1), jump = "c")),
            backStack,
        )
    }

    @Test
    fun recitersOpenedFromThePlayerReturnToIt() {
        val downloads = SurahDownloadsRoute("Alafasy")
        listOf(RecitersRoute, downloads).forEach { route ->
            val backStack = mutableListOf<NavKey>(ReaderRoute(), HubRoute, route, PlayerRoute)

            backStack.open(route)

            assertEquals(listOf(ReaderRoute(), HubRoute, PlayerRoute, route), backStack)
        }
    }

    @Test
    fun openingThePlayerAgainClosesTheRecitersOverIt() {
        val backStack = mutableListOf<NavKey>(ReaderRoute(), PlayerRoute, RecitersRoute)

        backStack.open(PlayerRoute)

        assertEquals(listOf(ReaderRoute(), PlayerRoute), backStack)
    }

    @Test
    fun returningToTheReaderClosesWhatCoversIt() {
        val reader = ReaderRoute(VerseKey(2, 255), jump = "a")
        val backStack = mutableListOf<NavKey>(ReaderRoute(), reader, HubRoute, PlayerRoute)

        backStack.returnToReader()

        assertEquals(listOf(ReaderRoute(), reader), backStack)
    }

    @Test
    fun continuingReturnsToTheReadingPosition() {
        val backStack = mutableListOf<NavKey>(ReaderRoute(), HubRoute, SettingsRoute)

        backStack.continueReading { "new" }

        assertEquals(listOf(ReaderRoute()), backStack)
    }

    @Test
    fun continuingLeavesAPlaceOpenedFromSearch() {
        val backStack = mutableListOf(ReaderRoute(), SearchRoute("a"), ReaderRoute(VerseKey(2, 255)), HubRoute)

        backStack.continueReading { "new" }

        assertEquals(listOf(ReaderRoute(jump = "new")), backStack)
    }
}
