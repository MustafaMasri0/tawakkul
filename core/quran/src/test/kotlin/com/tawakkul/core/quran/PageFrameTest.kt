package com.tawakkul.core.quran

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PageFrameTest {
    @Test
    fun aTallWindowFillsItsWidth() {
        val frame = pageFrame(maxWidth = 800.dp, height = 1400.dp, margin = 16.dp)

        assertEquals(800f, frame.width.value, 0.01f)
        assertEquals(frame.top, frame.bottom)
    }

    @Test
    fun aShortWindowKeepsThePageProportions() {
        val frame = pageFrame(maxWidth = 640.dp, height = 800.dp, margin = 16.dp)

        val lines = 800.dp - frame.top - frame.bottom
        assertTrue(frame.width < 640.dp)
        assertEquals(PageGeometry.LINE_PER_PAGE_WIDTH * 15, lines / frame.width, 0.001f)
    }

    @Test
    fun theLinesFitBetweenTheBars() {
        val geometry = PageGeometry.filling(width = 480f, height = 800f, top = 50f, bottom = 50f)

        val resized = PageScale.between(geometry, top = 92f, bottom = 120f)

        assertEquals(92f, geometry.linesTop * resized.scale + resized.shift, 0.01f)
        assertEquals(680f, geometry.linesBottom * resized.scale + resized.shift, 0.01f)
    }

    @Test
    fun aNarrowerPageStaysCentred() {
        val geometry = PageGeometry.filling(width = 480f, height = 800f, top = 50f, bottom = 50f)

        val resized = PageScale.between(geometry, top = 0f, bottom = 0f, largest = 0.9f)

        assertEquals(0.9f, resized.scale)
        assertEquals(
            800f,
            (geometry.linesTop + geometry.linesBottom) * resized.scale + resized.shift * 2,
            0.01f,
        )
        assertEquals(PageScale.None, PageScale.between(geometry, top = 0f, bottom = 0f))
    }

    @Test
    fun aPageNeverGrowsToFillTheBars() {
        val geometry = PageGeometry.filling(width = 400f, height = 800f, top = 200f, bottom = 200f)

        assertEquals(1f, PageScale.between(geometry, top = 92f, bottom = 120f).scale)
    }
}
