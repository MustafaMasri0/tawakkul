package com.tawakkul.core.data

import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.database.QuranDatabase
import com.tawakkul.core.database.dao.QuranDao
import com.tawakkul.core.database.di.quranDatabaseBuilder
import com.tawakkul.core.model.HizbQuarter
import com.tawakkul.core.model.PageLine
import com.tawakkul.core.model.Revelation
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VerseRange
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OfflineQuranRepositoryTest {
    private lateinit var database: QuranDatabase
    private lateinit var repository: QuranRepository

    @Before
    fun open() {
        database = quranDatabaseBuilder(ApplicationProvider.getApplicationContext()).build()
        repository = OfflineQuranRepository(database.quranDao())
    }

    @After
    fun close() = database.close()

    @Test
    fun opensWithAlFatihahCentredUnderItsName() = runTest {
        val page = repository.page(1)

        assertEquals(PageLine.SurahName(number = 1, surah = 1), page.lines.first())
        assertEquals(8, page.lines.size)
        assertTrue(page.lines.drop(1).all { it is PageLine.Verses && it.centered })
        assertEquals((1..7).map { VerseKey(1, it) }, page.verses)
    }

    @Test
    fun startsAlBaqarahWithNameAndBasmala() = runTest {
        val lines = repository.page(2).lines

        assertEquals(PageLine.SurahName(number = 1, surah = 2), lines[0])
        assertEquals(PageLine.Basmala(number = 2, surah = 2), lines[1])
    }

    @Test
    fun givesAtTawbahNoBasmala() = runTest {
        val page = repository.page(187)
        val nameIndex = page.lines.indexOfFirst { it is PageLine.SurahName && it.surah == 9 }

        assertTrue(page.lines[nameIndex + 1] is PageLine.Verses)
    }

    @Test
    fun fillsAMiddlePageWithFifteenJustifiedLines() = runTest {
        val page = repository.page(51)

        assertEquals(15, page.lines.size)
        assertTrue(page.lines.all { it is PageLine.Verses && !it.centered && it.words.isNotEmpty() })
        assertEquals(VerseKey(3, 10), page.verses.first())
    }

    @Test
    fun centresTheShortLastLinesOfTheMushaf() = runTest {
        val lines = repository.page(604).lines.filterIsInstance<PageLine.Verses>()

        assertEquals(listOf(9, 14, 15), lines.filter { it.centered }.map { it.number })
        assertEquals(VerseKey(114, 6), lines.last().words.last().verse)
        assertTrue(lines.last().words.last().isVerseEnd)
    }

    @Test
    fun findsAyatAlKursiByItsKey() = runTest {
        val verse = repository.verse(VerseKey(2, 255))!!

        assertEquals(42, verse.page)
        assertEquals(3, verse.juz)
        assertTrue(verse.textUthmani.endsWith(AYAT_AL_KURSI_END))
        assertNull(repository.verse(VerseKey(1, 8)))
    }

    @Test
    fun keepsTheUnicodeTextOfEachVerse() = runTest {
        assertEquals(AL_IKHLAS_1, repository.verse(VerseKey(112, 1))?.textUthmani)
    }

    @Test
    fun listsEverySurah() = runTest {
        val surahs = repository.surahs()

        assertEquals(114, surahs.size)
        assertEquals(Revelation.Medinan, surahs[1].revelation)
        assertEquals(604, surahs.last().firstPage)
        assertEquals(76, surahs[3].firstPage)
    }

    @Test
    fun readsTheSurahsOnceForEveryoneWhoAsks() = runTest {
        val reads = AtomicInteger()
        val quranDao = database.quranDao()
        val counting = object : QuranDao by quranDao {
            override suspend fun surahs() = quranDao.surahs().also { reads.incrementAndGet() }
        }
        val shared = OfflineQuranRepository(counting)

        val lists = List(10) { async { shared.surahs() } }.awaitAll() + listOf(shared.surahs())

        assertEquals(1, reads.get())
        assertTrue(lists.all { it.size == 114 })
    }

    @Test
    fun dividesTheMushafIntoThirtyJuzOfEightQuarters() = runTest {
        val juzs = repository.juzs()

        assertEquals(30, juzs.size)
        assertTrue(juzs.all { it.quarters.size == HizbQuarter.PER_JUZ })
        assertEquals(VerseKey(2, 253), juzs[2].start)
        assertEquals(42, juzs[2].page)
        assertEquals(VerseKey(2, 26), juzs[0].quarters[1].start)
        assertEquals(240, juzs.last().quarters.last().number)
    }

    @Test
    fun summarisesWhatIsOnAPage() = runTest {
        val ayatAlKursi = repository.pageSummary(42)
        val lastPage = repository.pageSummary(604)

        assertEquals(3, ayatAlKursi.juz)
        assertEquals(listOf(VerseRange(2, 253, 256)), ayatAlKursi.ranges)
        assertEquals(listOf(112, 113, 114), lastPage.ranges.map(VerseRange::surah))
    }

    @Test
    fun findsTheLastPageOfASurah() = runTest {
        assertEquals(49, repository.surahLastPage(2))
        assertEquals(1, repository.surahLastPage(1))
        assertEquals(604, repository.surahLastPage(114))
    }

    @Test
    fun listsTheVersesOfAPageInOrder() = runTest {
        val verses = repository.pageVerses(42)

        assertEquals(VerseKey(2, 253), verses.first().key)
        assertEquals(VerseKey(2, 256), verses.last().key)
    }

    @Test
    fun marksWhereEachHizbQuarterBegins() = runTest {
        assertEquals(listOf(VerseKey(2, 253)), repository.hizbQuarterStarts(42).map { it.key })
        assertEquals(17, repository.hizbQuarterStarts(42).single().hizbQuarter)
        assertEquals(listOf(VerseKey(1, 1)), repository.hizbQuarterStarts(1).map { it.key })
        assertTrue(repository.hizbQuarterStarts(43).isEmpty())
    }

    private companion object {
        const val AL_IKHLAS_1 = "قُلْ هُوَ ٱللَّهُ أَحَدٌ"
        const val AYAT_AL_KURSI_END = "ٱلْعَلِىُّ ٱلْعَظِيمُ"
    }
}
