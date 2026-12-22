package com.tawakkul.core.quran

import com.tawakkul.core.database.dao.QuranSearchDao
import com.tawakkul.core.model.ArabicSearchText
import com.tawakkul.core.model.MatchWord
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseMatch
import javax.inject.Inject

class OfflineQuranSearchRepository @Inject constructor(private val dao: QuranSearchDao) : QuranSearchRepository {
    override suspend fun countMatches(query: String): Int = SearchTrace.traced {
        val search = SearchQuery(ArabicSearchText.words(query))
        if (search.isEmpty) 0 else dao.countMatches(search.matchExpression)
    }

    override suspend fun matches(query: String, offset: Int, limit: Int): List<VerseMatch> = SearchTrace.traced {
        val search = SearchQuery(ArabicSearchText.words(query))
        if (search.isEmpty) return@traced emptyList()
        val verses = dao.matchingVerses(search.matchExpression, offset, limit)
        val wordsByVerse = dao.verseWords(verses.map { it.id }).groupBy { it.verseId }
        verses.map { verse ->
            VerseMatch(
                verse = verse.toVerse(),
                words = wordsByVerse[verse.id].orEmpty().map { word ->
                    MatchWord(
                        glyph = word.glyph,
                        matched = !word.isVerseEnd && word.textSimple.split(' ').any(search::matches),
                    )
                },
            )
        }
    }

    override suspend fun verseAt(number: Int): Verse? = dao.verseById(number)?.toVerse()
}
