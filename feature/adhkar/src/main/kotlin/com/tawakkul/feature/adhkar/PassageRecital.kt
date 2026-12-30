package com.tawakkul.feature.adhkar

import com.tawakkul.core.audio.Playback
import com.tawakkul.core.audio.RecitationFollow
import com.tawakkul.core.audio.RecitationPlayer
import com.tawakkul.core.audio.RecitedPassage
import com.tawakkul.core.audio.SleepChoice
import com.tawakkul.core.data.ListeningSettingsRepository
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VerseRange
import com.tawakkul.core.model.WordRange
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

class PassageRecital @Inject constructor(
    private val player: RecitationPlayer,
    private val follow: RecitationFollow,
    settings: ListeningSettingsRepository,
) {
    private var shown: Int? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    private val words: Flow<WordRange?> = settings.wordHighlight.distinctUntilChanged()
        .flatMapLatest { shown -> if (shown) player.words else flowOf(null) }

    val recited: Flow<RecitedVerses?> = player.playback.map { it?.recited() }.distinctUntilChanged()

    fun toggle(range: VerseRange) {
        val playback = player.playback.value?.takeIf { it.passage.range == range }
        when {
            playback == null -> {
                follow.stop()
                player.play(range.first, range.last, sleep = SleepChoice.EndOfRange.takeIf { range == AlMulk })
            }

            playback.status.isActive -> player.pause()

            else -> player.resume()
        }
    }

    fun turnTo(page: Int, dhikr: List<DhikrUi>, plainReading: Boolean) {
        val left = shown.takeIf { it != page }?.let(dhikr::getOrNull)
        shown = page
        val verses = left?.passages.orEmpty().map(Passage::range)
        if (verses.isNotEmpty() && !plainReading) stop(verses)
    }

    private fun stop(ranges: List<VerseRange>) {
        val playback = player.playback.value
        if (playback == null || playback.passage.range in ranges) player.stop()
    }

    private fun Playback.recited() = RecitedVerses(
        range = passage.range,
        verse = verse.takeUnless { part.basmala },
        isPlaying = status.isActive,
        words = words,
    )
}

data class RecitedVerses(
    val range: VerseRange,
    val verse: VerseKey?,
    val isPlaying: Boolean,
    val words: Flow<WordRange?> = emptyFlow(),
)

internal val AlMulk = VerseRange(surah = 67, firstAyah = 1, lastAyah = 30)

internal val VerseRange.first: VerseKey get() = VerseKey(surah, firstAyah)

private val VerseRange.last: VerseKey get() = VerseKey(surah, lastAyah)

private val RecitedPassage.range: VerseRange get() = VerseRange(first.surah, first.ayah, last.ayah)
