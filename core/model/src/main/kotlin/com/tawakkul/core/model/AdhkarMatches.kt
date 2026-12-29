package com.tawakkul.core.model

data class AdhkarMatches(val chapters: List<AdhkarChapter> = emptyList(), val dhikr: List<DhikrMatch> = emptyList()) {
    val isEmpty: Boolean get() = chapters.isEmpty() && dhikr.isEmpty()
}

data class DhikrMatch(val dhikr: Dhikr, val chapter: AdhkarChapter, val text: MatchedText?)

data class MatchedText(val text: String, val matches: List<IntRange>)
