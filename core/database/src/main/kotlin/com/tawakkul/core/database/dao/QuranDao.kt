package com.tawakkul.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import com.tawakkul.core.database.model.PageLineEntity
import com.tawakkul.core.database.model.SurahEntity
import com.tawakkul.core.database.model.VerseEntity
import com.tawakkul.core.database.model.VerseStart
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

    @Query("SELECT * FROM verse WHERE id BETWEEN :first AND :last ORDER BY id")
    suspend fun verses(first: Int, last: Int): List<VerseEntity>

    @Query("SELECT * FROM verse WHERE page = :page ORDER BY id")
    suspend fun pageVerses(page: Int): List<VerseEntity>

    @Query(
        """
        SELECT verse.* FROM verse LEFT JOIN verse AS previous ON previous.id = verse.id - 1
        WHERE verse.page = :page AND (previous.id IS NULL OR previous.hizb_quarter != verse.hizb_quarter)
        ORDER BY verse.id
        """,
    )
    suspend fun hizbQuarterStarts(page: Int): List<VerseEntity>

    @Query("SELECT MAX(page) FROM verse WHERE surah = :surah")
    suspend fun surahLastPage(surah: Int): Int

    @Query("SELECT * FROM surah ORDER BY number")
    suspend fun surahs(): List<SurahEntity>

    @Query(
        """
        SELECT hizb_quarter, juz, surah, ayah, page FROM verse
        WHERE id IN (SELECT MIN(id) FROM verse GROUP BY hizb_quarter)
        ORDER BY id
        """,
    )
    suspend fun hizbQuarterStarts(): List<VerseStart>
}
