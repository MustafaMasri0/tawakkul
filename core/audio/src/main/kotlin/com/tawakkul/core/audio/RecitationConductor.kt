package com.tawakkul.core.audio

import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.tawakkul.core.model.VerseKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@Suppress("TooManyFunctions")
internal class RecitationConductor(private val sleepTimer: SleepTimer) {
    private val mutableCurrent = MutableStateFlow<Playback?>(null)
    private val mutableJumps = MutableStateFlow(0)
    private var player: Player? = null
    private var queue: RecitationQueue? = null
    private var items: Map<RecitedPart, MediaItem> = emptyMap()
    private var options = ListeningOptions()
    private var reached: RecitedStep? = null
    private var pausedByPerson = false

    val current: StateFlow<Playback?> = mutableCurrent.asStateFlow()

    val jumps: StateFlow<Int> = mutableJumps.asStateFlow()

    val speed: Float get() = options.speed

    var awaitsAnswer = false

    val step: RecitedStep? get() = queue?.step

    fun announce(passage: RecitedPassage, step: RecitedStep) {
        mutableCurrent.value = plan(passage).playback(step, PlaybackStatus.Buffering)
    }

    fun begin(
        player: Player,
        passage: RecitedPassage,
        sounds: Map<RecitedPart, MediaItem>,
        status: PlaybackStatus,
        step: RecitedStep = RecitedStep(0),
        position: Long = 0L,
    ) {
        if (player !== this.player) queue = RecitationQueue(player)
        this.player = player
        val plan = plan(passage)
        items = sounds
        reached = step
        mutableCurrent.value = plan.playback(step, status)
        player.setPlaybackSpeed(options.speed)
        queue?.load(plan, sounds, step, position)
    }

    fun end() {
        mutableCurrent.value = null
        sleepTimer.clear()
        queue = null
        player = null
    }

    fun adopt(chosen: ListeningOptions) {
        if (chosen.speed != options.speed) player?.setPlaybackSpeed(chosen.speed)
        options = chosen
        val timeIsUp = sleepTimer.sleep.value?.isDue == true
        if (timeIsUp && (current.value == null || pausedByPerson)) sleepTimer.clear()
        whileReciting { _, playback, step ->
            settle(playback.passage, step, playback.status)
            if (timeIsUp && !pausedByPerson && step.kind == StepKind.Pause) fallAsleep()
        }
    }

    fun changeReciter(whole: RecitedPassage, sounds: Map<RecitedPart, MediaItem>) =
        whileReciting { player, playback, step ->
            begin(
                player,
                whole.openedLike(playback.passage),
                sounds,
                playback.status,
                step.copy(kind = StepKind.Verse),
            )
        }

    fun changePassage(whole: RecitedPassage, sounds: Map<RecitedPart, MediaItem>) =
        whileReciting { player, playback, step ->
            val part = playback.passage.parts[step.index]
            if (part.verse in whole) {
                val passage = whole.openedLike(playback.passage)
                val moved = step.copy(index = passage.parts.indexOf(part), rangeRound = 1)
                items = sounds
                reached = moved
                settle(passage, moved, playback.status)
            } else {
                begin(player, whole, sounds, playback.status)
            }
        }

    fun moveTo(position: Long = 0L, verse: RecitationPlan.(RecitedStep) -> RecitedStep?) =
        whileReciting { player, playback, step ->
            val target = plan(playback.passage).verse(step)
            val place = target?.let { queue?.placeOf(it) } ?: -1
            when {
                place >= 0 -> player.seekTo(place, position)
                target != null -> begin(player, playback.passage, items, playback.status, target, position)
            }
        }

    fun arrive(status: PlaybackStatus, jumped: Boolean) = whileReciting { player, playback, step ->
        if (step.kind == StepKind.Sleep) {
            fallAsleep()
        } else {
            val before = reached
            reached = step
            if (player.playWhenReady) awaitsAnswer = false
            val wasPaused = pausedByPerson
            pausedByPerson = !status.isActive && !player.isInterrupted() && !awaitsAnswer
            if (wasPaused || pausedByPerson) sleepTimer.clearIfOverdue()
            settle(playback.passage, step, status)
            val recitedAgain = step != before && step.kind == StepKind.Verse && step.index <= (before?.index ?: -1)
            if (jumped || recitedAgain) mutableJumps.update { it + 1 }
        }
    }

    private inline fun whileReciting(action: (Player, Playback, RecitedStep) -> Unit) {
        val player = player
        val playback = current.value
        val step = step
        if (player != null && playback != null && step != null) action(player, playback, step)
    }

    private fun settle(passage: RecitedPassage, step: RecitedStep, status: PlaybackStatus) {
        val plan = plan(passage)
        mutableCurrent.value = plan.playback(step, status)
        queue?.settle(plan, items, step)
    }

    private fun fallAsleep() {
        player?.run {
            pause()
            seekTo(currentMediaItemIndex + 1, 0L)
        }
        sleepTimer.clear()
    }

    private fun plan(passage: RecitedPassage) = RecitationPlan(passage, options, sleepTimer.sleep.value)
}

private fun RecitedPassage.openedLike(playing: RecitedPassage) =
    if (playing.parts.first().basmala) this else copy(parts = parts.filterNot(RecitedPart::basmala))

private operator fun RecitedPassage.contains(verse: VerseKey) =
    verse.surah == first.surah && verse.ayah in first.ayah..last.ayah

private fun Player.isInterrupted() =
    playWhenReady && playbackSuppressionReason != Player.PLAYBACK_SUPPRESSION_REASON_NONE
