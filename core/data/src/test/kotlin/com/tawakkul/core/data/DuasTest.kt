package com.tawakkul.core.data

import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.database.di.adhkarDatabaseBuilder
import com.tawakkul.core.database.di.quranDatabaseBuilder
import com.tawakkul.core.model.DhikrCount
import com.tawakkul.core.model.DhikrPart
import com.tawakkul.core.model.Duas
import com.tawakkul.core.model.VerseKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DuasTest {
    @Test
    fun everyDuaOfTheQuranStartsWithItsOwnWords() = runTest {
        val database = quranDatabaseBuilder(ApplicationProvider.getApplicationContext()).build()
        val quran = OfflineQuranRepository(database.quranDao())

        val openings = (Duas.ofTheQuran + Duas.ofTheProphets).map { it.verses }.associate { dua ->
            val (surah, first, last) = dua.range
            val texts = (first..last).map { words(checkNotNull(quran.verse(VerseKey(surah, it))).textUthmani) }
            dua.lastWord?.let { assertTrue("$surah:$last", it <= texts.last().size) }
            "$surah:$first" to texts.first().drop((dua.firstWord ?: 1) - 1).first()
        }
        database.close()

        assertEquals(emptyMap<String, String>(), openings.filterValues { it !in Openings })
    }

    @Test
    fun everyDuaOfTheProphetIsInTheBookAndSaidOnce() = runTest {
        val database = adhkarDatabaseBuilder(ApplicationProvider.getApplicationContext()).build()
        val duas = OfflineAdhkarRepository(database.adhkarDao(), Dispatchers.Unconfined).dhikr(Duas.ofTheSunnah)
        database.close()

        assertEquals(Duas.ofTheSunnah, duas.map { it.id })
        assertTrue(duas.all { it.count == DhikrCount(1) && it.parts.first() is DhikrPart.Words })
    }

    private fun words(text: String) = text.split(' ').filter { it.any(Char::isLetter) }
        .map { word -> word.filter { it in 'ء'..'ي' || it == 'ٱ' } }

    private companion object {
        val Openings = setOf("رب", "ربنا", "ٱللهم", "ٱهدنا", "أنى", "لا")
    }
}
