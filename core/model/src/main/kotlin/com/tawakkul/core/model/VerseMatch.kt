package com.tawakkul.core.model

data class VerseMatch(val verse: Verse, val words: List<MatchWord>, val translation: MatchedTranslation? = null)

data class MatchWord(val glyph: String, val matched: Boolean)

data class MatchedTranslation(val range: VerseRange, val text: String, val matches: List<IntRange>)
