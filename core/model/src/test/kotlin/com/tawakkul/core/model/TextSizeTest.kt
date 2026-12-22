package com.tawakkul.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class TextSizeTest {
    @Test
    fun snapsToTheNearestStep() {
        assertEquals(32, TextSize.nearest(33.9f))
        assertEquals(36, TextSize.nearest(34.1f))
    }

    @Test
    fun staysBetweenTheSmallestAndLargestSize() {
        assertEquals(24, TextSize.nearest(3f))
        assertEquals(48, TextSize.nearest(200f))
    }
}
