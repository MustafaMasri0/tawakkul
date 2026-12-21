package com.tawakkul.core.model

data class VerseMatch(val verse: Verse, val words: List<MatchWord>)

data class MatchWord(val glyph: String, val matched: Boolean)
