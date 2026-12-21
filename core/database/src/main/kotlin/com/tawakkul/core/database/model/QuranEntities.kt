package com.tawakkul.core.database.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "edition")
data class EditionEntity(
    @PrimaryKey val id: Int,
    val name: String,
    @ColumnInfo(name = "page_count") val pageCount: Int,
)

@Entity(tableName = "surah")
data class SurahEntity(
    @PrimaryKey val number: Int,
    @ColumnInfo(name = "name_ar") val nameAr: String,
    @ColumnInfo(name = "name_en") val nameEn: String,
    val meaning: String,
    @ColumnInfo(name = "verse_count") val verseCount: Int,
    val revelation: String,
    @ColumnInfo(name = "first_page") val firstPage: Int,
)

@Entity(
    tableName = "verse",
    indices = [Index(value = ["surah", "ayah"], unique = true), Index("page")],
)
data class VerseEntity(
    @PrimaryKey val id: Int,
    val surah: Int,
    val ayah: Int,
    val page: Int,
    val juz: Int,
    @ColumnInfo(name = "hizb_quarter") val hizbQuarter: Int,
    @ColumnInfo(name = "text_uthmani") val textUthmani: String,
)

@Entity(tableName = "word", indices = [Index("verse_id")])
data class WordEntity(
    @PrimaryKey val id: Int,
    @ColumnInfo(name = "verse_id") val verseId: Int,
    val position: Int,
    val glyph: String,
    @ColumnInfo(name = "is_verse_end") val isVerseEnd: Boolean,
    @ColumnInfo(name = "text_simple") val textSimple: String,
)

@Fts4
@Entity(tableName = "verse_search")
data class VerseSearchEntity(
    @PrimaryKey @ColumnInfo(name = "rowid") val verseId: Int,
    @ColumnInfo(name = "text_simple") val textSimple: String,
)

@Entity(tableName = "page_line", primaryKeys = ["edition", "page", "line"])
data class PageLineEntity(
    val edition: Int,
    val page: Int,
    val line: Int,
    val type: String,
    val centered: Boolean,
    @ColumnInfo(name = "first_word") val firstWord: Int?,
    @ColumnInfo(name = "last_word") val lastWord: Int?,
    val surah: Int,
)
