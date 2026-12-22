package com.tawakkul.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class TranslationSearchTextTest {
    @Test
    fun foldsCaseAndAccents() {
        assertEquals(listOf("ibrahim"), TranslationSearchText.words("Ibrāhīm"))
        assertEquals(TranslationSearchText.words("ibrahim"), TranslationSearchText.words("IBRĀHĪM"))
        assertEquals(listOf("al", "haram", "suad"), TranslationSearchText.words("al-Ḥarām Ṣuʿād"))
        assertEquals(listOf("ibrahim"), TranslationSearchText.words("Ibra\u0304hi\u0304m"))
    }

    @Test
    fun ignoresApostrophes() {
        assertEquals(listOf("quran"), TranslationSearchText.words("Qur’ān"))
        assertEquals(TranslationSearchText.words("Quran"), TranslationSearchText.words("Qur'an"))
        assertEquals(listOf("kabah", "allahs", "partners"), TranslationSearchText.words("Kaʿbah, Allāh's 'partners'"))
    }

    @Test
    fun foldsArabicLikeTheVerseSearch() {
        assertEquals(ArabicSearchText.words("الصَّلَاةَ إلى"), TranslationSearchText.words("الصَّلَاةَ إلى"))
    }

    @Test
    fun readsDigitsInBothScripts() {
        assertEquals(listOf("page", "42"), TranslationSearchText.words("page ٤٢"))
    }

    @Test
    fun pointsEachWordAtItsPlaceInTheText() {
        val text = "[All] praise is [due] to 'Allāh', رَبِّ."
        val words = TranslationSearchText.tokens(text).map { text.substring(it.range) }

        assertEquals(listOf("All", "praise", "is", "due", "to", "Allāh", "رَبِّ"), words)
    }
}
