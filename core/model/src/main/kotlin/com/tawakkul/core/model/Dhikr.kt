package com.tawakkul.core.model

data class BookText(val arabic: String, val english: String)

data class AdhkarChapter(val number: Int, val title: BookText, val isCounted: Boolean)

data class Dhikr(
    val id: Int,
    val chapter: Int,
    val parts: List<DhikrPart>,
    val count: DhikrCount?,
    val source: BookText,
    val virtue: BookText? = null,
    val explanation: BookText? = null,
)

data class DhikrCount(val full: Int, val enough: Int = full, val isSharedForTheDay: Boolean = false)

sealed interface DhikrPart {
    data class Words(val arabic: String, val transliteration: String?, val translation: String?) : DhikrPart

    data class Note(val text: BookText) : DhikrPart

    data class Verses(val range: VerseRange, val firstWord: Int? = null, val lastWord: Int? = null) : DhikrPart {
        val isPartial: Boolean get() = firstWord != null || lastWord != null
    }
}
