package com.tawakkul.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import com.tawakkul.core.database.model.TranslationEntryEntity

@Dao
interface TranslationDao {
    @Query("SELECT * FROM entry WHERE from_verse <= :lastVerse AND to_verse >= :firstVerse ORDER BY from_verse")
    suspend fun entries(firstVerse: Int, lastVerse: Int): List<TranslationEntryEntity>
}
