package com.tawakkul.feature.reader

import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.ReadingView
import com.tawakkul.core.model.Verse
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal sealed interface ReaderScroller {
    val shownPage: Int?

    fun turn(delta: Int)

    fun backTo(verse: Verse)
}

internal class PagerScroller(val pagerState: PagerState, private val scope: CoroutineScope) : ReaderScroller {
    override val shownPage: Int get() = pagerState.currentPage + 1

    override fun turn(delta: Int) = goTo(pagerState.targetPage + delta)

    override fun backTo(verse: Verse) = goTo(verse.page - 1)

    private fun goTo(index: Int) {
        scope.launch { pagerState.animateScrollToPage(index.coerceInMushaf()) }
    }
}

internal class ColumnScroller(val listState: LazyListState, private val scope: CoroutineScope) : ReaderScroller {
    private var target by mutableIntStateOf(-1)

    override val shownPage: Int get() = listState.firstVisibleItemIndex + 1

    override fun turn(delta: Int) = goTo((if (target >= 0) target else listState.firstVisibleItemIndex) + delta)

    override fun backTo(verse: Verse) = goTo(verse.page - 1)

    private fun goTo(index: Int) {
        scope.launch {
            target = index.coerceInMushaf()
            listState.animateScrollToItem(target)
            target = -1
        }
    }
}

private fun Int.coerceInMushaf() = coerceIn(0, MushafEdition.MadaniV1.pageCount - 1)

internal suspend fun LazyListState.scrollByScreen(delta: Int) {
    val visible = layoutInfo.viewportEndOffset - layoutInfo.afterContentPadding
    animateScrollBy(visible * SCREEN_PART * delta)
}

@Composable
internal fun rememberReaderScroller(state: ReaderUiState.Ready, landscape: Boolean): ReaderScroller {
    val scope = rememberCoroutineScope()
    val view = state.settings.view
    return key(view, landscape) {
        when (view) {
            ReadingView.Mushaf -> if (landscape) {
                val listState = rememberLazyListState(initialFirstVisibleItemIndex = state.page - 1)
                remember(listState, scope) { ColumnScroller(listState, scope) }
            } else {
                val pagerState = rememberPagerState(initialPage = state.page - 1) { MushafEdition.MadaniV1.pageCount }
                remember(pagerState, scope) { PagerScroller(pagerState, scope) }
            }

            ReadingView.Flowing -> {
                val start = FlowAnchor(page = state.page, verse = state.anchor)
                val place = rememberSaveable(saver = FlowPlace.Saver) { FlowPlace(start) }
                remember(place, scope) { FlowingScroller(place, scope) }
            }

            ReadingView.VerseByVerse -> {
                val verses = remember(state.surahs) { VerseIndex(state.surahs) }
                val listState = rememberLazyListState(initialFirstVisibleItemIndex = verses.indexOf(state.anchor))
                remember(listState, verses, scope) { VerseScroller(listState, verses, scope) }
            }
        }
    }
}

private const val SCREEN_PART = 0.9f
