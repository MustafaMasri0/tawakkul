package com.tawakkul.core.database

import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.database.di.adhkarDatabaseBuilder
import com.tawakkul.core.database.di.quranDatabaseBuilder
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AdhkarDatabaseTest {
    private lateinit var database: AdhkarDatabase

    @Before
    fun open() {
        database = adhkarDatabaseBuilder(ApplicationProvider.getApplicationContext()).allowMainThreadQueries().build()
    }

    @After
    fun close() = database.close()

    private fun numbers(sql: String): List<Int> = database.openHelper.readableDatabase.query(sql).use { cursor ->
        buildList { while (cursor.moveToNext()) add(cursor.getInt(0)) }
    }

    @Test
    fun hasEveryChapterInBothLanguages() {
        assertEquals((1..132).toList(), numbers("SELECT number FROM chapter ORDER BY number"))
        assertEquals((1..132).toList(), numbers("SELECT DISTINCT chapter FROM dhikr ORDER BY chapter"))
        assertEquals(emptyList<Int>(), numbers("SELECT number FROM chapter WHERE title_ar = '' OR title_en = ''"))
    }

    @Test
    fun hasACountForEverythingToSay() {
        val uncounted = "SELECT id FROM dhikr JOIN dhikr_part ON dhikr = id WHERE words IS NOT NULL AND count IS NULL"
        assertEquals(emptyList<Int>(), numbers(uncounted))
        assertEquals(listOf(920), numbers("SELECT id FROM dhikr WHERE enough < count"))
        assertEquals(listOf(960), numbers("SELECT id FROM dhikr WHERE is_shared_for_the_day"))
    }

    @Test
    fun pointsOnlyAtVersesTheQuranHas() {
        val quran = quranDatabaseBuilder(ApplicationProvider.getApplicationContext()).allowMainThreadQueries().build()
        database.openHelper.readableDatabase
            .query("SELECT surah, first_ayah, last_ayah FROM dhikr_part WHERE surah IS NOT NULL")
            .use { cursor ->
                while (cursor.moveToNext()) {
                    val (surah, first, last) = List(3, cursor::getInt)
                    val found = quran.openHelper.readableDatabase
                        .query("SELECT COUNT(*) FROM verse WHERE surah = $surah AND ayah BETWEEN $first AND $last")
                        .use {
                            it.moveToFirst()
                            it.getInt(0)
                        }
                    assertEquals("$surah:$first-$last", last - first + 1, found)
                }
            }
        quran.close()
    }
}
