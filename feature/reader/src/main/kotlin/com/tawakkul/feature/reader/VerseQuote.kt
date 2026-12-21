package com.tawakkul.feature.reader

import com.tawakkul.core.designsystem.component.formatArabicNumber
import com.tawakkul.core.model.VerseKey

internal fun verseQuote(
    verses: List<Pair<VerseKey, String>>,
    reference: String,
    translations: Map<VerseKey, String> = emptyMap(),
): String {
    val single = verses.size == 1
    val arabic = verses.joinToString(" ") { (key, text) ->
        if (single) text else "$text (${formatArabicNumber(key.ayah)})"
    }
    val translated = verses.mapNotNull { (key, _) ->
        translations[key]?.let { if (single) it else "(${key.ayah}) $it" }
    }
    return buildString {
        append("﴿").append(arabic).append("﴾ [").append(reference).append(']')
        if (translated.isNotEmpty()) append("\n\n").append(translated.joinToString(" "))
    }
}
