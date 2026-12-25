package com.tawakkul.feature.reader

import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.compose.LifecycleStartEffect
import kotlinx.coroutines.flow.first

internal class FollowScroll(private val scroller: ReaderScroller) {
    private var moving = false

    suspend fun follow(spot: RecitedSpot) {
        moving = true
        try {
            scroller.follow(spot)
        } finally {
            moving = false
        }
    }

    fun holds(spot: RecitedSpot) = moving || scroller.shows(spot)
}

@Composable
internal fun rememberFollowScroll(
    state: ReaderUiState.Ready,
    scroller: ReaderScroller,
    shownPages: IntRange,
    actions: ReaderActions,
    covered: Int = 0,
): FollowScroll {
    val followScroll = remember(scroller) { FollowScroll(scroller) }
    val followed = state.recitation?.takeIf { it.following }?.spot
    LaunchedEffect(followScroll, followed, covered) {
        scroller.awaitRoomFor(covered)
        if (followed != null) followScroll.follow(followed)
    }
    val pages by rememberUpdatedState(shownPages)
    LifecycleStartEffect(Unit) {
        actions.listening.onShown(pages)
        onStopOrDispose { actions.listening.onHidden() }
    }
    return followScroll
}

internal fun ReaderActions.unlessFollowing(recitation: ReaderRecitation?, scroll: FollowScroll): ReaderActions {
    val spot = recitation?.takeIf { it.following }?.spot ?: return this
    return copy(
        onPageSettled = { page -> if (!scroll.holds(spot)) onPageSettled(page) },
        onVerseSettled = { verse -> if (!scroll.holds(spot)) onVerseSettled(verse) },
    )
}

internal fun LazyListState.itemAt(index: Int): LazyListItemInfo? =
    layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }

internal fun LazyListState.shows(index: Int, part: (height: Int) -> IntRange): Boolean {
    val item = itemAt(index) ?: return false
    val shown = part(item.size)
    return item.offset + shown.last > 0 && item.offset + shown.first < readableEnd
}

internal suspend fun LazyListState.awaitRoomFor(covered: Int) {
    snapshotFlow { layoutInfo.afterContentPadding }.first { it >= covered }
}

internal suspend fun LazyListState.bringIntoView(index: Int, part: (height: Int) -> IntRange) {
    if (itemAt(index) == null) animateScrollToItem(index)
    val item = itemAt(index) ?: return
    val wanted = part(item.size)
    val fits = item.offset + wanted.first >= 0 && item.offset + wanted.last <= readableEnd
    if (!fits) animateScrollToItem(index, wanted.first)
}

private val LazyListState.readableEnd: Int get() = layoutInfo.run { viewportEndOffset - afterContentPadding }
