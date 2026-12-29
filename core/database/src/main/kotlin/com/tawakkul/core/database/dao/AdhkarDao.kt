package com.tawakkul.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import com.tawakkul.core.database.model.AdhkarSetDhikrEntity
import com.tawakkul.core.database.model.ChapterRow
import com.tawakkul.core.database.model.DhikrEntity
import com.tawakkul.core.database.model.DhikrPartEntity

@Dao
interface AdhkarDao {
    @Query(
        """
        SELECT chapter.*, EXISTS (
            SELECT 1 FROM dhikr WHERE dhikr.chapter = chapter.number AND dhikr.count IS NOT NULL
        ) AS is_counted
        FROM chapter ORDER BY number
        """,
    )
    suspend fun chapters(): List<ChapterRow>

    @Query("SELECT * FROM dhikr WHERE chapter = :chapter ORDER BY position")
    suspend fun chapterDhikr(chapter: Int): List<DhikrEntity>

    @Query("SELECT * FROM dhikr WHERE id IN (:ids)")
    suspend fun dhikr(ids: List<Int>): List<DhikrEntity>

    @Query("SELECT * FROM dhikr_part WHERE dhikr IN (:ids) ORDER BY dhikr, position")
    suspend fun parts(ids: List<Int>): List<DhikrPartEntity>

    @Query("SELECT * FROM adhkar_set_dhikr WHERE adhkar_set = :set ORDER BY position")
    suspend fun setDhikr(set: String): List<AdhkarSetDhikrEntity>

    @Query(
        """
        SELECT dhikr.* FROM dhikr_search JOIN dhikr ON dhikr.id = dhikr_search.rowid
        WHERE dhikr_search MATCH :match ORDER BY dhikr.chapter, dhikr.position
        """,
    )
    suspend fun matchingDhikr(match: String): List<DhikrEntity>
}
