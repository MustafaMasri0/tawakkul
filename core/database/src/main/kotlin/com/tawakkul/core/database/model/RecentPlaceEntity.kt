package com.tawakkul.core.database.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "recent_place", indices = [Index("edition", "surah", "ayah", unique = true)])
data class RecentPlaceEntity(
    val edition: Int,
    val surah: Int,
    val ayah: Int,
    @ColumnInfo(name = "left_at") val leftAt: Long,
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
)
