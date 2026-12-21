package com.tawakkul.core.database.model

import androidx.room.ColumnInfo

data class SearchWordRow(
    @ColumnInfo(name = "verse_id") val verseId: Int,
    val glyph: String,
    @ColumnInfo(name = "is_verse_end") val isVerseEnd: Boolean,
    @ColumnInfo(name = "text_simple") val textSimple: String,
)
