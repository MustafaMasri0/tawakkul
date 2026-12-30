package com.tawakkul.core.testing

import com.tawakkul.core.audio.Playback
import com.tawakkul.core.audio.PlaybackStatus
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.audio.RecitationPlayer
import com.tawakkul.core.audio.RecitationProgress
import com.tawakkul.core.audio.RecitedPart
import com.tawakkul.core.audio.RecitedPassage
import com.tawakkul.core.audio.SleepChoice
import com.tawakkul.core.audio.TimedWords
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.WordRange
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

@Suppress("TooManyFunctions")
class FakeRecitationPlayer(
    private val surahLength: Int = 7,
    playback: Playback? = null,
    private val recitation: () -> Recitation = { Recitation.Alafasy },
) : RecitationPlayer {
    override val playback = MutableStateFlow(playback)

    override val progress: Flow<RecitationProgress> = this.playback.filterNotNull().map {
        RecitationProgress(it.passage.startOf(it.index) + VERSE_MILLIS / 2, it.passage.duration)
    }

    override val words = MutableStateFlow<WordRange?>(null)

    val movedTo = mutableListOf<Pair<VerseKey, Int>>()

    override val abandonedRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override suspend fun passage(from: VerseKey, to: VerseKey): RecitedPassage =
        playbackOf(from, to.ayah, recitation = recitation()).passage

    var sleep: SleepChoice? = null
        private set

    override fun play(from: VerseKey, to: VerseKey?, again: Boolean, sleep: SleepChoice?) {
        this.sleep = sleep
        playback.value = playbackOf(from, to?.ayah ?: surahLength)
    }

    override fun changeRange(ayahs: IntRange) {
        val playing = playback.value ?: return
        val changed = playbackOf(VerseKey(playing.verse.surah, ayahs.first), ayahs.last)
        val index = if (playing.verse.ayah in ayahs) playing.verse.ayah - ayahs.first else 0
        playback.value = changed.copy(index = index)
    }

    override fun pause() = setStatus(PlaybackStatus.Paused)

    override fun stop() = finish()

    override fun resume() = setStatus(PlaybackStatus.Playing)

    override fun next() = moveTo { it.index + 1 }

    override fun previous() = moveTo { it.index - 1 }

    override fun seekTo(position: Long) = moveTo { it.passage.nearestTo(position) }

    override fun moveTo(verse: VerseKey, word: Int) {
        movedTo += verse to word
        if (playback.value?.passage?.parts.orEmpty().any { it.verse == verse }) reach(verse) else play(verse)
    }

    fun setStatus(status: PlaybackStatus) = playback.update { it?.copy(status = status) }

    fun reach(verse: VerseKey) = moveTo { playing -> playing.passage.parts.indexOfFirst { it.verse == verse } }

    fun finish() {
        playback.value = null
    }

    private fun moveTo(index: (Playback) -> Int) =
        playback.update { it?.copy(index = index(it).coerceIn(it.passage.parts.indices)) }

    companion object {
        const val VERSE_MILLIS = 10_000L

        fun playbackOf(
            from: VerseKey,
            last: Int,
            basmala: Boolean = false,
            recitation: Recitation = Recitation.Alafasy,
            words: List<TimedWords> = listOf(TimedWords(1..1, 0L)),
        ): Playback {
            val verses = (from.ayah..last).map { RecitedPart(VerseKey(from.surah, it), VERSE_MILLIS, words = words) }
            val opening = RecitedPart(from, VERSE_MILLIS, basmala = true).takeIf { basmala }
            val passage = RecitedPassage(recitation, listOfNotNull(opening) + verses)
            return Playback(passage, 0, PlaybackStatus.Playing)
        }
    }
}
