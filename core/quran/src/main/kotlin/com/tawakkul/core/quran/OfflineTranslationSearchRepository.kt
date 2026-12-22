package com.tawakkul.core.quran

import com.tawakkul.core.database.InstalledTranslations
import com.tawakkul.core.database.dao.QuranSearchDao
import com.tawakkul.core.model.MatchWord
import com.tawakkul.core.model.MatchedTranslation
import com.tawakkul.core.model.TranslationSearchText
import com.tawakkul.core.model.VerseMatch
import javax.inject.Inject

class OfflineTranslationSearchRepository @Inject constructor(
    private val quran: QuranSearchDao,
    private val installed: InstalledTranslations,
) : TranslationSearchRepository {
    override suspend fun translationName(language: String): String = installed.dao(language)?.name().orEmpty()

    override suspend fun countMatches(query: String, language: String): Int = SearchTrace.traced {
        val search = SearchQuery(TranslationSearchText.words(query))
        if (search.isEmpty) 0 else installed.dao(language)?.countMatches(search.matchExpression) ?: 0
    }

    override suspend fun matches(query: String, language: String, offset: Int, limit: Int): List<VerseMatch> =
        SearchTrace.traced {
            val search = SearchQuery(TranslationSearchText.words(query))
            if (search.isEmpty) return@traced emptyList()
            val entries = installed.dao(language)
                ?.matchingEntries(search.matchExpression, offset, limit)
                .orEmpty()
            val ids = entries.map { it.fromVerse }
            val verses = quran.versesByIds(ids).associateBy { it.id }
            val words = quran.verseWords(ids).groupBy { it.verseId }
            entries.map { entry ->
                val verse = verses.getValue(entry.fromVerse)
                val text = plainText(entry.text)
                VerseMatch(
                    verse = verse.toVerse(),
                    words = words.getValue(verse.id).map { MatchWord(it.glyph, matched = false) },
                    translation = MatchedTranslation(
                        range = entry.versesFrom(verse),
                        text = text,
                        matches = TranslationSearchText.tokens(text)
                            .filter { search.matches(it.word) }
                            .map { it.range },
                    ),
                )
            }
        }
}
