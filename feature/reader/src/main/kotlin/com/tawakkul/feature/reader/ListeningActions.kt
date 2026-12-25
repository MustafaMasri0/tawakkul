package com.tawakkul.feature.reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import com.tawakkul.core.audio.PlaybackStatus
import com.tawakkul.core.model.VerseKey
import kotlinx.coroutines.flow.Flow

internal data class ListeningActions(
    val onPlay: (page: Int, top: VerseKey?) -> Unit = { _, _ -> },
    val onPlayVerses: (from: VerseKey, to: VerseKey?) -> Unit = { _, _ -> },
    val onTapWord: (verse: VerseKey, word: Int) -> Unit = { _, _ -> },
    val onPause: () -> Unit = {},
    val onResume: () -> Unit = {},
    val onBackToRecitation: () -> Unit = {},
    val onShown: (pages: IntRange) -> Unit = {},
    val onHidden: () -> Unit = {},
)

@Composable
internal fun ListeningActions.openingPlayer(
    state: ReaderUiState,
    abandoned: Flow<Unit>,
    onOpen: () -> Unit,
): ListeningActions {
    var asked by remember { mutableStateOf(false) }
    val open by rememberUpdatedState(onOpen)
    val started = asked && (state as? ReaderUiState.Ready)?.showsRecitation == true
    LaunchedEffect(abandoned) { abandoned.collect { asked = false } }
    LaunchedEffect(started) {
        if (started) {
            asked = false
            open()
        }
    }
    return copy(
        onPlay = { page, top ->
            asked = true
            onPlay(page, top)
        },
        onPlayVerses = { from, to ->
            asked = true
            onPlayVerses(from, to)
        },
        onResume = {
            asked = true
            onResume()
        },
    )
}

private val ReaderUiState.Ready.showsRecitation: Boolean
    get() = recitation?.run { status.isActive && following && spot.verse.page == page } == true

internal fun ListeningActions.toggle(recitation: ReaderRecitation?, page: Int, scroller: ReaderScroller) = when {
    recitation?.status?.isActive == true -> onPause()
    recitation != null && (recitation.spot.verse.page == page || scroller.shows(recitation.spot)) -> onResume()
    else -> onPlay(page, scroller.topVerse)
}

internal fun ListeningActions.toggle(recitation: ReaderRecitation?, verse: VerseKey) = when {
    recitation?.spot?.verse?.key != verse -> onPlayVerses(verse, null)
    recitation.status == PlaybackStatus.Paused -> onResume()
    else -> onPause()
}

internal fun ListeningActions.play(selection: VerseSelection) {
    val first = selection.verses.first().key
    val last = selection.verses.last().key
    onPlayVerses(first, last.takeIf { selection.extending || selection.single == null })
}
