package com.tawakkul.core.audio

import android.content.Context
import com.tawakkul.core.database.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

@Singleton
internal class WordTimings @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val dispatcher: CoroutineDispatcher,
) {
    private var loaded: SurahWords? = null

    suspend fun of(recitation: Recitation, surah: Int): List<List<TimedWords>> {
        if (!recitation.hasWordTimings) return emptyList()
        return loaded?.takeIf { it.recitation == recitation && it.surah == surah }?.verses
            ?: withContext(dispatcher) { read(recitation, surah) }
                .also { loaded = SurahWords(recitation, surah, it) }
    }

    private fun read(recitation: Recitation, surah: Int) =
        context.assets.open("words/${recitation.folder}.txt").bufferedReader().useLines { surahs ->
            surahs.elementAt(surah - 1).split('|').map(::timedWords)
        }

    private class SurahWords(val recitation: Recitation, val surah: Int, val verses: List<List<TimedWords>>)
}

internal fun timedWords(line: String): List<TimedWords> {
    var start = 0L
    var last = 0
    return line.split(' ').filter(String::isNotEmpty).map { entry ->
        val (wait, words) = entry.split('@').let { it.first() to it.getOrNull(1) }
        val positions = when {
            words == null -> last + 1..last + 1
            words.isEmpty() -> IntRange.EMPTY
            else -> words.split('-').map(String::toInt).let { it.first()..it.last() }
        }
        start += wait.toLong() * MILLIS_PER_UNIT
        if (!positions.isEmpty()) last = positions.last
        TimedWords(positions, start)
    }
}

private const val MILLIS_PER_UNIT = 10
