package com.tawakkul.core.quran

import androidx.compose.ui.geometry.Offset
import com.tawakkul.core.model.VerseKey

internal data class PageHit(val verse: VerseKey, val onMarker: Boolean, val word: Int?)

internal fun PageLayout.hit(point: Offset): PageHit? {
    val inside = point.y >= geometry.linesTop && point.x in geometry.margin..geometry.width - geometry.margin
    val row = ((point.y - geometry.linesTop) / geometry.lineHeight).toInt()
    val glyph = glyphs
        .filter { inside && it.row == row && it.verse != null }
        .minByOrNull { it.distanceTo(point.x) }
    val word = glyph?.word?.takeIf { glyph.distanceTo(point.x) <= geometry.fontSize * WORD_REACH }
    return glyph?.verse?.let { PageHit(it, glyph.isVerseEnd && glyph.distanceTo(point.x) == 0f, word) }
}

private fun PlacedGlyph.distanceTo(x: Float): Float = when {
    x < bounds.left -> bounds.left - x
    x > bounds.right -> x - bounds.right
    else -> 0f
}

private const val WORD_REACH = 0.3f
