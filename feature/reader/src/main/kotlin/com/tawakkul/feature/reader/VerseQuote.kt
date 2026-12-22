package com.tawakkul.feature.reader

import com.tawakkul.core.designsystem.component.formatArabicNumber
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VerseTranslation

internal fun verseQuote(
    verses: List<Pair<VerseKey, String>>,
    reference: String,
    translations: List<VerseTranslation> = emptyList(),
    ayahs: (first: Int, last: Int) -> String = { first, last -> if (first == last) "$first" else "$first–$last" },
): String {
    val single = verses.size == 1
    val arabic = verses.joinToString(" ") { (key, text) ->
        if (single) text else "$text (${formatArabicNumber(key.ayah)})"
    }
    val translated = translations.distinct().joinToString(if (single) "" else " ") { (range, text) ->
        if (single && range.firstAyah == range.lastAyah) text else "(${ayahs(range.firstAyah, range.lastAyah)}) $text"
    }
    return buildString {
        append("﴿").append(arabic).append("﴾ [").append(reference).append(']')
        if (translated.isNotEmpty()) append("\n\n").append(translated)
    }
}
