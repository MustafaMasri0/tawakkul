package com.tawakkul.core.database

import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.database.di.quranDatabaseBuilder
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class QuranDatabaseTest {
    private lateinit var database: QuranDatabase

    @Before
    fun open() {
        database = quranDatabaseBuilder(ApplicationProvider.getApplicationContext()).allowMainThreadQueries().build()
    }

    @After
    fun close() = database.close()

    private fun count(sql: String): Int = database.openHelper.readableDatabase.query(sql).use { cursor ->
        cursor.moveToFirst()
        cursor.getInt(0)
    }

    @Test
    fun hasEveryVerseOnce() {
        assertEquals(6236, count("SELECT COUNT(*) FROM verse"))
        assertEquals(6236, count("SELECT COUNT(DISTINCT surah || ':' || ayah) FROM verse"))
        assertEquals(6236, count("SELECT SUM(verse_count) FROM surah"))
        assertEquals(114, count("SELECT COUNT(*) FROM surah"))
    }

    @Test
    fun hasEveryPageWithItsLines() {
        val linesPerPage = database.openHelper.readableDatabase
            .query("SELECT page, COUNT(*) FROM page_line GROUP BY page ORDER BY page")
            .use { cursor -> buildMap { while (cursor.moveToNext()) put(cursor.getInt(0), cursor.getInt(1)) } }

        assertEquals((1..604).toList(), linesPerPage.keys.toList())
        assertEquals(mapOf(1 to 8, 2 to 8), linesPerPage.filterValues { it != 15 })
        assertEquals(114, count("SELECT COUNT(*) FROM page_line WHERE type = 'surah_name'"))
        assertEquals(112, count("SELECT COUNT(*) FROM page_line WHERE type = 'basmala'"))
    }

    @Test
    fun placesEveryWordOnExactlyOneLine() {
        val words = count("SELECT COUNT(*) FROM word")
        assertEquals(words, count("SELECT SUM(last_word - first_word + 1) FROM page_line WHERE type = 'verse'"))
        assertEquals(1, count("SELECT MIN(first_word) FROM page_line"))
        assertEquals(words, count("SELECT MAX(last_word) FROM page_line"))
        assertEquals(
            0,
            count(
                """
                SELECT COUNT(*) FROM word
                JOIN verse ON verse.id = word.verse_id
                JOIN page_line ON word.id BETWEEN page_line.first_word AND page_line.last_word
                WHERE page_line.page < verse.page OR page_line.surah != verse.surah
                """,
            ),
        )
    }

    @Test
    fun endsEveryVerseWithItsNumberMarker() {
        assertEquals(6236, count("SELECT COUNT(*) FROM word WHERE is_verse_end = 1"))
        assertEquals(
            0,
            count(
                """
                SELECT COUNT(*) FROM word
                WHERE is_verse_end = 1 AND position != (SELECT MAX(position) FROM word AS w WHERE w.verse_id = word.verse_id)
                """,
            ),
        )
    }

    @Test
    fun dividesTheQuranIntoJuzAndQuarters() {
        assertEquals(30, count("SELECT COUNT(DISTINCT juz) FROM verse"))
        assertEquals(240, count("SELECT COUNT(DISTINCT hizb_quarter) FROM verse"))
    }
}
