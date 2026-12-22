package com.tawakkul.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import com.tawakkul.core.database.model.SearchWordRow
import com.tawakkul.core.database.model.VerseEntity

@Dao
interface QuranSearchDao {
    @Query("SELECT * FROM verse WHERE id = :id")
    suspend fun verseById(id: Int): VerseEntity?

    @Query("SELECT * FROM verse WHERE id IN (:ids) ORDER BY id")
    suspend fun versesByIds(ids: List<Int>): List<VerseEntity>

    @Query("SELECT COUNT(*) FROM verse_search WHERE verse_search MATCH :match")
    suspend fun countMatches(match: String): Int

    @Query(
        """
        SELECT verse.* FROM verse_search JOIN verse ON verse.id = verse_search.rowid
        WHERE verse_search MATCH :match ORDER BY verse.id LIMIT :limit OFFSET :offset
        """,
    )
    suspend fun matchingVerses(match: String, offset: Int, limit: Int): List<VerseEntity>

    @Query(
        """
        SELECT verse_id, glyph, is_verse_end, text_simple FROM word
        WHERE verse_id IN (:verses) ORDER BY id
        """,
    )
    suspend fun verseWords(verses: List<Int>): List<SearchWordRow>
}
