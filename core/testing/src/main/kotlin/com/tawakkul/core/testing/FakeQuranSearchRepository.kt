package com.tawakkul.core.testing

import com.tawakkul.core.model.ArabicSearchText
import com.tawakkul.core.model.MatchWord
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseMatch
import com.tawakkul.core.quran.QuranSearchRepository

class FakeQuranSearchRepository(var verses: List<Verse> = emptyList()) : QuranSearchRepository {
    val queries = mutableListOf<String>()

    override suspend fun countMatches(query: String): Int = matching(query).size

    override suspend fun matches(query: String, offset: Int, limit: Int): List<VerseMatch> {
        queries += query
        return matching(query).drop(offset).take(limit).map { verse ->
            VerseMatch(verse, words = listOf(MatchWord(glyph = verse.textUthmani, matched = true)))
        }
    }

    override suspend fun verseAt(number: Int): Verse? = verses.getOrNull(number - 1)

    private fun matching(query: String): List<Verse> {
        val words = ArabicSearchText.words(query)
        if (words.isEmpty()) return emptyList()
        return verses.filter { verse ->
            val text = ArabicSearchText.words(verse.textUthmani).flatMap(ArabicSearchText::searchForms)
            words.all { word -> ArabicSearchText.queryForms(word).any { form -> text.any { it.startsWith(form) } } }
        }
    }
}
