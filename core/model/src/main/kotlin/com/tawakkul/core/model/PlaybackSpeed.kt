package com.tawakkul.core.model

import kotlin.math.roundToInt

object PlaybackSpeed {
    const val MIN = 0.5f
    const val MAX = 2f
    const val STEP = 0.25f
    const val NORMAL = 1f

    fun nearest(speed: Float): Float = (MIN + ((speed - MIN) / STEP).roundToInt() * STEP).coerceIn(MIN, MAX)
}
