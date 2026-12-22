package com.tawakkul.core.navigation

import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.model.VerseKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SidePanelTest {
    private val backStack = mutableListOf<NavKey>(ReaderRoute())
    private val panel = SidePanel(backStack)

    @Test
    fun theHubButtonOpensAndClosesTheHub() {
        panel.toggleHub()
        assertTrue(panel.isOpen && panel.showsHub)

        panel.toggleHub()

        assertFalse(panel.isOpen)
        assertEquals(listOf(ReaderRoute()), backStack)
    }

    @Test
    fun theHubButtonReturnsFromAFeatureToTheHub() {
        backStack += listOf(HubRoute, AdhkarRoute)

        panel.toggleHub()

        assertEquals(listOf(ReaderRoute(), HubRoute), backStack)
    }

    @Test
    fun theHubButtonReplacesTheVerseActions() {
        backStack += HubRoute
        panel.show(PanelContent("verse") {})
        assertFalse(panel.showsHub)

        panel.toggleHub()

        assertNull(panel.readerContent)
        assertTrue(panel.showsHub)
    }

    @Test
    fun closingLeavesOnlyTheReader() {
        backStack += listOf(HubRoute, SettingsRoute)
        panel.show(PanelContent("verse") {})

        panel.close()

        assertFalse(panel.isOpen)
        assertEquals(listOf(ReaderRoute()), backStack)
    }

    @Test
    fun openContentsFollowTheReader() {
        panel.follow(VerseKey(2, 1), VerseKey(2, 1))
        assertEquals(listOf(ReaderRoute()), backStack)
        backStack += listOf(ContentsRoute(VerseKey(2, 1), VerseKey(2, 1)), SearchRoute("a"))

        panel.follow(VerseKey(18, 1), VerseKey(2, 1))

        val followed = ContentsRoute(VerseKey(18, 1), VerseKey(2, 1))
        assertEquals(listOf(ReaderRoute(), followed, SearchRoute("a")), backStack)
    }

    @Test
    fun aFullPageOverTheReaderIsNotAPanel() {
        backStack += OnboardingRoute

        assertFalse(panel.isOpen)
    }
}
