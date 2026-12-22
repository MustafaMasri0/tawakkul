package com.tawakkul.core.testing

import com.tawakkul.core.model.ArabicSearchText
import com.tawakkul.core.model.MatchedTranslation
import com.tawakkul.core.model.TranslationSearchText
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseMatch
import com.tawakkul.core.model.VerseRange
import com.tawakkul.core.quran.TranslationSearchRepository

class FakeTranslationSearchRepository(var texts: Map<String, List<Pair<Verse, String>>> = emptyMap()) :
    TranslationSearchRepository {
    override suspend fun translationName(language: String): String = "Translation $language"

    override suspend fun countMatches(query: String, language: String): Int = matching(query, language).size

    override suspend fun matches(query: String, language: String, offset: Int, limit: Int): List<VerseMatch> =
        matching(query, language).drop(offset).take(limit)

    private fun matching(query: String, language: String): List<VerseMatch> {
        val words = TranslationSearchText.words(query)
        if (words.isEmpty()) return emptyList()
        return texts[language].orEmpty().mapNotNull { (verse, text) ->
            val tokens = TranslationSearchText.tokens(text)
            val found = tokens.filter { token -> words.any { token.matches(it) } }
            if (words.any { word -> tokens.none { it.matches(word) } }) return@mapNotNull null
            val range = VerseRange(verse.key.surah, verse.key.ayah, verse.key.ayah)
            VerseMatch(verse, words = emptyList(), MatchedTranslation(range, text, found.map { it.range }))
        }
    }

    private fun TranslationSearchText.Token.matches(query: String): Boolean =
        ArabicSearchText.searchForms(word).any { form -> ArabicSearchText.queryForms(query).any(form::startsWith) }
}
