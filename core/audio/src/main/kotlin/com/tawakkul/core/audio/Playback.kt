package com.tawakkul.core.audio

import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.WordRange

data class Playback(
    val passage: RecitedPassage,
    val index: Int,
    val status: PlaybackStatus,
    val verseRepeat: Repetition = Repetition(),
    val rangeRepeat: Repetition = Repetition(),
) {
    val part: RecitedPart get() = passage.parts[index]

    val verse: VerseKey get() = part.verse

    val hasNext: Boolean get() = index < passage.parts.lastIndex || (rangeRepeat.comesAgain && passage.verseCount > 1)
}

data class Repetition(val round: Int = 1, val times: Int = 1) {
    val isRepeating: Boolean get() = times > 1

    val comesAgain: Boolean get() = round < times
}

enum class PlaybackStatus {
    Playing,
    Buffering,
    Waiting,
    Paused,
    ;

    val isActive: Boolean get() = this != Paused
}

data class RecitedPassage(val recitation: Recitation, val parts: List<RecitedPart>) {
    private val starts: List<Long> = parts.runningFold(0L) { start, part -> start + part.duration }

    val duration: Long get() = starts.last()

    val hasWords: Boolean get() = parts.any { it.words.isNotEmpty() }

    val first: VerseKey get() = parts.first().verse

    val last: VerseKey get() = parts.last().verse

    internal val verseCount: Int get() = last.ayah - first.ayah + 1

    fun startOf(index: Int): Long = starts[index]

    fun nearestTo(position: Long): Int = parts.indices.minBy { kotlin.math.abs(starts[it] - position) }

    fun elapsed(index: Int, position: Long): Long = starts[index] + position.coerceIn(0L, parts[index].duration)
}

data class RecitedPart(
    val verse: VerseKey,
    val duration: Long,
    val basmala: Boolean = false,
    val words: List<TimedWords> = emptyList(),
) {
    internal fun wordsAt(position: Long): WordRange? = words.lastOrNull {
        it.start <= position
    }?.takeUnless { it.positions.isEmpty() }?.let { WordRange(verse, it.positions) }

    internal fun startOf(word: Int): Long = words.firstOrNull { word in it.positions }?.start ?: 0L
}

data class TimedWords(val positions: IntRange, val start: Long)

data class RecitationProgress(val elapsed: Long, val duration: Long) {
    val fraction: Float get() = if (duration == 0L) 0f else elapsed.toFloat() / duration
}
