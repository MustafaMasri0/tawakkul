package com.tawakkul.core.quran

import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.data.OfflineQuranRepository
import com.tawakkul.core.database.QuranDatabase
import com.tawakkul.core.database.di.quranDatabaseBuilder
import com.tawakkul.core.model.DhikrPart
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VerseRange
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class QuotedWordsTest {
    private lateinit var database: QuranDatabase

    @Before
    fun open() {
        database = quranDatabaseBuilder(ApplicationProvider.getApplicationContext()).build()
    }

    @After
    fun close() = database.close()

    @Test
    fun aQuoteStartsAtItsFirstWordAndRunsToTheVerseNumber() {
        val quote = DhikrPart.Verses(VerseRange(2, 201, 201), firstWord = 4)

        val words = page(31).page.passageBlock(listOf(VerseKey(2, 201)), quote).words

        assertEquals((4..15).toList(), words.map { it.position })
        assertTrue(words.last().isVerseEnd)
        assertTrue(letters(quote, page = 31).startsWith("ربنا ءاتنا فى ٱلدنيا"))
    }

    @Test
    fun aQuoteThatStopsEarlyLeavesTheVerseNumberOut() {
        val quote = DhikrPart.Verses(VerseRange(28, 16, 16), firstWord = 2, lastWord = 7)

        val words = page(387).page.passageBlock(listOf(VerseKey(28, 16)), quote).words

        assertEquals((2..7).toList(), words.map { it.position })
        assertFalse(words.any { it.isVerseEnd })
        assertEquals("رب إنى ظلمت نفسى فٱغفر لى", letters(quote, page = 387))
    }

    @Test
    fun onlyTheEndsOfALongerPassageAreCut() {
        val quote = DhikrPart.Verses(VerseRange(14, 40, 41), firstWord = 7, lastWord = 4)
        val verses = listOf(VerseKey(14, 40), VerseKey(14, 41))

        val words = page(260).page.passageBlock(verses, quote).words

        assertEquals((7..10).toList(), words.filter { it.verse == verses[0] }.map { it.position })
        assertEquals((1..4).toList(), words.filter { it.verse == verses[1] }.map { it.position })
    }

    private fun page(number: Int) = runBlocking { OfflineQuranRepository(database.quranDao()).mushafPage(number) }

    private fun letters(quote: DhikrPart.Verses, page: Int) = page(page).quoting(quote).verseTexts
        .getValue(VerseKey(quote.range.surah, quote.range.firstAyah))
        .filter { it.isLetter() || it == ' ' }
}
