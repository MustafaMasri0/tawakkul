package com.tawakkul.feature.contentssearch.search

import com.tawakkul.core.model.Juz
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.quran.QuranRepository
import com.tawakkul.core.quran.QuranSearchRepository

internal data class GoToOffer(val rows: List<GoToRow>, val missingVerse: MissingVerse?)

internal class GoToLookup(
    private val quran: QuranRepository,
    private val search: QuranSearchRepository,
    private val edition: MushafEdition,
    private val surahs: List<Surah>,
    private val juzs: List<Juz>,
) {
    private val parser = GoToParser(surahs, edition.pageCount)

    suspend fun find(text: String): GoToOffer {
        val rows = mutableListOf<GoToRow>()
        var missing: MissingVerse? = null
        parser.parse(text).forEach { target ->
            when (target) {
                is GoToTarget.Surah -> rows += GoToRow.OpenSurah(surahs[target.number - 1])

                is GoToTarget.Page -> rows += GoToRow.OpenPage(quran.pageSummary(target.number, edition))

                is GoToTarget.Juz -> rows += GoToRow.OpenJuz(juzs[target.number - 1])

                is GoToTarget.Verse -> {
                    val surah = surahs[target.surah - 1]
                    if (target.ayah <= surah.verseCount) {
                        rows += GoToRow.OpenVerse(surah, target.ayah, page(VerseKey(surah.number, target.ayah)))
                    } else {
                        missing = missingVerse(surah, target.ayah)
                    }
                }
            }
        }
        return GoToOffer(rows = if (missing == null) rows else emptyList(), missingVerse = missing)
    }

    private suspend fun missingVerse(surah: Surah, ayah: Int): MissingVerse {
        val last = GoToRow.OpenVerse(
            surah,
            surah.verseCount,
            page(VerseKey(surah.number, surah.verseCount)),
            VerseNote.LastOfSurah,
        )
        val page = if (ayah in edition.pages) GoToRow.OpenPage(quran.pageSummary(ayah, edition)) else null
        val counted = search.verseAt(ayah)?.let { verse ->
            GoToRow.OpenVerse(surahs[verse.key.surah - 1], verse.key.ayah, verse.page, VerseNote.CountedFromStart)
        }
        return MissingVerse(surah, ayah, listOfNotNull(last, page, counted))
    }

    private suspend fun page(key: VerseKey): Int = checkNotNull(quran.verse(key, edition)).page
}
