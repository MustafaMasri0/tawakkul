package com.tawakkul.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class SurahProgressTest {
    @Test
    fun countsThePagesAfterTheOneBeingRead() {
        val progress = alBaqarah.progressAt(page = 42, lastPage = 49)

        assertEquals(alBaqarah, progress.surah)
        assertEquals(7, progress.pagesLeft)
        assertEquals(41f / 48, progress.fraction)
    }

    @Test
    fun startsWithTheFirstPageRead() {
        assertEquals(1f / 48, alBaqarah.progressAt(page = 2, lastPage = 49).fraction)
    }

    @Test
    fun isCompleteOnTheLastPage() {
        val progress = alBaqarah.progressAt(page = 49, lastPage = 49)

        assertEquals(0, progress.pagesLeft)
        assertEquals(1f, progress.fraction)
    }

    @Test
    fun countsFromTheLastPageOnScreen() {
        val progress = alBaqarah.progressAt(page = 41, lastPage = 49).ahead(page = 41, shown = 42)

        assertEquals(7, progress.pagesLeft)
        assertEquals(41f / 48, progress.fraction)
    }

    @Test
    fun aSurahEndingOnTheFirstOfTwoPagesIsComplete() {
        val progress = alBaqarah.progressAt(page = 49, lastPage = 49).ahead(page = 49, shown = 50)

        assertEquals(0, progress.pagesLeft)
        assertEquals(1f, progress.fraction)
    }

    private val alBaqarah = Surah(
        number = 2,
        nameArabic = "البقرة",
        nameEnglish = "Al-Baqarah",
        meaning = "The Cow",
        verseCount = 286,
        revelation = Revelation.Medinan,
        firstPage = 2,
    )
}
