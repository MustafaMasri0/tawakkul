package com.tawakkul.core.database.model

import androidx.room.ColumnInfo

data class WordWithVerse(
    val id: Int,
    val surah: Int,
    val ayah: Int,
    val position: Int,
    val glyph: String,
    @ColumnInfo(name = "is_verse_end") val isVerseEnd: Boolean,
)
