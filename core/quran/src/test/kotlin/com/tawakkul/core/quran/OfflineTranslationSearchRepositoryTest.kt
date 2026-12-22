package com.tawakkul.core.quran

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.database.InstalledTranslations
import com.tawakkul.core.database.QuranDatabase
import com.tawakkul.core.database.di.quranDatabaseBuilder
import com.tawakkul.core.model.ArabicSearchText
import com.tawakkul.core.model.TranslationSearchText
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VerseRange
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OfflineTranslationSearchRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var database: QuranDatabase
    private lateinit var installed: InstalledTranslations
    private lateinit var repository: TranslationSearchRepository

    @Before
    fun open() {
        database = quranDatabaseBuilder(context).build()
        installed = InstalledTranslations(context, Dispatchers.IO)
        repository = OfflineTranslationSearchRepository(database.quranSearchDao(), installed)
    }

    @After
    fun close() {
        installed.close()
        database.close()
    }

    @Test
    fun ignoresCaseAccentsAndApostrophes() = runTest {
        assertEquals(QURAN_VERSES, repository.countMatches("quran", "en"))
        assertEquals(QURAN_VERSES, repository.countMatches("QUR’ĀN", "en"))
        assertEquals(QURAN_VERSES, repository.countMatches("Qur'an", "en"))
    }

    @Test
    fun givesTheArabicVerseWithTheMatchingWordsOfTheTranslation() = runTest {
        val match = repository.matches("lord WORLDS", "en", offset = 0, limit = 1).single()
        val translation = checkNotNull(match.translation)

        assertEquals(VerseKey(1, 2), match.verse.key)
        assertEquals(5, match.words.size)
        assertEquals(listOf("Lord", "worlds"), translation.matches.map(translation.text::substring))
    }

    @Test
    fun searchesTheTafsirInArabic() = runTest {
        val match = repository.matches("مكه", "ar", offset = 0, limit = 1).single()
        val translation = checkNotNull(match.translation)

        assertTrue(translation.matches.isNotEmpty())
        assertTrue(translation.matches.all { "مك" in ArabicSearchText.normalize(translation.text.substring(it)) })
    }

    @Test
    fun givesATafsirSharedByVersesOnce() = runTest {
        val matches = repository.matches("واجعل لي معينا من أهلي", "ar", offset = 0, limit = 10)

        assertEquals(listOf(VerseRange(20, 25, 35)), matches.map { it.translation?.range })
    }

    @Test
    fun pagesThroughResultsInMushafOrder() = runTest {
        val all = repository.matches("quran", "en", offset = 0, limit = QURAN_VERSES).map { it.verse.key }

        assertEquals(QURAN_VERSES, all.size)
        assertEquals(all.sortedWith(compareBy(VerseKey::surah, VerseKey::ayah)), all)
        assertEquals(
            all.subList(10, 20),
            repository.matches("quran", "en", offset = 10, limit = 10).map {
                it.verse.key
            },
        )
    }

    @Test
    fun findsNothingInAnotherScriptOrWithoutWords() = runTest {
        assertEquals(0, repository.countMatches("رحمة", "en"))
        assertEquals(0, repository.countMatches("", "en"))
        assertEquals(emptyList<Any>(), repository.matches("…", "en", offset = 0, limit = 10))
    }

    @Test
    fun treatsSearchSyntaxAsText() = runTest {
        listOf("mercy OR", "\"mercy", "mercy*", "-mercy", "text:mercy", "NEAR/2 (").forEach { query ->
            repository.countMatches(query, "en")
        }
        assertEquals(repository.countMatches("mercy", "en"), repository.countMatches("\"mercy*", "en"))
    }

    @Test
    fun namesTheTranslation() = runTest {
        assertEquals("Saheeh International", repository.translationName("en"))
        assertEquals("التفسير الميسر", repository.translationName("ar"))
    }

    @Test
    fun findsNothingUntilTheTranslationCanBeInstalled() = runTest {
        val blocked = context.getDatabasePath("en-saheeh-v2.db.partial")
        assertTrue(File(blocked, "in-the-way").mkdirs())
        assertEquals("", repository.translationName("en"))
        assertEquals(0, repository.countMatches("mercy", "en"))
        assertEquals(emptyList<Any>(), repository.matches("mercy", "en", offset = 0, limit = 10))

        assertTrue(blocked.deleteRecursively())
        assertEquals("Saheeh International", repository.translationName("en"))
        assertEquals(10, repository.matches("mercy", "en", offset = 0, limit = 10).size)
    }

    @Test
    fun indexesWereBuiltWithTheAppsFoldingRules() {
        listOf("en-saheeh", "ar-muyassar").forEach { id ->
            val file = context.getDatabasePath("$id-index.db")
            context.assets.open("resources/$id.db").use { asset -> file.outputStream().use(asset::copyTo) }
            SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
                db.execSQL("CREATE VIRTUAL TABLE temp.indexed USING fts4aux(main, entry_search)")
                assertEquals(expectedTerms(db), indexedTerms(db))
            }
        }
    }

    private fun expectedTerms(db: SQLiteDatabase): Map<String, Int> {
        val terms = sortedMapOf<String, Int>()
        db.rawQuery("SELECT text FROM entry", null).use { cursor ->
            while (cursor.moveToNext()) {
                TranslationSearchText.words(plainText(cursor.getString(0)))
                    .flatMap(ArabicSearchText::searchForms)
                    .forEach { terms.merge(it, 1, Int::plus) }
            }
        }
        return terms
    }

    private fun indexedTerms(db: SQLiteDatabase): Map<String, Int> {
        val terms = sortedMapOf<String, Int>()
        db.rawQuery("SELECT term, occurrences FROM temp.indexed WHERE col = '*'", null).use { cursor ->
            while (cursor.moveToNext()) terms[cursor.getString(0)] = cursor.getInt(1)
        }
        return terms
    }

    private companion object {
        const val QURAN_VERSES = 146
    }
}
