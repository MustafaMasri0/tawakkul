package com.tawakkul.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import com.tawakkul.core.database.model.PageLineEntity
import com.tawakkul.core.database.model.SurahEntity
import com.tawakkul.core.database.model.VerseEntity
import com.tawakkul.core.database.model.WordWithVerse

@Dao
interface QuranDao {
    @Query("SELECT * FROM page_line WHERE edition = :edition AND page = :page ORDER BY line")
    suspend fun pageLines(edition: Int, page: Int): List<PageLineEntity>

    @Query(
        """
        SELECT word.id, verse.surah, verse.ayah, word.position, word.glyph, word.is_verse_end
        FROM word JOIN verse ON verse.id = word.verse_id
        WHERE word.id BETWEEN :firstWord AND :lastWord
        ORDER BY word.id
        """,
    )
    suspend fun words(firstWord: Int, lastWord: Int): List<WordWithVerse>

    @Query("SELECT * FROM verse WHERE surah = :surah AND ayah = :ayah")
    suspend fun verse(surah: Int, ayah: Int): VerseEntity?

    @Query("SELECT * FROM surah ORDER BY number")
    suspend fun surahs(): List<SurahEntity>
}
