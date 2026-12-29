package com.tawakkul.core.data

import com.tawakkul.core.model.AdhkarChapter
import com.tawakkul.core.model.AdhkarMatches
import com.tawakkul.core.model.Dhikr
import com.tawakkul.core.model.DhikrMatch
import com.tawakkul.core.model.DhikrPart
import com.tawakkul.core.model.MatchedText
import com.tawakkul.core.model.TranslationSearchText

internal fun SearchQuery.matchesAmong(chapters: List<AdhkarChapter>, dhikr: List<Dhikr>): AdhkarMatches {
    val titled = chapters.filter { chapter ->
        listOf(chapter.title.arabic, chapter.title.english).any { isAllIn(TranslationSearchText.words(it)) }
    }
    val byNumber = chapters.associateBy(AdhkarChapter::number)
    return AdhkarMatches(
        chapters = titled,
        dhikr = dhikr.filter { it.chapter !in titled.map(AdhkarChapter::number) || isAllInOneTextOf(it) }
            .map { DhikrMatch(it, byNumber.getValue(it.chapter), bestTextOf(it)) },
    )
}

private fun SearchQuery.isAllInOneTextOf(dhikr: Dhikr) = dhikr.texts().any { isAllIn(TranslationSearchText.words(it)) }

private fun SearchQuery.bestTextOf(dhikr: Dhikr): MatchedText? {
    val text = dhikr.texts().maxByOrNull { wordsFoundIn(TranslationSearchText.words(it)) } ?: return null
    val matches = TranslationSearchText.tokens(text).filter { matches(it.word) }.map { it.range }
    return if (matches.isEmpty()) null else MatchedText(text, matches)
}

private fun Dhikr.texts(): List<String> {
    val words = parts.filterIsInstance<DhikrPart.Words>()
    val notes = parts.filterIsInstance<DhikrPart.Note>()
    return words.map(DhikrPart.Words::arabic) + words.mapNotNull(DhikrPart.Words::translation) +
        words.mapNotNull(DhikrPart.Words::transliteration) + notes.flatMap { listOf(it.text.arabic, it.text.english) }
}
