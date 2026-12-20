package com.tawakkul.core.database.model

import androidx.room.ColumnInfo

data class VerseStart(
    @ColumnInfo(name = "hizb_quarter") val hizbQuarter: Int,
    val juz: Int,
    val surah: Int,
    val ayah: Int,
    val page: Int,
)
