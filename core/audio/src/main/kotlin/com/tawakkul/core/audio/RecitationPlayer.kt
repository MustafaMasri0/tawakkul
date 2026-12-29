package com.tawakkul.core.audio

import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.WordRange
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface RecitationPlayer {
    val playback: StateFlow<Playback?>

    val progress: Flow<RecitationProgress>

    val words: Flow<WordRange?>

    val abandonedRequests: Flow<Unit>

    suspend fun passage(from: VerseKey, to: VerseKey): RecitedPassage

    fun play(from: VerseKey, to: VerseKey? = null, again: Boolean = false, sleep: SleepChoice? = null)

    fun changeRange(ayahs: IntRange)

    fun pause()

    fun stop()

    fun resume()

    fun next()

    fun previous()

    fun seekTo(position: Long)

    fun moveTo(verse: VerseKey, word: Int)
}
