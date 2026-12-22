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
    fun aFullPageOverTheReaderIsNotAPanel() {
        backStack += ContentsRoute(VerseKey(2, 1), VerseKey(2, 1))

        assertFalse(panel.isOpen)
    }
}
