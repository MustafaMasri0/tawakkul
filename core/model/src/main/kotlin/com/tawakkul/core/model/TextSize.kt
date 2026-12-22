package com.tawakkul.core.model

import kotlin.math.roundToInt

object TextSize {
    const val MIN = 24
    const val MAX = 48
    const val STEP = 4
    const val DEFAULT = 32

    fun nearest(size: Float): Int = (MIN + ((size - MIN) / STEP).roundToInt() * STEP).coerceIn(MIN, MAX)
}
