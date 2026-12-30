package com.tawakkul.feature.reader

import androidx.navigation3.runtime.NavKey
import com.tawakkul.core.model.ReadingView
import com.tawakkul.core.model.Verse
import com.tawakkul.core.navigation.LiveState

internal data class ToolbarActions(
    val onTogglePlay: () -> Unit = {},
    val onTogglePageBookmark: () -> Unit = {},
    val onBack: (Verse) -> Unit = {},
    val onBackToRecitation: () -> Unit = {},
    val onOpenHub: () -> Unit = {},
    val onOpen: (NavKey) -> Unit = {},
    val onDismissLiveState: (LiveState) -> Unit = {},
)

internal fun toolbarActions(state: ReaderUiState.Ready, actions: ReaderActions, scroller: ReaderScroller, page: Int) =
    ToolbarActions(
        onTogglePlay = { actions.listening.toggle(state.recitation, page, scroller) },
        onTogglePageBookmark = { actions.onTogglePageBookmark(state.pageToBookmark(scroller.shownPages)) },
        onBack = { verse -> scroller.goBack(verse, state.settings.view, actions) },
        onBackToRecitation = actions.listening.onBackToRecitation,
        onOpenHub = {
            actions.onOpenHub()
            actions.onClearSelection()
        },
        onOpen = { route ->
            actions.onOpen(route)
            actions.onClearSelection()
        },
        onDismissLiveState = actions.onDismissLiveState,
    )

private fun ReaderScroller.goBack(verse: Verse, view: ReadingView, actions: ReaderActions) {
    actions.onBackShown()
    backTo(verse)
    if (view != ReadingView.Mushaf) actions.onVerseSettled(verse.key)
}

private fun ReaderUiState.Ready.pageToBookmark(shown: IntRange?): Int {
    val pages = shown ?: page..page
    return pages.firstOrNull(::isBookmarked) ?: if (page in pages) page else pages.first
}
