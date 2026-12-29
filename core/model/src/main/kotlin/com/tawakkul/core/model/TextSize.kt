package com.tawakkul.core.model

import kotlin.math.roundToInt

object TextSize {
    const val MIN = 24
    const val MAX = 48
    const val STEP = 4
    const val DEFAULT = 32

    val sizes = TextSizes(MIN, MAX, STEP)

    fun nearest(size: Float): Int = sizes.nearest(size)
}

data class TextSizes(val min: Int, val max: Int, val step: Int) {
    fun nearest(size: Float): Int = (min + ((size - min) / step).roundToInt() * step).coerceIn(min, max)
}
