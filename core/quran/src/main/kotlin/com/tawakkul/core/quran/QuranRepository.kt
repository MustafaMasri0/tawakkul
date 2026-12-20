package com.tawakkul.core.quran

import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.QuranPage
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey

interface QuranRepository {
    suspend fun page(number: Int, edition: MushafEdition = MushafEdition.MadaniV1): QuranPage

    suspend fun verse(key: VerseKey, edition: MushafEdition = MushafEdition.MadaniV1): Verse?

    suspend fun surahs(): List<Surah>

    suspend fun surahLastPage(surah: Int): Int

    suspend fun pageVerses(page: Int, edition: MushafEdition = MushafEdition.MadaniV1): List<Verse>

    suspend fun hizbQuarterStarts(page: Int, edition: MushafEdition = MushafEdition.MadaniV1): List<Verse>
}
