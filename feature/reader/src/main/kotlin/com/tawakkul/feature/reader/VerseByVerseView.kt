package com.tawakkul.feature.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.tawakkul.core.designsystem.component.localizedNumber
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VerseTranslation
import com.tawakkul.core.model.WordRange
import com.tawakkul.core.quran.MushafPageContent
import com.tawakkul.core.quran.PageInteraction
import com.tawakkul.core.quran.QuranTextStyle
import com.tawakkul.core.quran.SurahHeading
import com.tawakkul.core.quran.VerseText
import com.tawakkul.core.quran.surahName
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

internal class VerseIndex(private val surahs: List<Surah>) {
    private val starts = surahs.runningFold(0) { start, surah -> start + surah.verseCount }

    val count: Int get() = starts.last()

    fun indexOf(verse: VerseKey): Int = starts[verse.surah - 1] + verse.ayah - 1

    fun verseAt(index: Int): VerseKey {
        val surah = starts.binarySearch(index).let { if (it >= 0) it else -it - 2 }
        return VerseKey(surahs[surah].number, index - starts[surah] + 1)
    }
}

internal class VerseScroller(val listState: LazyListState, val verses: VerseIndex, scope: CoroutineScope) :
    ReaderScroller {
    private val screens = ScreenScroller(listState, scope)
    private var style: QuranTextStyle? = null
    private var resize by mutableStateOf<VerseResize?>(null)

    override val shownPage: Int? get() = null

    override fun turn(delta: Int) = screens.turn(delta)

    override val topVerse: VerseKey get() = verses.verseAt(listState.firstVisibleItemIndex)

    override fun shows(spot: RecitedSpot) = listState.shows(verses.indexOf(spot.verse.key)) { 0..it }

    override suspend fun awaitRoomFor(covered: Int) = listState.awaitRoomFor(covered)

    override suspend fun follow(spot: RecitedSpot) =
        listState.bringIntoView(verses.indexOf(spot.verse.key)) { height -> 0..height }

    override fun jumpTo(verse: Verse) = listState.requestScrollToItem(verses.indexOf(verse.key))

    fun onStyle(next: QuranTextStyle) {
        val changed = style != null && style != next
        style = next
        if (!changed) return
        val index = listState.firstVisibleItemIndex
        val layout = listState.layoutInfo
        val height = layout.heightOf(index) ?: return
        val part = resize?.takeIf { it.index == index }?.part
            ?: (listState.firstVisibleItemScrollOffset.toFloat() / height)
        resize = VerseResize(index, part, layout)
        listState.requestScrollToItem(index)
    }

    suspend fun holdPlace() {
        snapshotFlow { resize }.filterNotNull().collectLatest { held ->
            val height = snapshotFlow { listState.layoutInfo }.first { it !== held.before }.heightOf(held.index)
            if (height != null && listState.firstVisibleItemIndex == held.index && !listState.isScrollInProgress) {
                listState.requestScrollToItem(held.index, (held.part * height).roundToInt())
            }
            resize = null
        }
    }

    private fun LazyListLayoutInfo.heightOf(index: Int) = visibleItemsInfo.firstOrNull { it.index == index }?.size
}

private class VerseResize(val index: Int, val part: Float, val before: LazyListLayoutInfo)

@Composable
internal fun VerseByVerseView(
    state: ReaderUiState.Ready,
    scroller: VerseScroller,
    interaction: PageInteraction,
    actions: ReaderActions,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val currentActions by rememberUpdatedState(actions)
    val listState = scroller.listState
    val verses = scroller.verses
    LaunchedEffect(scroller) {
        listState.collectScrollEnds {
            currentActions.onVerseSettled(verses.verseAt(listState.firstVisibleItemIndex))
        }
    }
    LaunchedEffect(scroller) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .collect { currentActions.onVerseNeeded(verses.verseAt(it)) }
    }
    val contents = remember(state.pages) {
        state.pages.values.flatMap { content -> content.page.verses.map { it to content } }.toMap()
    }
    val style = state.settings.quranTextStyle()
    SideEffect { scroller.onStyle(style) }
    LaunchedEffect(scroller) { scroller.holdPlace() }
    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        modifier = modifier.fillMaxSize().background(TawakkulTheme.pageColors.paper),
    ) {
        items(count = verses.count, key = { it }) { index ->
            val verse = verses.verseAt(index)
            val content = contents[verse]
            if (content == null) {
                Box(Modifier.height(dimensionResource(R.dimen.reader_verse_placeholder)))
            } else {
                VerseBlock(
                    verse = verse,
                    surah = state.surahs[verse.surah - 1],
                    content = content,
                    translation = state.translations[content.number]?.get(verse),
                    style = style,
                    marks = VerseMarks(
                        highlighted = verse in state.highlights,
                        bookmarked = verse in state.bookmarkedVerses,
                        playing = state.recitation?.takeIf { it.status.isActive }?.spot?.verse?.key == verse,
                        basmala = state.highlightedBasmala == verse.surah,
                    ),
                    recitedWords = recitedWords(state) { it.key == verse },
                    interaction = interaction,
                    onTogglePlay = { actions.listening.toggle(state.recitation, verse) },
                    onToggleBookmark = { actions.onToggleVerseBookmark(verse) },
                )
            }
        }
    }
}

private data class VerseMarks(
    val highlighted: Boolean,
    val bookmarked: Boolean,
    val playing: Boolean,
    val basmala: Boolean,
)

@Composable
private fun VerseBlock(
    verse: VerseKey,
    surah: Surah,
    content: MushafPageContent,
    translation: VerseTranslation?,
    style: QuranTextStyle,
    marks: VerseMarks,
    recitedWords: () -> WordRange?,
    interaction: PageInteraction,
    onTogglePlay: () -> Unit,
    onToggleBookmark: () -> Unit,
) {
    val margin = dimensionResource(R.dimen.reader_verse_margin)
    val inset = dimensionResource(R.dimen.reader_verse_inset)
    Column(Modifier.padding(horizontal = margin)) {
        if (verse.ayah == 1) {
            SurahHeading(surah.number, content.number, style, basmalaHighlighted = marks.basmala)
        } else {
            HorizontalDivider(
                Modifier.padding(horizontal = inset, vertical = dimensionResource(R.dimen.reader_verse_gap)),
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .background(if (marks.highlighted) TawakkulTheme.pageColors.verseFocus else Color.Transparent)
                .verseGestures(verse, interaction)
                .padding(horizontal = inset)
                .padding(bottom = dimensionResource(R.dimen.reader_verse_bottom)),
        ) {
            VerseHeader(
                title = stringResource(R.string.reader_verse_title, surahName(surah), localizedNumber(verse.ayah)),
                marks = marks,
                onTogglePlay = onTogglePlay,
                onToggleBookmark = onToggleBookmark,
                onMore = { interaction.onSelectVerse(verse) },
            )
            VerseText(content, verse, style, recitedWords = recitedWords, interaction = interaction)
            if (translation != null) {
                TranslationText(verse, translation, Modifier.padding(top = dimensionResource(R.dimen.reader_verse_gap)))
            }
        }
    }
}

@Composable
private fun VerseHeader(
    title: String,
    marks: VerseMarks,
    onTogglePlay: () -> Unit,
    onToggleBookmark: () -> Unit,
    onMore: () -> Unit,
) {
    val bookmarked = marks.bookmarked
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        IconButton(onClick = onTogglePlay) {
            Icon(
                painter = painterResource(playIcon(marks.playing)),
                contentDescription = if (marks.playing) {
                    stringResource(R.string.reader_pause)
                } else {
                    stringResource(R.string.reader_play_verse, title)
                },
                tint = with(MaterialTheme.colorScheme) { if (marks.playing) primary else onSurfaceVariant },
            )
        }
        IconToggleButton(checked = bookmarked, onCheckedChange = { onToggleBookmark() }) {
            Icon(
                painter = painterResource(
                    if (bookmarked) R.drawable.reader_ic_bookmark_filled else R.drawable.reader_ic_bookmark,
                ),
                contentDescription = stringResource(R.string.reader_bookmark_verse, title),
                tint = with(MaterialTheme.colorScheme) { if (bookmarked) primary else onSurfaceVariant },
            )
        }
        IconButton(onClick = onMore) {
            Icon(
                painter = painterResource(R.drawable.reader_ic_more_vert),
                contentDescription = stringResource(R.string.reader_more_for_verse, title),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TranslationText(verse: VerseKey, translation: VerseTranslation, modifier: Modifier = Modifier) {
    val range = translation.range
    val shared = range.firstAyah != range.lastAyah
    Column(
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.reader_verse_gap)),
        modifier = modifier,
    ) {
        if (shared) {
            Text(
                text = stringResource(
                    R.string.reader_shared_translation,
                    ayahRange(range.firstAyah, range.lastAyah),
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (verse.ayah == range.firstAyah) {
            Text(
                text = translation.text,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Modifier.verseGestures(verse: VerseKey, interaction: PageInteraction): Modifier {
    val haptics = LocalHapticFeedback.current
    val current by rememberUpdatedState(interaction)
    return pointerInput(verse) {
        detectTapGestures(
            onTap = { if (current.selecting) current.onSelectVerse(verse) else current.onTap() },
            onLongPress = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                current.onSelectVerse(verse)
            },
        )
    }
}
