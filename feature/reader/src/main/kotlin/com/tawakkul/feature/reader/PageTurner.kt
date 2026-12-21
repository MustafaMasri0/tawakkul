package com.tawakkul.feature.reader

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.tawakkul.core.model.MushafEdition
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal class PageTurner(
    private val landscape: Boolean,
    private val pagerState: PagerState,
    private val listState: LazyListState,
    private val scope: CoroutineScope,
) {
    private var columnTarget by mutableIntStateOf(-1)

    fun goTo(page: Int) {
        val index = (page - 1).coerceIn(0, MushafEdition.MadaniV1.pageCount - 1)
        scope.launch {
            if (landscape) {
                columnTarget = index
                listState.animateScrollToItem(index)
                columnTarget = -1
            } else {
                pagerState.animateScrollToPage(index)
            }
        }
    }

    fun shownPage(): Int = if (landscape) listState.firstVisibleItemIndex + 1 else pagerState.currentPage + 1

    fun turn(delta: Int) {
        val from = when {
            !landscape -> pagerState.targetPage
            columnTarget >= 0 -> columnTarget
            else -> listState.firstVisibleItemIndex
        }
        goTo(from + 1 + delta)
    }
}

@Composable
internal fun rememberPageTurner(landscape: Boolean, pagerState: PagerState, listState: LazyListState): PageTurner {
    val scope = rememberCoroutineScope()
    return remember(landscape, pagerState, listState, scope) { PageTurner(landscape, pagerState, listState, scope) }
}
