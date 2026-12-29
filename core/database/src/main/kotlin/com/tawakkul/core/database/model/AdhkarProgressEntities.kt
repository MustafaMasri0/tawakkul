package com.tawakkul.core.database.model

import androidx.room.ColumnInfo
import androidx.room.Entity

@Entity(tableName = "adhkar_said", primaryKeys = ["adhkar_set", "dhikr"])
data class AdhkarSaidEntity(
    @ColumnInfo(name = "adhkar_set") val set: String,
    val dhikr: Int,
    val times: Int,
    @ColumnInfo(name = "touched_at") val touchedAt: Long,
)

@Entity(tableName = "adhkar_place", primaryKeys = ["adhkar_set"])
data class AdhkarPlaceEntity(
    @ColumnInfo(name = "adhkar_set") val set: String,
    val dhikr: Int?,
    @ColumnInfo(name = "is_done") val isDone: Boolean,
    @ColumnInfo(name = "touched_at") val touchedAt: Long,
)
