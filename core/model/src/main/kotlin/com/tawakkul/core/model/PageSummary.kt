package com.tawakkul.core.model

data class PageSummary(val page: Int, val juz: Int, val ranges: List<VerseRange>) {
    val firstVerse: VerseKey get() = VerseKey(ranges.first().surah, ranges.first().firstAyah)
}

data class VerseRange(val surah: Int, val firstAyah: Int, val lastAyah: Int)
