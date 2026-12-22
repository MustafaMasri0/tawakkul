package com.tawakkul.feature.contentssearch.search

import com.tawakkul.core.model.MatchedTranslation

internal data class Excerpt(val text: String, val matches: List<IntRange>, private val step: Int) {
    val canStartCloser: Boolean get() = step < LEADS.lastIndex

    fun showsMatch(visibleEnd: Int): Boolean = matches.isEmpty() || matches.first().last < visibleEnd

    fun closerStep(): Int = step + 1
}

internal fun MatchedTranslation.excerpt(step: Int = if (text.length <= WHOLE_LENGTH) 0 else 1): Excerpt {
    val line = text.replace('\n', ' ')
    val firstMatch = matches.firstOrNull()?.first ?: 0
    val lead = LEADS[step]
    if (firstMatch <= lead) return Excerpt(line, matches, step)
    val start = line.indexOf(' ', firstMatch - lead).let { if (it in 0..<firstMatch) it + 1 else firstMatch }
    val shift = start - ELLIPSIS.length
    return Excerpt(ELLIPSIS + line.substring(start), matches.map { it.first - shift..it.last - shift }, step)
}

private val LEADS = listOf(Int.MAX_VALUE, 60, 20, 0)
private const val WHOLE_LENGTH = 160
private const val ELLIPSIS = "… "
