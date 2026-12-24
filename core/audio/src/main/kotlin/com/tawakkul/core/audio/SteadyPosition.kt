package com.tawakkul.core.audio

import kotlin.math.abs

internal class SteadyPosition {
    private var shown: Double? = null
    private var readAt = 0L
    private var pace = 0f

    fun read(reported: Long, now: Long, playing: Boolean, speed: Float = 1f): Long {
        val step = (now - readAt).toDouble() * pace
        val expected = shown?.plus(step)
        val drift = expected?.let { reported - it }
        val position = when {
            drift == null || abs(drift) >= JUMP_MILLIS -> reported.toDouble()
            playing -> expected + drift.coerceIn(-step * MAX_CORRECTION, step * MAX_CORRECTION)
            else -> expected
        }
        shown = position
        readAt = now
        pace = if (playing) speed else 0f
        return position.toLong()
    }

    fun reset() {
        shown = null
    }

    private companion object {
        const val JUMP_MILLIS = 1_000.0
        const val MAX_CORRECTION = 0.1
    }
}
