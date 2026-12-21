package com.tawakkul.feature.reader

import com.tawakkul.core.model.VerseKey
import org.junit.Assert.assertEquals
import org.junit.Test

class VerseQuoteTest {
    @Test
    fun quotesOneVerseWithItsReference() {
        val quote = verseQuote(listOf(VerseKey(112, 1) to "قُلْ هُوَ ٱللَّهُ أَحَدٌ"), "Al-Ikhlas 112:1")

        assertEquals("﴿قُلْ هُوَ ٱللَّهُ أَحَدٌ﴾ [Al-Ikhlas 112:1]", quote)
    }

    @Test
    fun quotesSeveralVersesAsOneNumberedBlock() {
        val quote = verseQuote(
            listOf(VerseKey(112, 1) to "قُلْ هُوَ ٱللَّهُ أَحَدٌ", VerseKey(112, 2) to "ٱللَّهُ ٱلصَّمَدُ"),
            "Al-Ikhlas 112:1–2",
        )

        assertEquals("﴿قُلْ هُوَ ٱللَّهُ أَحَدٌ (١) ٱللَّهُ ٱلصَّمَدُ (٢)﴾ [Al-Ikhlas 112:1–2]", quote)
    }

    @Test
    fun appendsTheTranslationWhenThereIsOne() {
        val quote = verseQuote(
            verses = listOf(VerseKey(112, 1) to "قُلْ هُوَ ٱللَّهُ أَحَدٌ", VerseKey(112, 2) to "ٱللَّهُ ٱلصَّمَدُ"),
            reference = "Al-Ikhlas 112:1–2",
            translations = mapOf(
                VerseKey(112, 1) to "Say, He is Allah, [who is] One,",
                VerseKey(112, 2) to "Allah, the Eternal Refuge.",
            ),
        )

        assertEquals(
            "﴿قُلْ هُوَ ٱللَّهُ أَحَدٌ (١) ٱللَّهُ ٱلصَّمَدُ (٢)﴾ [Al-Ikhlas 112:1–2]\n\n" +
                "(1) Say, He is Allah, [who is] One, (2) Allah, the Eternal Refuge.",
            quote,
        )
    }
}
