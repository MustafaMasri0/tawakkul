package com.tawakkul.feature.contentssearch.search

import com.tawakkul.core.model.PageSummary
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VerseRange
import com.tawakkul.core.testing.FakeQuranRepository
import com.tawakkul.feature.contentssearch.contents.ContentsFixtures

internal object SearchFixtures {
    val verses = listOf(
        Verse(
            VerseKey(1, 1),
            page = 1,
            juz = 1,
            hizbQuarter = 1,
            textUthmani = "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ",
        ),
        Verse(
            VerseKey(1, 2),
            page = 1,
            juz = 1,
            hizbQuarter = 1,
            textUthmani = "ٱلۡحَمۡدُ لِلَّهِ رَبِّ ٱلۡعَٰلَمِينَ",
        ),
        Verse(VerseKey(1, 3), page = 1, juz = 1, hizbQuarter = 1, textUthmani = "رَحۡمَةً وَرَحِيمٍ"),
    )

    val page300 = PageSummary(page = 300, juz = 15, ranges = listOf(VerseRange(6, 1, 9), VerseRange(7, 1, 3)))

    fun repository(): FakeQuranRepository = ContentsFixtures.repository().apply {
        verses = ContentsFixtures.verses + SearchFixtures.verses
        pageSummaries = pageSummaries + page300
    }
}
