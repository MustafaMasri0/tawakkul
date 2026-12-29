package com.tawakkul.core.testing

import com.tawakkul.core.data.AdhkarRepository
import com.tawakkul.core.model.AdhkarChapter
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.Dhikr
import com.tawakkul.core.model.DhikrPart
import com.tawakkul.core.model.SetDhikr
import com.tawakkul.core.model.TranslationSearchText

class FakeAdhkarRepository(
    var chapters: List<AdhkarChapter> = emptyList(),
    var dhikr: List<Dhikr> = emptyList(),
    var sets: Map<AdhkarSet, List<SetDhikr>> = emptyMap(),
) : AdhkarRepository {
    override suspend fun chapters(): List<AdhkarChapter> = chapters

    override suspend fun chapter(number: Int): List<Dhikr> = dhikr.filter { it.chapter == number }

    override suspend fun set(set: AdhkarSet): List<SetDhikr> = sets[set].orEmpty()

    override suspend fun dhikr(ids: List<Int>): List<Dhikr> = ids.mapNotNull { id -> dhikr.find { it.id == id } }

    override suspend fun search(query: String): List<Dhikr> {
        val words = TranslationSearchText.words(query)
        if (words.isEmpty()) return emptyList()
        return dhikr.filter { dhikr ->
            val text = TranslationSearchText.words(dhikr.parts.joinToString(" ", transform = ::text))
            words.all { word -> text.any { it.startsWith(word) } }
        }
    }

    private fun text(part: DhikrPart): String = when (part) {
        is DhikrPart.Words -> listOfNotNull(part.arabic, part.transliteration, part.translation).joinToString(" ")
        is DhikrPart.Note -> "${part.text.arabic} ${part.text.english}"
        is DhikrPart.Verses -> ""
    }
}
