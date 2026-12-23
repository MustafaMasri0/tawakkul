package com.tawakkul.core.navigation

import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.model.VerseKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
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
    fun aJumpWithNoPanelOpenStartsAFreshReader() {
        val backStack = mutableListOf<NavKey>(ReaderRoute(jump = "a"))

        backStack.open(ReaderRoute(VerseKey(2, 255)), besidePanel = true) { "b" }

        assertEquals(listOf(ReaderRoute(VerseKey(2, 255), jump = "b")), backStack)
    }

    @Test
    fun replacesTheStackWithAFreshReaderOnEveryJump() {
        val backStack = mutableListOf<NavKey>(ReaderRoute())
        var jumps = 0
        val jumpTo = { route: NavKey -> backStack.open(route) { "${++jumps}" } }

        jumpTo(ReaderRoute(VerseKey(2, 1)))
        val first = backStack.single()
        backStack.open(HubRoute)
        jumpTo(ReaderRoute(VerseKey(2, 1)))

        assertEquals(ReaderRoute(VerseKey(2, 1), jump = "2"), backStack.single())
        assertNotEquals(first, backStack.single())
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
}
