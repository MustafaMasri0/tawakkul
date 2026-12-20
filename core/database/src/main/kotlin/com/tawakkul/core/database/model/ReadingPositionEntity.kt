package com.tawakkul.core.database.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reading_position")
data class ReadingPositionEntity(@PrimaryKey val edition: Int, val surah: Int, val ayah: Int)
