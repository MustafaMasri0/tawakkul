package com.tawakkul.feature.adhkar

import com.tawakkul.core.data.QuranRepository
import com.tawakkul.core.data.TranslationRepository
import com.tawakkul.core.model.Dhikr
import com.tawakkul.core.model.DhikrPart
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VerseRange
import com.tawakkul.core.quran.MushafPageContent
import com.tawakkul.core.quran.mushafPage
import javax.inject.Inject

class PassageLoader @Inject constructor(
    private val quran: QuranRepository,
    private val translations: TranslationRepository,
) {
    suspend fun load(dhikr: List<Dhikr>, language: String): Map<Int, List<Passage>> {
        val parts = dhikr.associate { it.id to it.parts.filterIsInstance<DhikrPart.Verses>() }
        val passages = load(parts.values.flatten(), language).associateBy(Passage::part)
        return parts.mapValues { (_, verses) -> verses.map(passages::getValue) }
    }

    suspend fun load(parts: Collection<DhikrPart.Verses>, language: String): List<Passage> {
        val pages = mutableMapOf<Int, MushafPageContent>()
        val surahs = quran.surahs()
        return parts.distinct().map { part ->
            val first = VerseKey(part.range.surah, part.range.firstAyah)
            val last = VerseKey(part.range.surah, part.range.lastAyah)
            Passage(
                part = part,
                surah = surahs.first { it.number == first.surah },
                pages = (first.ayah..last.ayah)
                    .mapNotNull { quran.verse(VerseKey(first.surah, it)) }
                    .groupBy(Verse::page, Verse::key)
                    .map { (page, verses) -> PassagePage(pages.getOrPut(page) { quran.mushafPage(page) }, verses) },
                translation = translations.translations(first, last, language).values.distinct()
                    .joinToString(" ") { it.text }
                    .ifEmpty { null },
            )
        }
    }
}

data class Passage(
    val part: DhikrPart.Verses,
    val surah: Surah,
    val pages: List<PassagePage>,
    val translation: String?,
) {
    val range: VerseRange get() = part.range
}

data class PassagePage(val content: MushafPageContent, val verses: List<VerseKey>)
