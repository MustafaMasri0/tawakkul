package com.tawakkul.feature.adhkar

import com.tawakkul.core.designsystem.component.formatArabicNumber
import com.tawakkul.core.model.BookText
import com.tawakkul.core.model.DhikrPart
import com.tawakkul.core.model.VerseKey

internal fun dhikrQuote(
    dhikr: DhikrUi,
    isArabic: Boolean,
    book: String,
    reference: (Passage) -> String,
    meaning: (Passage) -> String? = Passage::translation,
): String {
    val said = dhikr.dhikr.parts.mapNotNull { part ->
        when (part) {
            is DhikrPart.Words -> part.arabic

            is DhikrPart.Note -> part.text.inLanguage(isArabic)

            is DhikrPart.Verses -> dhikr.passages.find { it.part == part }?.let { passage ->
                "﴿${passage.quoted()}﴾ [${reference(passage)}]"
            }
        }
    }
    val meanings = if (isArabic) {
        emptyList()
    } else {
        dhikr.dhikr.parts.mapNotNull { (it as? DhikrPart.Words)?.translation } +
            dhikr.passages.mapNotNull(meaning)
    }
    val credit = listOf(dhikr.dhikr.source.inLanguage(isArabic), book).joinToString("\n")
    return (said + meanings + credit).joinToString("\n\n")
}

private fun BookText.inLanguage(isArabic: Boolean) = if (isArabic) arabic else english

private fun Passage.quoted(): String {
    val single = range.firstAyah == range.lastAyah
    return pages.flatMap { page -> page.verses.map { it to page.content.verseTexts[it].orEmpty() } }
        .joinToString(" ") { (verse, text) ->
            val words = text.quotedWords(verse, part)
            if (single) words else "$words (${formatArabicNumber(verse.ayah)})"
        }
}

private fun String.quotedWords(verse: VerseKey, part: DhikrPart.Verses): String {
    val first = part.firstWord.takeIf { verse.ayah == part.range.firstAyah }
    val last = part.lastWord.takeIf { verse.ayah == part.range.lastAyah }
    if (first == null && last == null) return this
    val words = words()
    return words.subList((first ?: 1) - 1, minOf(last ?: words.size, words.size)).joinToString(" ")
}

private fun String.words(): List<String> = split(' ').fold(emptyList()) { words, token ->
    when {
        token.any(Char::isLetter) -> words + token
        words.isEmpty() -> words
        else -> words.dropLast(1) + "${words.last()} $token"
    }
}
