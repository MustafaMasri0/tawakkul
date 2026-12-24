package com.tawakkul.core.audio

import com.tawakkul.core.model.VersePause
import kotlin.time.Duration.Companion.seconds

internal enum class StepKind { Verse, Pause, Sleep }

internal data class RecitedStep(
    val index: Int,
    val kind: StepKind = StepKind.Verse,
    val verseRound: Int = 1,
    val rangeRound: Int = 1,
)

internal data class RecitationPlan(
    val passage: RecitedPassage,
    val options: ListeningOptions = ListeningOptions(),
    val sleep: Sleep? = null,
) {
    private val firstVerse = passage.parts.indexOfFirst { !it.basmala }
    private val rangeTimes = if (sleep?.choice == SleepChoice.EndOfRange) 1 else options.rangeTimes

    fun around(step: RecitedStep): List<RecitedStep> {
        val coming = coming(step)
        val reached = coming.lastOrNull() ?: step
        return plain(0 until placeOf(step), step.rangeRound) + step + coming +
            plain(reached.index + 1..passage.parts.lastIndex, reached.rangeRound) +
            listOfNotNull(rangeAgain(reached))
    }

    fun placeOf(step: RecitedStep): Int = if (step.kind == StepKind.Verse) step.index else step.index + 1

    fun verseAfter(step: RecitedStep): RecitedStep? = if (step.index <
        passage.parts.lastIndex
    ) {
        RecitedStep(step.index + 1, rangeRound = step.rangeRound)
    } else {
        rangeAgain(step)
    }

    fun verseBefore(step: RecitedStep): RecitedStep =
        RecitedStep((step.index - 1).coerceAtLeast(0), rangeRound = step.rangeRound)

    fun silence(step: RecitedStep): Long? = when (step.kind) {
        StepKind.Verse -> null
        StepKind.Sleep -> NODDING_OFF_MILLIS.atSpeed(options.speed)
        StepKind.Pause -> pauseAfter(passage.parts[step.index])
    }

    fun playback(step: RecitedStep, status: PlaybackStatus) = Playback(
        passage = passage,
        index = step.index,
        status = status,
        verseRepeat = Repetition(step.verseRound, options.verseTimes),
        rangeRepeat = Repetition(step.rangeRound, rangeTimes),
    )

    private fun coming(step: RecitedStep): List<RecitedStep> {
        val verse = nextVerse(step) ?: return emptyList()
        val silence = when {
            step.kind != StepKind.Verse -> null
            sleep?.isDue == true -> StepKind.Sleep
            options.pause == VersePause.None || passage.parts[step.index].basmala -> null
            else -> StepKind.Pause
        }
        return listOfNotNull(silence?.let { step.copy(kind = it) }, verse)
    }

    private fun nextVerse(step: RecitedStep): RecitedStep? = when {
        !passage.parts[step.index].basmala && step.verseRound < options.verseTimes ->
            step.copy(kind = StepKind.Verse, verseRound = step.verseRound + 1)

        else -> verseAfter(step)
    }

    private fun rangeAgain(step: RecitedStep): RecitedStep? =
        if (step.rangeRound < rangeTimes) RecitedStep(firstVerse, rangeRound = step.rangeRound + 1) else null

    private fun plain(indices: IntRange, rangeRound: Int) = indices.map { RecitedStep(it, rangeRound = rangeRound) }

    private fun pauseAfter(part: RecitedPart): Long? = when (options.pause) {
        VersePause.None -> null
        VersePause.VerseLength -> part.duration
        else -> options.pause.seconds?.let { it.seconds.inWholeMilliseconds.atSpeed(options.speed) }
    }

    private companion object {
        const val NODDING_OFF_MILLIS = 2_000L
    }
}

private fun Long.atSpeed(speed: Float) = (this * speed).toLong()
