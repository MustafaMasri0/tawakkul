package com.tawakkul.feature.reader

import androidx.compose.animation.core.animate
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.ReadingView
import com.tawakkul.core.model.Verse
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal sealed interface ReaderScroller {
    val shownPage: Int?

    val shownPages: IntRange? get() = shownPage?.let { it..it }

    fun turn(delta: Int)

    fun jumpTo(verse: Verse)

    fun backTo(verse: Verse) = jumpTo(verse)
}

internal class PagerScroller(val pagerState: PagerState, val layout: MushafLayout, private val scope: CoroutineScope) :
    ReaderScroller {
    private var destination: Int? = null

    override val shownPage: Int get() = shownPages.first

    override val shownPages: IntRange get() = layout.pagesIn(pagerState.currentPage)

    override fun turn(delta: Int) = goTo(pagerState.targetPage + delta)

    override fun jumpTo(verse: Verse) {
        destination = null
        pagerState.requestScrollToPage(layout.viewOf(verse.page))
    }

    override fun backTo(verse: Verse) {
        goTo(layout.viewOf(verse.page))
        destination = verse.page
    }

    fun settledPage(current: Int): Int {
        val settled = layout.pagesIn(pagerState.settledPage)
        val wanted = destination ?: current
        destination = null
        return if (wanted in settled) wanted else settled.first
    }

    private fun goTo(view: Int) {
        scope.launch { pagerState.animateScrollToPage(view.coerceIn(0, pagerState.pageCount - 1)) }
    }
}

internal class ColumnScroller(val listState: LazyListState, private val scope: CoroutineScope) : ReaderScroller {
    private var target by mutableIntStateOf(-1)

    override val shownPage: Int get() = listState.firstVisibleItemIndex + 1

    override fun turn(delta: Int) = goTo((if (target >= 0) target else listState.firstVisibleItemIndex) + delta)

    override fun jumpTo(verse: Verse) = listState.requestScrollToItem(verse.page - 1)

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

internal class ScreenScroller(private val listState: LazyListState, private val scope: CoroutineScope) {
    private var remaining = 0f
    private var job: Job? = null

    fun turn(delta: Int) {
        val visible = listState.layoutInfo.run { viewportEndOffset - afterContentPadding }
        val carried = if (job?.isActive == true) remaining else 0f
        job?.cancel()
        val distance = carried + visible * SCREEN_PART * delta
        remaining = distance
        job = scope.launch {
            listState.scroll {
                animate(0f, distance) { value, _ ->
                    scrollBy(value - (distance - remaining))
                    remaining = distance - value
                }
            }
        }
    }
}

private fun <T : Any, S : Any> Saver<T, S>.onlyIf(isCurrent: (T) -> Boolean): Saver<T, S> {
    val saver = this
    return Saver(
        save = { with(saver) { save(it) } },
        restore = { saved -> saver.restore(saved)?.takeIf(isCurrent) },
    )
}

@Composable
private fun rememberListState(first: Int): LazyListState =
    rememberSaveable(saver = LazyListState.Saver.onlyIf { it.firstVisibleItemIndex == first }) { LazyListState(first) }

@Composable
internal fun rememberReaderScroller(
    state: ReaderUiState.Ready,
    layout: MushafLayout,
    besidePanel: Boolean = false,
): ReaderScroller {
    val scope = rememberCoroutineScope()
    val view = state.settings.view
    val landscape = layout == MushafLayout.Column
    return key(view, if (view == ReadingView.Mushaf) layout else landscape) {
        when (view) {
            ReadingView.Mushaf -> if (landscape) {
                val listState = rememberListState(state.page - 1)
                remember(listState, scope) { ColumnScroller(listState, scope) }
            } else {
                val pagerState = remember {
                    val page = state.selectedFacingPage.takeIf { besidePanel } ?: state.page
                    PagerState(layout.viewOf(page)) { layout.viewCount }
                }
                remember(pagerState, scope) { PagerScroller(pagerState, layout, scope) }
            }

            ReadingView.Flowing -> {
                val start = FlowAnchor(page = state.page, verse = state.anchor)
                val place =
                    rememberSaveable(
                        saver = FlowPlace.Saver.onlyIf {
                            it.anchor.verse == state.anchor
                        },
                    ) { FlowPlace(start) }
                remember(place, scope) { FlowingScroller(place, scope) }
            }

            ReadingView.VerseByVerse -> {
                val verses = remember(state.surahs) { VerseIndex(state.surahs) }
                val listState = rememberListState(verses.indexOf(state.anchor))
                remember(listState, verses, scope) { VerseScroller(listState, verses, scope) }
            }
        }
    }
}

private val ReaderUiState.Ready.selectedFacingPage: Int?
    get() = selection?.takeUnless { it.extending }?.verses?.first()?.page
        ?.takeIf { it in MushafLayout.Spread.pagesWith(page) }

private const val SCREEN_PART = 0.9f
