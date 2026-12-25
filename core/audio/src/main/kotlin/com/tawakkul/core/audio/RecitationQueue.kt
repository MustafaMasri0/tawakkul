package com.tawakkul.core.audio

import androidx.media3.common.MediaItem
import androidx.media3.common.Player

internal class RecitationQueue(private val player: Player) {
    private var steps: List<RecitedStep> = emptyList()
    private var sounds: List<Sound> = emptyList()

    val step: RecitedStep? get() = steps.getOrNull(player.currentMediaItemIndex)

    fun load(plan: RecitationPlan, items: Map<RecitedPart, MediaItem>, at: RecitedStep, position: Long = 0L) {
        arrange(plan, at)
        player.setMediaItems(sounds.map { it.item(items) }, plan.placeOf(at), position)
    }

    fun settle(plan: RecitationPlan, items: Map<RecitedPart, MediaItem>, at: RecitedStep) {
        val place = player.currentMediaItemIndex
        val before = sounds.take(place)
        val after = sounds.drop(place + 1)
        arrange(plan, at)
        val wantedAfter = sounds.drop(plan.placeOf(at) + 1)
        val kept = after.asReversed().zip(wantedAfter.asReversed()).takeWhile { (old, new) -> old == new }.size
        if (after != wantedAfter) {
            val added = wantedAfter.dropLast(kept).map { it.item(items) }
            player.replaceMediaItems(place + 1, place + 1 + after.size - kept, added)
        }
        val wantedBefore = sounds.take(plan.placeOf(at))
        if (before != wantedBefore) player.replaceMediaItems(0, place, wantedBefore.map { it.item(items) })
    }

    fun placeOf(verse: RecitedStep): Int = steps.indexOfFirst {
        it.kind == StepKind.Verse && it.index == verse.index && it.rangeRound == verse.rangeRound
    }

    private fun arrange(plan: RecitationPlan, at: RecitedStep) {
        steps = plan.around(at)
        sounds = steps.map { Sound(plan.passage.parts[it.index], plan.silence(it)) }
    }

    private data class Sound(val part: RecitedPart, val silence: Long?) {
        fun item(items: Map<RecitedPart, MediaItem>): MediaItem {
            val verse = items.getValue(part)
            return if (silence == null) verse else verse.buildUpon().setUri(silenceAddress(silence)).build()
        }
    }
}
