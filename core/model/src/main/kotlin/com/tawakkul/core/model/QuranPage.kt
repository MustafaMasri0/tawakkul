package com.tawakkul.core.model

data class QuranPage(val edition: MushafEdition, val number: Int, val lines: List<PageLine>) {
    val verses: List<VerseKey>
        get() = lines.filterIsInstance<PageLine.Verses>().flatMap { line -> line.words.map(Word::verse) }.distinct()
}

sealed interface PageLine {
    val number: Int
    val surah: Int

    data class SurahName(override val number: Int, override val surah: Int) : PageLine

    data class Basmala(override val number: Int, override val surah: Int) : PageLine

    data class Verses(
        override val number: Int,
        override val surah: Int,
        val centered: Boolean,
        val words: List<Word>,
    ) : PageLine
}

data class Word(val id: Int, val verse: VerseKey, val position: Int, val glyph: String, val isVerseEnd: Boolean)
