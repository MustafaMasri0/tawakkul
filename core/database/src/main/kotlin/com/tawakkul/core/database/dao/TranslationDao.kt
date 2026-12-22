package com.tawakkul.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import com.tawakkul.core.database.model.TranslationEntryEntity

@Dao
interface TranslationDao {
    @Query("SELECT * FROM entry WHERE from_verse <= :lastVerse AND to_verse >= :firstVerse ORDER BY from_verse")
    suspend fun entries(firstVerse: Int, lastVerse: Int): List<TranslationEntryEntity>

    @Query("SELECT name FROM info")
    suspend fun name(): String

    @Query("SELECT COUNT(*) FROM entry_search WHERE entry_search MATCH :match")
    suspend fun countMatches(match: String): Int

    @Query(
        """
        SELECT entry.* FROM entry_search JOIN entry ON entry.from_verse = entry_search.rowid
        WHERE entry_search MATCH :match ORDER BY entry.from_verse LIMIT :limit OFFSET :offset
        """,
    )
    suspend fun matchingEntries(match: String, offset: Int, limit: Int): List<TranslationEntryEntity>
}
