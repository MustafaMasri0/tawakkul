package com.tawakkul.feature.contentssearch.search

import com.tawakkul.core.model.MatchedTranslation
import com.tawakkul.core.model.VerseRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExcerptTest {
    @Test
    fun keepsAShortTranslationWhole() {
        val translation = translation("${"a ".repeat(40)}mercy", "mercy")

        val excerpt = translation.excerpt()

        assertEquals(translation.text, excerpt.text)
        assertEquals(translation.matches, excerpt.matches)
    }

    @Test
    fun startsALongTranslationNearItsFirstMatch() {
        val excerpt = translation("${"word ".repeat(100)}mercy and\n\nmore mercy", "mercy").excerpt()

        assertTrue(excerpt.text.startsWith("… word "))
        assertTrue(excerpt.text.length < 100)
        assertEquals(listOf("mercy", "mercy"), excerpt.matches.map(excerpt.text::substring))
    }

    @Test
    fun startsAtTheMatchWhenNoWordBreakComesBeforeIt() {
        val excerpt = translation("${"x".repeat(200)}-mercy", "mercy").excerpt()

        assertEquals("… mercy", excerpt.text)
        assertEquals(listOf("mercy"), excerpt.matches.map(excerpt.text::substring))
    }

    @Test
    fun startsCloserUntilItStartsAtTheMatch() {
        val translation = translation("${"word ".repeat(20)}mercy", "mercy")
        val steps = generateSequence(translation.excerpt()) { excerpt ->
            if (excerpt.canStartCloser) translation.excerpt(excerpt.closerStep()) else null
        }.toList()

        assertEquals(steps.map { it.text.length }.sortedDescending(), steps.map { it.text.length })
        assertEquals("… mercy", steps.last().text)
        assertTrue(steps.all { it.text.substring(it.matches.single()) == "mercy" })
        assertFalse(steps.first().showsMatch(visibleEnd = 60))
        assertTrue(steps.last().showsMatch(visibleEnd = 60))
    }

    private fun translation(text: String, match: String) = MatchedTranslation(
        range = VerseRange(1, 1, 1),
        text = text,
        matches = Regex(match).findAll(text).map { it.range }.toList(),
    )
}
