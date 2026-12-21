package com.tawakkul.feature.reader

import com.tawakkul.core.model.Revelation
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.VerseKey
import org.junit.Assert.assertEquals
import org.junit.Test

class VerseIndexTest {
    private val index = VerseIndex(listOf(surah(1, verses = 7), surah(2, verses = 286), surah(3, verses = 200)))

    @Test
    fun countsEveryVerse() {
        assertEquals(493, index.count)
    }

    @Test
    fun findsEachVerseByItsPlaceAndBack() {
        val keys = (0 until index.count).map(index::verseAt)

        assertEquals(listOf(VerseKey(1, 1), VerseKey(1, 7), VerseKey(2, 1)), listOf(keys[0], keys[6], keys[7]))
        assertEquals(VerseKey(3, 200), keys.last())
        assertEquals((0 until index.count).toList(), keys.map(index::indexOf))
    }

    private fun surah(number: Int, verses: Int) = Surah(
        number = number,
        nameArabic = "",
        nameEnglish = "",
        meaning = "",
        verseCount = verses,
        revelation = Revelation.Meccan,
        firstPage = 1,
    )
}
