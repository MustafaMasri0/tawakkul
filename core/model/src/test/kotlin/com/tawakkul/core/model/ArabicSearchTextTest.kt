package com.tawakkul.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArabicSearchTextTest {
    @Test
    fun removesDiacriticsAndQuranicMarks() {
        assertEquals("بسم الله الرحمن الرحيم", ArabicSearchText.normalize("بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ"))
        assertEquals("ذلك الكتب لا ريب", ArabicSearchText.normalize("ذَٰلِكَ ٱلۡكِتَٰبُ لَا رَيۡبَۛ"))
    }

    @Test
    fun foldsHamzaForms() {
        assertEquals("اكبر", ArabicSearchText.normalize("أكبر"))
        assertEquals("الي", ArabicSearchText.normalize("إلى"))
        assertEquals("امن", ArabicSearchText.normalize("آمن"))
        assertEquals("الله", ArabicSearchText.normalize("ٱللَّه"))
        assertEquals("مومن", ArabicSearchText.normalize("مؤمن"))
        assertEquals("بير", ArabicSearchText.normalize("بئر"))
        assertEquals("شي", ArabicSearchText.normalize("شيء"))
    }

    @Test
    fun foldsAlifMaqsuraWithYa() {
        assertEquals("موسي", ArabicSearchText.normalize("موسى"))
        assertEquals("موسي", ArabicSearchText.normalize("موسی"))
    }

    @Test
    fun foldsTaMarbutaWithHa() {
        assertEquals("الصلاه", ArabicSearchText.normalize("الصلاة"))
    }

    @Test
    fun removesTatweel() {
        assertEquals("رحمه", ArabicSearchText.normalize("رحـــمة"))
    }

    @Test
    fun turnsEverythingElseIntoSingleSpaces() {
        assertEquals("قل هو الله احد", ArabicSearchText.normalize("  قُلۡ هُوَ ٱللَّهُ أَحَدٌ ١ "))
        assertEquals("", ArabicSearchText.normalize("page 42"))
    }

    @Test
    fun storedTextAndQueriesFoldTheSameWay() {
        val stored = ArabicSearchText.normalize("الصَّلَاةَ")
        assertEquals(stored, ArabicSearchText.normalize("الصلاة"))
        assertEquals(stored, ArabicSearchText.normalize(stored))
    }

    @Test
    fun searchFormsDropTheArticleAndItsPrefixes() {
        assertEquals(listOf("الرحمن", "رحمن"), ArabicSearchText.searchForms("الرحمن"))
        assertEquals(listOf("والارض", "ارض"), ArabicSearchText.searchForms("والارض"))
        assertEquals(listOf("ال"), ArabicSearchText.searchForms("ال"))
        assertEquals(listOf("الله"), ArabicSearchText.searchForms("الله"))
        assertEquals(listOf("رحيم"), ArabicSearchText.searchForms("رحيم"))
    }

    @Test
    fun detectsArabicScript() {
        assertTrue(ArabicSearchText.containsArabic("سورة 2"))
        assertFalse(ArabicSearchText.containsArabic("baqarah 2"))
    }

    @Test
    fun readsArabicScriptDigits() {
        assertEquals("2:255", ArabicSearchText.westernDigits("٢:٢٥٥"))
        assertEquals("42", ArabicSearchText.westernDigits("۴۲"))
    }
}
