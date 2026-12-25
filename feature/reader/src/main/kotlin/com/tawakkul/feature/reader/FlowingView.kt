package com.tawakkul.feature.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.quran.FlowPositions
import com.tawakkul.core.quran.FlowingPageText
import com.tawakkul.core.quran.PageInteraction
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

internal data class FlowAnchor(
    val page: Int,
    val verse: VerseKey,
    val glyph: Int? = null,
    val placedIn: FlowPositions? = null,
)

internal class FlowPlace(anchor: FlowAnchor) {
    val listState = LazyListState(firstVisibleItemIndex = textIndex(anchor.page))
    private val positions = mutableStateMapOf<Int, FlowPositions>()
    var anchor by mutableStateOf(anchor)
        private set

    fun onPosition(page: Int, position: FlowPositions) {
        positions[page] = position
        positions.keys.filter { abs(it - page) > KEPT_PAGES }.forEach(positions::remove)
    }

    fun goTo(page: Int, verse: VerseKey) {
        anchor = FlowAnchor(page, verse)
        listState.requestScrollToItem(textIndex(page))
    }

    fun rowsOf(verse: Verse): IntRange? = positions[verse.page]?.run {
        val top = topOf(verse.key)
        val bottom = bottomOf(verse.key)
        if (top == null || bottom == null) null else top.roundToInt()..bottom.roundToInt()
    }

    suspend fun awaitAnchor() {
        snapshotFlow { anchor.placedIn }.filterNotNull().first()
    }

    suspend fun holdAnchor() {
        snapshotFlow { anchor to positions[anchor.page] }.collect { (current, position) ->
            if (position == null || current.placedIn == position) return@collect
            val top = current.glyph?.let(position::topOf) ?: position.topOf(current.verse) ?: 0f
            val glyph = current.glyph ?: position.glyphAt(top)
            if (top > 0f) {
                listState.requestScrollToItem(textIndex(current.page), top.roundToInt())
            } else {
                listState.requestScrollToItem(textIndex(current.page) - 1)
            }
            anchor = current.copy(glyph = glyph, placedIn = position)
        }
    }

    suspend fun onScrollEnd(onVerseSettle: (VerseKey) -> Unit) {
        listState.collectScrollEnds {
            val index = listState.firstVisibleItemIndex
            val page = index / ITEMS_PER_PAGE + 1
            if (anchor.placedIn == null && index == textIndex(anchor.page)) return@collectScrollEnds
            val offset = if (index == textIndex(page)) listState.firstVisibleItemScrollOffset.toFloat() else 0f
            val position = positionOf(page)
            val verse = position.verseAt(offset) ?: positionOf(page + 1).verseAt(0f) ?: return@collectScrollEnds
            anchor = FlowAnchor(page, verse, position.glyphAt(offset), position)
            onVerseSettle(verse)
        }
    }

    private suspend fun positionOf(page: Int) = snapshotFlow { positions[page] }.filterNotNull().first()

    companion object {
        const val ITEMS_PER_PAGE = 2
        private const val KEPT_PAGES = 4

        private const val GLYPH = 3

        fun textIndex(page: Int) = (page - 1) * ITEMS_PER_PAGE + 1

        val Saver = listSaver<FlowPlace, Int>(
            save = { place -> place.anchor.run { listOfNotNull(page, verse.surah, verse.ayah, glyph) } },
            restore = { saved ->
                val (page, surah, ayah) = saved
                FlowPlace(FlowAnchor(page, VerseKey(surah, ayah), saved.getOrNull(GLYPH)))
            },
        )
    }
}

internal class FlowingScroller(val place: FlowPlace, scope: CoroutineScope) : ReaderScroller {
    private val screens = ScreenScroller(place.listState, scope)

    override val shownPage: Int get() = place.listState.firstVisibleItemIndex / FlowPlace.ITEMS_PER_PAGE + 1

    override fun turn(delta: Int) = screens.turn(delta)

    override val topVerse: VerseKey get() = place.anchor.verse

    override fun jumpTo(verse: Verse) = place.goTo(verse.page, verse.key)

    override fun shows(spot: RecitedSpot): Boolean {
        val rows = place.rowsOf(spot.verse) ?: return false
        return place.listState.shows(FlowPlace.textIndex(spot.verse.page)) { rows }
    }

    override suspend fun awaitRoomFor(covered: Int) = place.listState.awaitRoomFor(covered)

    override suspend fun follow(spot: RecitedSpot) {
        val index = FlowPlace.textIndex(spot.verse.page)
        place.awaitAnchor()
        if (place.listState.itemAt(index) == null) place.listState.animateScrollToItem(index)
        val rows = snapshotFlow { place.rowsOf(spot.verse) }.filterNotNull().first()
        place.listState.bringIntoView(index) { rows }
    }
}

internal suspend fun LazyListState.collectScrollEnds(onEnd: suspend () -> Unit) {
    var scrolled = false
    snapshotFlow { isScrollInProgress }.collectLatest { scrolling ->
        if (scrolling) {
            scrolled = true
        } else if (scrolled) {
            onEnd()
            scrolled = false
        }
    }
}

@Composable
internal fun FlowingView(
    state: ReaderUiState.Ready,
    place: FlowPlace,
    interaction: PageInteraction,
    actions: ReaderActions,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val currentActions by rememberUpdatedState(actions)
    LaunchedEffect(place) { place.holdAnchor() }
    LaunchedEffect(place) { place.onScrollEnd { currentActions.onVerseSettled(it) } }
    LaunchedEffect(place) {
        snapshotFlow { place.listState.firstVisibleItemIndex / FlowPlace.ITEMS_PER_PAGE + 1 }
            .collect { currentActions.onPageNeeded(it) }
    }
    val style = state.settings.quranTextStyle()
    LazyColumn(
        state = place.listState,
        contentPadding = contentPadding,
        modifier = modifier.fillMaxSize().background(TawakkulTheme.pageColors.paper),
    ) {
        items(
            count = MushafEdition.MadaniV1.pageCount * FlowPlace.ITEMS_PER_PAGE,
            key = { it },
            contentType = { it % FlowPlace.ITEMS_PER_PAGE },
        ) { index ->
            val page = index / FlowPlace.ITEMS_PER_PAGE + 1
            val content = state.pages[page]
            when {
                index != FlowPlace.textIndex(page) -> if (state.settings.pageNumbers) PageRule(page)

                content == null -> Box(Modifier.height(dimensionResource(R.dimen.reader_flow_placeholder)))

                else -> FlowingPageText(
                    content = content,
                    style = style,
                    onPosition = { place.onPosition(page, it) },
                    highlights = state.highlights,
                    highlightedBasmala = state.highlightedBasmala,
                    recitedWords = recitedWords(state) { it.page == page },
                    interaction = interaction,
                    modifier = Modifier.padding(horizontal = dimensionResource(R.dimen.reader_flow_margin)),
                )
            }
        }
    }
}

@Composable
private fun PageRule(page: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.reader_rule_gap)),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = dimensionResource(R.dimen.reader_flow_margin),
                vertical = dimensionResource(R.dimen.reader_rule_gap),
            ),
    ) {
        HorizontalDivider(Modifier.weight(1f))
        Text(
            text = stringResource(R.string.reader_page_rule, localizedNumber(page)),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(Modifier.weight(1f))
    }
}
