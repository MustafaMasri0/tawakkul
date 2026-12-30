package com.tawakkul.core.testing

import com.tawakkul.core.data.AdhkarRepository
import com.tawakkul.core.model.AdhkarChapter
import com.tawakkul.core.model.AdhkarMatches
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.Dhikr
import com.tawakkul.core.model.DhikrMatch
import com.tawakkul.core.model.DhikrPart
import com.tawakkul.core.model.MatchedText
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

    override suspend fun search(query: String): AdhkarMatches {
        val words = TranslationSearchText.words(query)
        if (words.isEmpty()) return AdhkarMatches()
        return AdhkarMatches(
            chapters = chapters.filter { areIn("${it.title.arabic} ${it.title.english}", words) },
            dhikr = dhikr.mapNotNull { dhikr ->
                dhikr.parts.map(::text).firstOrNull { areIn(it, words) }?.let { text ->
                    DhikrMatch(dhikr, chapters.first { it.number == dhikr.chapter }, text.matching(words))
                }
            },
        )
    }

    private fun areIn(text: String, words: List<String>): Boolean {
        val found = TranslationSearchText.words(text)
        return words.all { word -> found.any { it.startsWith(word) } }
    }

    private fun String.matching(words: List<String>) = MatchedText(
        text = this,
        matches = TranslationSearchText.tokens(this).filter { words.any(it.word::startsWith) }.map { it.range },
    )

    private fun text(part: DhikrPart): String = when (part) {
        is DhikrPart.Words -> listOfNotNull(part.arabic, part.transliteration, part.translation).joinToString(" ")
        is DhikrPart.Note -> "${part.text.arabic} ${part.text.english}"
        is DhikrPart.Verses -> ""
    }
}
