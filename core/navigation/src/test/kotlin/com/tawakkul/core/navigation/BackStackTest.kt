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

        backStack.open(SearchRoute)
        backStack.open(SearchRoute)

        assertEquals(listOf(ReaderRoute(), HubRoute, SearchRoute), backStack)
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
}
