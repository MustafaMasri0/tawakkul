package com.tawakkul.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SteadyPositionTest {
    private val position = SteadyPosition()

    @Test
    fun absorbsASmallCorrectionWithoutSteppingBack() {
        position.read(reported = 5_000, now = 0, playing = true)

        val shown = (1..60).map { position.read(reported = 4_800 + it * 50L, now = it * 50L, playing = true) }

        assertTrue((listOf(5_000L) + shown).zipWithNext().all { (before, after) -> after - before in 44..56 })
        assertEquals(4_800L + 60 * 50, shown.last())
    }

    @Test
    fun followsALargeJumpAtOnce() {
        position.read(reported = 5_000, now = 0, playing = true)

        assertEquals(9_000, position.read(reported = 9_000, now = 50, playing = true))
        assertEquals(2_000, position.read(reported = 2_000, now = 100, playing = true))
    }

    @Test
    fun aPauseAddsNoTime() {
        position.read(reported = 5_000, now = 0, playing = true)
        position.read(reported = 5_050, now = 50, playing = false)

        assertEquals(5_050, position.read(reported = 5_050, now = 60_000, playing = true))
    }

    @Test
    fun aResetTakesTheReportedPosition() {
        position.read(reported = 5_000, now = 0, playing = true)
        position.reset()

        assertEquals(4_500, position.read(reported = 4_500, now = 50, playing = true))
    }
}
