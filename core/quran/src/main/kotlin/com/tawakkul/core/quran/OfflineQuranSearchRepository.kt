package com.tawakkul.core.quran

import android.os.Build
import android.os.Trace
import com.tawakkul.core.database.dao.QuranSearchDao
import com.tawakkul.core.model.ArabicSearchText
import com.tawakkul.core.model.MatchWord
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseMatch
import javax.inject.Inject

class OfflineQuranSearchRepository @Inject constructor(private val dao: QuranSearchDao) : QuranSearchRepository {
    private var nextCookie = 0

    override suspend fun countMatches(query: String): Int = traced {
        val words = ArabicSearchText.words(query)
        if (words.isEmpty()) 0 else dao.countMatches(matchExpression(words))
    }

    override suspend fun matches(query: String, offset: Int, limit: Int): List<VerseMatch> = traced {
        val words = ArabicSearchText.words(query)
        if (words.isEmpty()) return@traced emptyList()
        val verses = dao.matchingVerses(matchExpression(words), offset, limit)
        val wordsByVerse = dao.verseWords(verses.map { it.id }).groupBy { it.verseId }
        verses.map { verse ->
            VerseMatch(
                verse = verse.toVerse(),
                words = wordsByVerse[verse.id].orEmpty().map { word ->
                    MatchWord(glyph = word.glyph, matched = !word.isVerseEnd && word.textSimple.matchesAny(words))
                },
            )
        }
    }

    private inline fun <T> traced(block: () -> T): T {
        val cookie = nextCookie++
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Trace.beginAsyncSection(SEARCH_TRACE, cookie)
        try {
            return block()
        } finally {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Trace.endAsyncSection(SEARCH_TRACE, cookie)
        }
    }

    override suspend fun verseAt(number: Int): Verse? = dao.verseById(number)?.toVerse()
}

private fun matchExpression(words: List<String>): String =
    words.joinToString(" ") { word -> ArabicSearchText.queryForms(word).joinToString(" OR ") { "$it*" } }

private fun String.matchesAny(words: List<String>): Boolean {
    val queries = words.flatMap(ArabicSearchText::queryForms)
    return split(' ').flatMap(ArabicSearchText::searchForms).any { form -> queries.any { form.startsWith(it) } }
}

private const val SEARCH_TRACE = "QuranSearch"
