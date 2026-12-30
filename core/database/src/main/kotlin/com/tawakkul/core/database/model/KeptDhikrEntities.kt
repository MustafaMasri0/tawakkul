package com.tawakkul.core.database.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_dhikr")
data class FavoriteDhikrEntity(@PrimaryKey val dhikr: Int, @ColumnInfo(name = "saved_at") val savedAt: Long)

@Entity(tableName = "own_dhikr")
data class OwnDhikrEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val text: String,
    val target: Int?,
    val times: Int,
)
