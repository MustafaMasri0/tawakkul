package com.tawakkul.core.audio

import com.tawakkul.core.model.VerseKey

data class Playback(val passage: RecitedPassage, val index: Int, val status: PlaybackStatus) {
    val part: RecitedPart get() = passage.parts[index]

    val verse: VerseKey get() = part.verse

    val hasNext: Boolean get() = index < passage.parts.lastIndex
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

    fun startOf(index: Int): Long = starts[index]

    fun nearestTo(position: Long): Int = parts.indices.minBy { kotlin.math.abs(starts[it] - position) }

    fun elapsed(index: Int, position: Long): Long = starts[index] + position.coerceIn(0L, parts[index].duration)
}

data class RecitedPart(val verse: VerseKey, val duration: Long, val basmala: Boolean = false)

data class RecitationProgress(val elapsed: Long, val duration: Long) {
    val fraction: Float get() = if (duration == 0L) 0f else elapsed.toFloat() / duration
}
