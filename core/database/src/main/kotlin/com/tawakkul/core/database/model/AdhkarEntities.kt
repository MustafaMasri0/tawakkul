package com.tawakkul.core.database.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "chapter")
data class ChapterEntity(
    @PrimaryKey val number: Int,
    @ColumnInfo(name = "title_ar") val titleAr: String,
    @ColumnInfo(name = "title_en") val titleEn: String,
)

@Entity(tableName = "dhikr", indices = [Index(value = ["chapter", "position"], unique = true)])
data class DhikrEntity(
    @PrimaryKey val id: Int,
    val chapter: Int,
    val position: Int,
    val count: Int?,
    val enough: Int?,
    @ColumnInfo(name = "is_shared_for_the_day") val isSharedForTheDay: Boolean,
    @ColumnInfo(name = "source_ar") val sourceAr: String,
    @ColumnInfo(name = "source_en") val sourceEn: String,
    @ColumnInfo(name = "virtue_ar") val virtueAr: String?,
    @ColumnInfo(name = "virtue_en") val virtueEn: String?,
    @ColumnInfo(name = "explanation_ar") val explanationAr: String?,
    @ColumnInfo(name = "explanation_en") val explanationEn: String?,
)

@Entity(tableName = "dhikr_part", primaryKeys = ["dhikr", "position"])
data class DhikrPartEntity(
    val dhikr: Int,
    val position: Int,
    val words: String?,
    val transliteration: String?,
    val translation: String?,
    @ColumnInfo(name = "note_ar") val noteAr: String?,
    @ColumnInfo(name = "note_en") val noteEn: String?,
    val surah: Int?,
    @ColumnInfo(name = "first_ayah") val firstAyah: Int?,
    @ColumnInfo(name = "last_ayah") val lastAyah: Int?,
    @ColumnInfo(name = "first_word") val firstWord: Int?,
    @ColumnInfo(name = "last_word") val lastWord: Int?,
)

@Entity(tableName = "adhkar_set_dhikr", primaryKeys = ["adhkar_set", "position"])
data class AdhkarSetDhikrEntity(
    @ColumnInfo(name = "adhkar_set") val adhkarSet: String,
    val position: Int,
    val dhikr: Int,
    val prayers: String?,
)

@Fts4
@Entity(tableName = "dhikr_search")
data class DhikrSearchEntity(@PrimaryKey @ColumnInfo(name = "rowid") val dhikr: Int, val text: String)
