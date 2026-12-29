package com.tawakkul.feature.adhkar

import com.tawakkul.core.model.BookText
import com.tawakkul.core.model.DhikrPart
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.QuranPage
import com.tawakkul.core.model.Revelation
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VerseRange
import com.tawakkul.core.quran.MushafPageContent
import org.junit.Assert.assertEquals
import org.junit.Test

class DhikrQuoteTest {
    @Test
    fun wordsComeWithTheirMeaningAndTheBooksSource() {
        val dhikr = DhikrUi(AdhkarFixtures.forgiveness)

        assertEquals(
            """
            أَسْتَغْفِرُ اللَّهَ

            (Three times).

            I seek the forgiveness of Allah.

            Narrated by Muslim, 1/414, no. 591.
            Hisn al-Muslim
            """.trimIndent(),
            dhikrQuote(dhikr, isArabic = false, book = "Hisn al-Muslim", reference = { "" }),
        )
        assertEquals(
            """
            أَسْتَغْفِرُ اللَّهَ

            (ثَلاَثَاً)

            مسلم، ١/ ٤١٤، برقم ٥٩١.
            حصن المسلم
            """.trimIndent(),
            dhikrQuote(dhikr, isArabic = true, book = "حصن المسلم", reference = { "" }),
        )
    }

    @Test
    fun onlyTheWordsOfAVerseThatTheBookQuotesAreShared() {
        val part = DhikrPart.Verses(VerseRange(43, 13, 14), firstWord = 3, lastWord = 2)
        val keys = listOf(VerseKey(43, 13), VerseKey(43, 14))
        val page = MushafPageContent(
            page = QuranPage(MushafEdition.MadaniV1, 490, emptyList()),
            surahName = "",
            juz = 25,
            hizb = 49,
            verseTexts = mapOf(keys[0] to "أ ب ۖ ت ث", keys[1] to "ج ح خ"),
            quarterStarts = emptyMap(),
        )
        val dhikr = DhikrUi(
            dhikr = AdhkarFixtures.peace.copy(parts = listOf(part), source = BookText("مسلم", "Muslim")),
            passages = listOf(
                Passage(
                    part,
                    Surah(43, "الزخرف", "Az-Zukhruf", "", 89, Revelation.Meccan, 489),
                    listOf(PassagePage(page, keys)),
                    "The meaning",
                ),
            ),
        )

        assertEquals(
            """
            ﴿ت ث (١٣) ج ح (١٤)﴾ [Az-Zukhruf]

            The meaning

            Muslim
            Book
            """.trimIndent(),
            dhikrQuote(dhikr, isArabic = false, book = "Book", reference = { it.surah.nameEnglish }),
        )
    }
}
