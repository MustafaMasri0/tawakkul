package com.tawakkul.core.data

import android.view.Surface
import kotlin.math.atan2
import kotlin.math.hypot

internal class SteadyDirection {
    private var east = 0f
    private var north = 0f

    val degrees: Float get() = Math.toDegrees(atan2(east, north).toDouble()).toFloat()

    fun add(attitude: FloatArray, displayRotation: Int) {
        val (towardsEast, towardsNorth) = attitude.toRows().map { it.ahead(displayRotation) }
        val length = hypot(towardsEast, towardsNorth)
        if (length == 0f) return
        val share = if (east == 0f && north == 0f) 1f else NEW_SHARE
        east += (towardsEast / length - east) * share
        north += (towardsNorth / length - north) * share
    }

    private fun FloatArray.toRows() = listOf(copyOfRange(0, AXES), copyOfRange(AXES, AXES + AXES))

    private fun FloatArray.ahead(displayRotation: Int): Float {
        val (x, y, z) = this
        val topOfScreen = when (displayRotation) {
            Surface.ROTATION_90 -> x
            Surface.ROTATION_180 -> -y
            Surface.ROTATION_270 -> -x
            else -> y
        }
        val behindTheScreen = -z
        return topOfScreen + behindTheScreen
    }

    private companion object {
        const val AXES = 3
        const val NEW_SHARE = 0.3f
    }
}
