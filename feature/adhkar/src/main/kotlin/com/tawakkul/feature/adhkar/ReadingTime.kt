package com.tawakkul.feature.adhkar

import com.tawakkul.core.model.Dhikr
import com.tawakkul.core.model.DhikrPart
import com.tawakkul.core.model.SetProgress
import kotlin.math.ceil

internal fun minutesLeft(progress: SetProgress): Int {
    val words = progress.missed.sumOf {
        val times = (it.dhikr.count?.full ?: 1) - progress.timesSaid(it)
        it.dhikr.words() * times
    }
    return ceil(words / WORDS_PER_MINUTE).toInt().coerceAtLeast(1)
}

private fun Dhikr.words(): Int = parts.sumOf { part ->
    when (part) {
        is DhikrPart.Words -> part.arabic.count { it == ' ' } + 1
        is DhikrPart.Verses -> (part.range.lastAyah - part.range.firstAyah + 1) * WORDS_PER_VERSE
        is DhikrPart.Note -> 0
    }
}

private const val WORDS_PER_MINUTE = 120f
private const val WORDS_PER_VERSE = 12
