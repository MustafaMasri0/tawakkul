package com.tawakkul.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.designsystem.theme.ReadingMode
import com.tawakkul.core.model.VerseKey

class PanelContent(val key: Any, val content: @Composable () -> Unit)

@Stable
class SidePanel(private val backStack: MutableList<NavKey>) {
    var readerContent: PanelContent? by mutableStateOf(null)
        private set

    var readingMode: ReadingMode? by mutableStateOf(null)

    var sheetHeight: Int by mutableIntStateOf(0)

    val isOpen: Boolean get() = readerContent != null || backStack.lastOrNull() is PanelRoute

    val showsHub: Boolean get() = readerContent == null && backStack.lastOrNull() == HubRoute

    val showsSearch: Boolean get() = readerContent == null && backStack.lastOrNull() is SearchRoute

    val shown: Any? get() = readerContent?.key ?: (backStack.lastOrNull() as? PanelRoute)?.let { it::class }

    fun show(content: PanelContent) {
        readerContent = content
    }

    fun hide() {
        readerContent = null
    }

    fun toggleHub() {
        if (showsHub) {
            close()
        } else {
            hide()
            backStack.open(HubRoute)
        }
    }

    fun follow(shown: VerseKey, readingPosition: VerseKey) {
        val route = ContentsRoute(shown, readingPosition)
        val index = backStack.indexOfLast { it is ContentsRoute }
        if (index >= 0 && backStack[index] != route) backStack[index] = route
    }

    fun close() {
        hide()
        while (backStack.lastOrNull() is PanelRoute) backStack.removeAt(backStack.lastIndex)
    }
}
