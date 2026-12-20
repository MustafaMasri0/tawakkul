package com.tawakkul.core.testing

import com.tawakkul.core.model.Juz
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.PageSummary
import com.tawakkul.core.model.QuranPage
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.quran.QuranRepository

class FakeQuranRepository(
    var surahs: List<Surah> = emptyList(),
    var verses: List<Verse> = emptyList(),
    var juzs: List<Juz> = emptyList(),
    var pages: List<QuranPage> = emptyList(),
    var pageSummaries: List<PageSummary> = emptyList(),
) : QuranRepository {
    override suspend fun page(number: Int, edition: MushafEdition): QuranPage =
        pages.firstOrNull { it.number == number && it.edition == edition } ?: QuranPage(edition, number, emptyList())

    override suspend fun verse(key: VerseKey, edition: MushafEdition): Verse? = verses.find { it.key == key }

    override suspend fun surahs(): List<Surah> = surahs

    override suspend fun juzs(): List<Juz> = juzs

    override suspend fun pageSummary(page: Int, edition: MushafEdition): PageSummary =
        pageSummaries.first { it.page == page }

    override suspend fun surahLastPage(surah: Int): Int = verses.filter { it.key.surah == surah }.maxOf(Verse::page)

    override suspend fun pageVerses(page: Int, edition: MushafEdition): List<Verse> = verses.filter { it.page == page }

    override suspend fun hizbQuarterStarts(page: Int, edition: MushafEdition): List<Verse> =
        verses.filterIndexed { index, verse ->
            verse.page == page && (index == 0 || verses[index - 1].hizbQuarter != verse.hizbQuarter)
        }
}
