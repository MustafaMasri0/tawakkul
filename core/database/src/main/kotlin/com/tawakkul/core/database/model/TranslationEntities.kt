package com.tawakkul.core.database.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "info")
data class TranslationInfoEntity(
    @PrimaryKey val id: String,
    val name: String,
    val language: String,
    val author: String,
    val type: String,
    val version: Int,
)

@Entity(tableName = "entry")
data class TranslationEntryEntity(
    @PrimaryKey @ColumnInfo(name = "from_verse") val fromVerse: Int,
    @ColumnInfo(name = "to_verse") val toVerse: Int,
    val text: String,
)
