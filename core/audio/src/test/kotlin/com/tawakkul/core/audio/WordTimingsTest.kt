package com.tawakkul.core.audio

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.database.di.quranDatabaseBuilder
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.WordRange
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WordTimingsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun wordsMatchTheQuranDatabaseAndFallWithinTheirFile() = runTest {
        val counts = wordCounts()
        Recitation.entries.filter(Recitation::hasWordTimings).forEach { recitation ->
            val durations = VerseDurations(context, StandardTestDispatcher(testScheduler)).of(recitation)
            val timed = VerseKey.SURAHS.flatMap { surah ->
                val verses = timings().of(recitation, surah)
                assertEquals(durations[surah - 1].size, verses.size)
                verses.mapIndexed { index, words -> VerseKey(surah, index + 1) to words }
            }.filter { (_, words) -> words.isNotEmpty() }

            assertTrue("$recitation has ${timed.size} timed verses", timed.size >= FEWEST_TIMED_VERSES)
            timed.forEach { (verse, words) ->
                val place = "$recitation $verse"
                val starts = words.map(TimedWords::start)
                assertEquals(place, (1..counts.getValue(verse)).toSet(), words.flatMap { it.positions }.toSet())
                assertEquals(place, starts.distinct().sorted(), starts)
                assertTrue(place, starts.last() < durations[verse.surah - 1][verse.ayah - 1])
            }
        }
    }

    @Test
    fun aRecitationWithoutTimingsHasNoWords() = runTest {
        assertEquals(emptyList<List<TimedWords>>(), timings().of(Recitation.Muaiqly, 1))
    }

    @Test
    fun theTwoWordsQuranComCountsAsOneAreLitTogether() = runTest {
        listOf(VerseKey(2, 181) to 3, VerseKey(8, 6) to 4, VerseKey(13, 37) to 8).forEach { (verse, first) ->
            Recitation.entries.filter(Recitation::hasWordTimings).forEach { recitation ->
                val positions = timings().of(recitation, verse.surah)[verse.ayah - 1].map(TimedWords::positions)
                if (positions.isNotEmpty()) {
                    assertTrue("$recitation $verse $positions", first..first + 1 in positions)
                    assertTrue("$recitation $verse $positions", first + 2..first + 2 in positions)
                }
            }
        }
    }

    @Test
    fun aWordGoesOutBeforeALongGap() = runTest {
        val verse = VerseKey(2, 283)
        val words = timings().of(Recitation.AbdulBasitMujawwad, verse.surah)[verse.ayah - 1]
        val part = RecitedPart(verse, 200_000L, words = words)

        assertEquals(WordRange(verse, 13..13), part.wordsAt(40_000L))
        assertNull(part.wordsAt(100_000L))
        assertEquals(WordRange(verse, 14..14), part.wordsAt(part.startOf(14)))
    }

    @Test
    fun readsStepsBackAndWordsRecitedTogether() {
        assertEquals(
            listOf(
                TimedWords(1..1, 0L),
                TimedWords(2..2, 500L),
                TimedWords(1..1, 900L),
                TimedWords(2..3, 1_200L),
                TimedWords(4..4, 2_000L),
            ),
            timedWords("0 50 40@1 30@2-3 80"),
        )
        assertEquals(
            listOf(TimedWords(1..1, 0L), TimedWords(IntRange.EMPTY, 500L), TimedWords(2..2, 900L)),
            timedWords("0 50@ 40"),
        )
        assertEquals(emptyList<TimedWords>(), timedWords(""))
    }

    private fun TestScope.timings() = WordTimings(context, StandardTestDispatcher(testScheduler))

    private suspend fun wordCounts(): Map<VerseKey, Int> {
        val database = quranDatabaseBuilder(context).build()
        return database.quranDao().words(1, Int.MAX_VALUE)
            .filterNot { it.isVerseEnd }
            .groupingBy { VerseKey(it.surah, it.ayah) }
            .eachCount()
            .also { database.close() }
    }

    private companion object {
        const val FEWEST_TIMED_VERSES = 6_000
    }
}
