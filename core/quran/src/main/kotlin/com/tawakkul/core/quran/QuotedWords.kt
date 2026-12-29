package com.tawakkul.core.quran

import com.tawakkul.core.model.DhikrPart
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.Word

internal fun DhikrPart.Verses?.holds(word: Word): Boolean {
    val positions = this?.positionsIn(word.verse) ?: return true
    return word.position in positions
}

internal fun MushafPageContent.quoting(quote: DhikrPart.Verses?): MushafPageContent {
    if (quote == null) return this
    return copy(
        verseTexts = verseTexts.mapValues { (verse, text) ->
            quote.positionsIn(verse)?.let { text.words(it) } ?: text
        },
    )
}

private fun DhikrPart.Verses.positionsIn(verse: VerseKey): IntRange? {
    val first = firstWord.takeIf { verse.ayah == range.firstAyah }
    val last = lastWord.takeIf { verse.ayah == range.lastAyah }
    return if (first == null && last == null) null else (first ?: 1)..(last ?: Int.MAX_VALUE)
}

private fun String.words(positions: IntRange): String {
    var position = 0
    return split(' ').filter { word ->
        if (word.any(Char::isLetter)) position++
        position in positions
    }.joinToString(" ")
}
