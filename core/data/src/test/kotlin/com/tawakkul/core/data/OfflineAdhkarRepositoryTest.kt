package com.tawakkul.core.data

import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.database.AdhkarDatabase
import com.tawakkul.core.database.di.adhkarDatabaseBuilder
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.DhikrCount
import com.tawakkul.core.model.DhikrPart
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.SetDhikr
import com.tawakkul.core.model.TranslationSearchText
import com.tawakkul.core.model.VerseRange
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OfflineAdhkarRepositoryTest {
    private lateinit var database: AdhkarDatabase
    private lateinit var repository: AdhkarRepository

    @Before
    fun open() {
        database = adhkarDatabaseBuilder(ApplicationProvider.getApplicationContext()).build()
        repository = OfflineAdhkarRepository(database.adhkarDao())
    }

    @After
    fun close() = database.close()

    private suspend fun ids(set: AdhkarSet) = repository.set(set).map { it.dhikr.id }

    private suspend fun dhikr(id: Int) = repository.dhikr(listOf(id)).single()

    private suspend fun arabicOf(id: Int) = dhikr(id).parts.filterIsInstance<DhikrPart.Words>().first().arabic

    @Test
    fun marksTheChaptersThatOnlyInstructOrNarrate() = runTest {
        val chapters = repository.chapters()

        assertEquals((1..132).toList(), chapters.map { it.number })
        assertEquals("Spreading Salām (greeting of peace)", chapters[107].title.english)
        assertEquals(READING_CHAPTERS, chapters.filterNot { it.isCounted }.map { it.number })
        assertTrue(repository.chapter(108).all { it.count == null })
    }

    @Test
    fun givesMorningAndEveningTheirOwnWordingAndDhikr() = runTest {
        val morning = ids(AdhkarSet.Morning)
        val evening = ids(AdhkarSet.Evening)

        assertEquals(listOf(770, 780, 800, 810, 890, 900, 930, 940, 950), morning - evening.toSet())
        assertEquals(listOf(775, 785, 805, 815, 895, 905, 970), evening - morning.toSet())
        assertTrue(arabicOf(770).startsWith("أَصْبَحْنَا"))
        assertTrue(arabicOf(775).startsWith("أَمْسَيْنَا"))
        assertEquals(dhikr(800).source, dhikr(805).source)
    }

    @Test
    fun countsWhatTheBookSays() = runTest {
        assertEquals(DhikrCount(full = 10, enough = 1), dhikr(920).count)
        assertEquals(DhikrCount(full = 100, isSharedForTheDay = true), dhikr(960).count)
        assertEquals(listOf(33, 33, 34), repository.dhikr(listOf(1061, 1062, 1063)).map { it.count?.full })
        assertEquals(listOf(3, 3, 3), repository.dhikr(listOf(761, 762, 763)).map { it.count?.full })
    }

    @Test
    fun keepsSomeAfterPrayerDhikrForTheirPrayers() = runTest {
        val limited = repository.set(AdhkarSet.AfterPrayer).filter { it.prayers.size < Prayer.entries.size }

        assertEquals(
            listOf(720 to setOf(Prayer.Fajr, Prayer.Maghrib), 730 to setOf(Prayer.Fajr)),
            limited.map { it.dhikr.id to it.prayers },
        )
    }

    @Test
    fun saysTheThreeQulsTogetherBeforeSleep() = runTest {
        val sleep = repository.set(AdhkarSet.Sleep).map(SetDhikr::dhikr)
        val quls = sleep.first()

        assertEquals(DhikrCount(3), quls.count)
        assertEquals(
            listOf(VerseRange(112, 1, 4), VerseRange(113, 1, 5), VerseRange(114, 1, 6)),
            quls.parts.filterIsInstance<DhikrPart.Verses>().map { it.range },
        )
        assertTrue(quls.parts.first() is DhikrPart.Note)
    }

    @Test
    fun pointsAtPartOfAVerse() = runTest {
        val riding = dhikr(2060).parts.filterIsInstance<DhikrPart.Verses>().single()

        assertEquals(DhikrPart.Verses(VerseRange(43, 13, 14), firstWord = 12, lastWord = 4), riding)
    }

    @Test
    fun showsAVirtueOnlyWhereTheBookGivesOne() = runTest {
        assertEquals(
            "Whoever says this three times in the morning and three times in the evening, nothing will harm him.",
            dhikr(860).virtue?.english,
        )
        assertNull(dhikr(850).virtue)
    }

    @Test
    fun givesDhikrInTheOrderAskedFor() = runTest {
        assertEquals(listOf(2470, 10, 770), repository.dhikr(listOf(2470, 10, 1, 770)).map { it.id })
    }

    @Test
    fun findsADhikrInArabicEnglishOrTransliteration() = runTest {
        listOf("اللهم بك أصبحنا", "with your power morning", "Allahumma bika asbahna", "allāhumma BIKA asbah").forEach {
            assertTrue(it, 780 in repository.search(it).map { dhikr -> dhikr.id })
        }
        assertTrue(1000 in repository.search("الحي القيوم سنة").map { it.id })
        assertTrue(repository.search("دعاء السفر").any { it.id == 2070 })
        assertFalse(repository.search("السفر").any { it.id == 10 })
        assertEquals(emptyList<Any>(), repository.search("  "))
        assertEquals(emptyList<Any>(), repository.search("\"*"))
    }

    @Test
    fun findsVersesByTheirNameTransliterationAndTranslation() = runTest {
        listOf("آية الكرسي", "ayat al-kursi").forEach { query ->
            assertTrue(query, repository.search(query).map { it.id }.containsAll(listOf(710, 750, 1000)))
        }
        assertEquals(listOf(2350), repository.search("rabbana atina").map { it.id })
        assertEquals(listOf(2060, 2070), repository.search("sakhkhara").map { it.id })
        assertTrue(repository.search("Our Lord give us good in this world").any { it.id == 2350 })
        assertTrue(repository.search("الإخلاص").map { it.id }.containsAll(listOf(701, 761, 990)))
    }

    @Test
    fun allahummaIsNotFoundAsAnotherWord() = runTest {
        assertEquals(listOf(1820), repository.search("بارك لهم").map { it.id })
        assertTrue(repository.search("اللهم").size > 100)
    }

    @Test
    fun indexWasBuiltWithTheAppsFoldingRules() = runTest {
        val indexed = database.openHelper.readableDatabase.query("SELECT rowid, text FROM dhikr_search").use { cursor ->
            buildMap { while (cursor.moveToNext()) put(cursor.getInt(0), " ${cursor.getString(1)} ") }
        }
        repository.dhikr(indexed.keys.toList()).forEach { dhikr ->
            dhikr.parts.filterIsInstance<DhikrPart.Words>().forEach { part ->
                listOfNotNull(part.arabic, part.transliteration, part.translation)
                    .flatMap(TranslationSearchText::words)
                    .forEach { assertTrue("${dhikr.id}: $it", " $it " in indexed.getValue(dhikr.id)) }
            }
        }
    }

    private companion object {
        val READING_CHAPTERS =
            listOf(31, 44, 45, 50, 52, 74, 88, 102) + (107..111) + listOf(113, 116, 120, 121, 123, 125) + (129..132)
    }
}
