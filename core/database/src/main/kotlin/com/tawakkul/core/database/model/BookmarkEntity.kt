package com.tawakkul.core.database.model

import androidx.room.ColumnInfo
import androidx.room.Entity

@Entity(tableName = "bookmark", primaryKeys = ["edition", "surah", "ayah", "kind"])
data class BookmarkEntity(
    val edition: Int,
    val surah: Int,
    val ayah: Int,
    val kind: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)
