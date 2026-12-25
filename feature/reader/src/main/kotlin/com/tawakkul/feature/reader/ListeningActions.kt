package com.tawakkul.feature.reader

import com.tawakkul.core.audio.PlaybackStatus
import com.tawakkul.core.model.VerseKey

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
