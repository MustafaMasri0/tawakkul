package com.tawakkul.feature.contentssearch.search

import com.tawakkul.core.model.MatchedTranslation
import com.tawakkul.core.model.VerseRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExcerptTest {
    @Test
    fun keepsAShortTranslationWhole() {
        val translation = translation("${"a ".repeat(40)}mercy", "mercy")

        assertEquals(Excerpt(translation.text, translation.matches), translation.excerpt())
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

    private fun translation(text: String, match: String) = MatchedTranslation(
        range = VerseRange(1, 1, 1),
        text = text,
        matches = Regex(match).findAll(text).map { it.range }.toList(),
    )
}
