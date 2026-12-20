package com.tawakkul.core.quran

import androidx.compose.runtime.Immutable
import com.tawakkul.core.model.HizbQuarter
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.QuranPage
import com.tawakkul.core.model.VerseKey

@Immutable
data class MushafPageContent(
    val page: QuranPage,
    val surahName: String,
    val juz: Int,
    val hizb: Int,
    val verseTexts: Map<VerseKey, String>,
    val quarterStarts: Map<VerseKey, HizbQuarter>,
) {
    val number: Int get() = page.number
}

suspend fun QuranRepository.mushafPage(
    number: Int,
    edition: MushafEdition = MushafEdition.MadaniV1,
): MushafPageContent {
    val page = page(number, edition)
    val verses = pageVerses(number, edition)
    val first = verses.first()
    val surahName = surahs().first { it.number == first.key.surah }.nameArabic
    return MushafPageContent(
        page = page,
        surahName = surahName,
        juz = first.juz,
        hizb = (first.hizbQuarter - 1) / HizbQuarter.QUARTERS_PER_HIZB + 1,
        verseTexts = verses.associate { it.key to it.textUthmani },
        quarterStarts = hizbQuarterStarts(number, edition)
            .filterNot { it.key == VerseKey(1, 1) }
            .associate { it.key to HizbQuarter(it.hizbQuarter, it.key, it.page) },
    )
}
