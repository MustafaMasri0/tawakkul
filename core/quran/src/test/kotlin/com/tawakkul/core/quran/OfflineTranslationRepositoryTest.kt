package com.tawakkul.core.quran

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.database.InstalledTranslations
import com.tawakkul.core.database.QuranDatabase
import com.tawakkul.core.database.di.quranDatabaseBuilder
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VerseRange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OfflineTranslationRepositoryTest {
    private lateinit var database: QuranDatabase
    private lateinit var installed: InstalledTranslations
    private lateinit var repository: TranslationRepository

    @Before
    fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = quranDatabaseBuilder(context).build()
        installed = InstalledTranslations(context, Dispatchers.IO)
        repository = OfflineTranslationRepository(database.quranDao(), installed)
    }

    @After
    fun close() {
        installed.close()
        database.close()
    }

    @Test
    fun givesSaheehInternationalInEnglish() = runTest {
        val verse = translation(VerseKey(2, 256), "en")

        assertEquals(VerseRange(2, 256, 256), verse.range)
        assertTrue(verse.text.startsWith("There shall be no compulsion in [acceptance of] the religion."))
    }

    @Test
    fun givesMuyassarAsPlainTextInArabic() = runTest {
        val text = translation(VerseKey(2, 256), "ar").text

        assertTrue(text.startsWith("لكمال هذا الدين"))
        assertFalse(text.contains('<'))
    }

    @Test
    fun fallsBackToEnglishForOtherLanguages() = runTest {
        assertEquals(translation(VerseKey(1, 1), "en"), translation(VerseKey(1, 1), "fr"))
    }

    @Test
    fun leavesTheSurahIntroductionOutOfItsFirstVerse() = runTest {
        assertTrue(translation(VerseKey(1, 1), "ar").text.startsWith("أبتدئ قراءة القرآن"))
        assertTrue(translation(VerseKey(5, 1), "ar").text.startsWith("يا أيها الذين صد"))
    }

    @Test
    fun sharesATafsirAcrossTheVersesItExplains() = runTest {
        val verses = repository.translations(VerseKey(20, 30), VerseKey(20, 36), "ar")

        assertEquals(VerseRange(20, 25, 35), verses.getValue(VerseKey(20, 30)).range)
        assertEquals(verses[VerseKey(20, 30)], verses[VerseKey(20, 35)])
        assertEquals(VerseRange(20, 36, 36), verses.getValue(VerseKey(20, 36)).range)
    }

    @Test
    fun coversEveryVerse() = runTest {
        listOf("en", "ar").forEach { language ->
            val all = repository.translations(VerseKey(1, 1), VerseKey(114, 6), language)

            assertEquals(6236, all.size)
            assertTrue(all.values.all { it.text.isNotBlank() })
        }
    }

    private suspend fun translation(key: VerseKey, language: String) =
        repository.translations(key, key, language).getValue(key)
}
