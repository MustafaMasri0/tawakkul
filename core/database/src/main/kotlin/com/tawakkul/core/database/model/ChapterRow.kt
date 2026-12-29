package com.tawakkul.core.database.model

import androidx.room.ColumnInfo
import androidx.room.Embedded

data class ChapterRow(@Embedded val chapter: ChapterEntity, @ColumnInfo(name = "is_counted") val isCounted: Boolean)
