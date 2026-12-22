package com.tawakkul.feature.contentssearch.search

import com.tawakkul.core.model.MatchedTranslation

internal data class Excerpt(val text: String, val matches: List<IntRange>)

internal fun MatchedTranslation.excerpt(): Excerpt {
    val line = text.replace('\n', ' ')
    val firstMatch = matches.firstOrNull()?.first ?: 0
    if (line.length <= WHOLE_LENGTH || firstMatch <= LEAD_LENGTH) return Excerpt(line, matches)
    val start = line.indexOf(' ', firstMatch - LEAD_LENGTH).let { if (it in 0..<firstMatch) it + 1 else firstMatch }
    val shift = start - ELLIPSIS.length
    return Excerpt(ELLIPSIS + line.substring(start), matches.map { it.first - shift..it.last - shift })
}

private const val WHOLE_LENGTH = 160
private const val LEAD_LENGTH = 60
private const val ELLIPSIS = "… "
