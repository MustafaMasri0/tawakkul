package com.tawakkul.core.quran

import org.junit.Assert.assertEquals
import org.junit.Test

class FlowWordsTest {
    @Test
    fun wrapsWordsThatDoNotFit() {
        val flow = flow(40f, 40f, 40f, 40f, 40f)

        assertEquals(listOf(0..1, 2..3, 4..4), flow.wrap(100f))
    }

    @Test
    fun keepsTheVerseNumberWithItsLastWord() {
        val flow = flow(30f, 30f, 30f, 30f, verseEnd = 3)

        assertEquals(listOf(0..1, 2..3), flow.wrap(115f))
    }

    @Test
    fun fillsTheLineFromTheRight() {
        val placed = flow(40f, 40f).place(0..1, 100f, fill = true)

        assertEquals(listOf(60f, 0f), placed.map(PlacedWord::left))
    }

    @Test
    fun leavesTheLastLineAtItsNaturalWidth() {
        val placed = flow(40f, 40f).place(0..1, 100f, fill = false)

        assertEquals(listOf(60f, 10f), placed.map(PlacedWord::left))
    }

    @Test
    fun shrinksAWordWiderThanTheLine() {
        assertEquals(PlacedWord(0, 0f, 0.5f), flow(200f).place(0..0, 100f, fill = true).single())
    }

    private fun flow(vararg widths: Float, verseEnd: Int = -1) = FlowWords(
        widths = widths.toList(),
        gaps = widths.map { 10f },
        verseEnds = widths.indices.map { it == verseEnd },
    )
}
