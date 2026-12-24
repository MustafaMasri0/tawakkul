package com.tawakkul.feature.reader

import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.PageLine
import com.tawakkul.core.model.QuranPage
import com.tawakkul.core.model.Revelation
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.Word
import com.tawakkul.core.testing.FakeQuranRepository

internal fun testQuran(): FakeQuranRepository {
    val verses = listOf(testVerse(1, 1, page = 1), testVerse(1, 2, page = 1)) +
        (1..8).map { ayah -> testVerse(2, ayah, page = 2 + (ayah - 1) / 2) } +
        (6..MushafEdition.MadaniV1.pageCount).map { page -> testVerse(3, page - 5, page = page) }
    val pages = verses.groupBy(Verse::page).map { (page, onPage) ->
        QuranPage(
            edition = MushafEdition.MadaniV1,
            number = page,
            lines = listOf(
                PageLine.Verses(
                    number = 1,
                    surah = onPage.first().key.surah,
                    centered = false,
                    words = onPage.mapIndexed { index, verse ->
                        Word(
                            id = verse.key.ayah * 10 + index,
                            verse = verse.key,
                            position = 1,
                            glyph = "x",
                            isVerseEnd = true,
                        )
                    },
                ),
            ),
        )
    }
    return FakeQuranRepository(
        surahs = listOf(surah(1, firstPage = 1), surah(2, firstPage = 2), surah(3, firstPage = 6)),
        verses = verses,
        pages = pages,
    )
}

internal fun testVerse(surah: Int, ayah: Int, page: Int) =
    Verse(key = VerseKey(surah, ayah), page = page, juz = 1, hizbQuarter = 1, textUthmani = "")

private fun surah(number: Int, firstPage: Int) = Surah(
    number = number,
    nameArabic = "",
    nameEnglish = "",
    meaning = "",
    verseCount = 0,
    revelation = Revelation.Meccan,
    firstPage = firstPage,
)
