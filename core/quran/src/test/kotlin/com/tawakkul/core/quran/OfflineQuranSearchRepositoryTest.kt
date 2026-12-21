package com.tawakkul.core.quran

import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.database.QuranDatabase
import com.tawakkul.core.database.di.quranDatabaseBuilder
import com.tawakkul.core.model.ArabicSearchText
import com.tawakkul.core.model.VerseKey
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OfflineQuranSearchRepositoryTest {
    private lateinit var database: QuranDatabase
    private lateinit var repository: QuranSearchRepository

    @Before
    fun open() {
        database = quranDatabaseBuilder(ApplicationProvider.getApplicationContext()).build()
        repository = OfflineQuranSearchRepository(database.quranSearchDao())
    }

    @After
    fun close() = database.close()

    @Test
    fun findsModernSpellingInUthmaniVerses() = runTest {
        assertEquals(SALAH_VERSES, repository.countMatches("الصلاة"))
        assertEquals(SALAH_VERSES, repository.countMatches("الصَّلَاةَ"))
        assertEquals(VerseKey(2, 3), repository.matches("الصلاة", offset = 0, limit = 1).single().verse.key)
    }

    @Test
    fun findsArticleWordsJoinedToAPrefix() = runTest {
        val found = repository.matches("الصلاة", offset = 0, limit = SALAH_VERSES)
        val verse = found.single { it.verse.key == VerseKey(2, 45) }

        assertEquals(1, verse.words.count { it.matched })
    }

    @Test
    fun matchesEveryWordAsAPrefixAfterTheArticle() = runTest {
        assertEquals(RAHM_VERSES, repository.countMatches("رحم"))
        val first = repository.matches("رحم", offset = 0, limit = 2)
        assertEquals(listOf(VerseKey(1, 1), VerseKey(1, 3)), first.map { it.verse.key })
        assertEquals(listOf(false, false, true, false, false), first.first().words.map { it.matched })
    }

    @Test
    fun needsAllWordsInAnyOrder() = runTest {
        assertEquals(PRAISE_VERSES, repository.countMatches("الحمد لله"))
        assertEquals(PRAISE_VERSES, repository.countMatches("لله الحمد"))
        assertEquals(VerseKey(1, 2), repository.matches("الحمد لله", offset = 0, limit = 1).single().verse.key)
    }

    @Test
    fun pagesThroughResultsInMushafOrder() = runTest {
        val all = repository.matches("رحم", offset = 0, limit = RAHM_VERSES).map { it.verse.key }
        val second = repository.matches("رحم", offset = 10, limit = 10).map { it.verse.key }

        assertEquals(all.subList(10, 20), second)
        assertEquals(all.sortedWith(compareBy(VerseKey::surah, VerseKey::ayah)), all)
    }

    @Test
    fun findsNothingWithoutArabicLetters() = runTest {
        assertEquals(0, repository.countMatches("2:255"))
        assertEquals(emptyList<Any>(), repository.matches("", offset = 0, limit = 10))
    }

    @Test
    fun countsVersesFromTheStartOfTheMushaf() = runTest {
        assertEquals(VerseKey(3, 7), repository.verseAt(300)?.key)
        assertEquals(VerseKey(114, 6), repository.verseAt(6236)?.key)
    }

    @Test
    fun indexWasBuiltWithTheAppsFoldingRules() {
        val db = database.openHelper.readableDatabase
        val wordsByVerse = mutableMapOf<Int, MutableList<String>>()
        db.query("SELECT verse_id, text_simple FROM word ORDER BY id").use { cursor ->
            while (cursor.moveToNext()) {
                wordsByVerse.getOrPut(cursor.getInt(0)) { mutableListOf() } += cursor.getString(1)
            }
        }
        db.query("SELECT rowid, text_simple FROM verse_search").use { cursor ->
            while (cursor.moveToNext()) {
                val words = wordsByVerse.getValue(cursor.getInt(0)).filter(String::isNotEmpty)
                words.forEach { assertEquals(it, ArabicSearchText.normalize(it)) }
                val forms = words.flatMap { it.split(' ') }.flatMap(ArabicSearchText::searchForms)
                assertEquals(forms.joinToString(" "), cursor.getString(1))
            }
        }
    }

    private companion object {
        const val SALAH_VERSES = 61
        const val RAHM_VERSES = 125
        const val PRAISE_VERSES = 24
    }
}
