package com.tawakkul.core.quran

import androidx.compose.runtime.Immutable
import com.tawakkul.core.model.VerseKey

@Immutable
class FlowPositions internal constructor(private val page: Int, private val layout: PageLayout) {
    private val geometry = layout.geometry
    private val glyphs = layout.glyphs

    fun topOf(verse: VerseKey): Float? {
        val first = glyphs.indexOfFirst { it.verse == verse }
        if (first < 0) return null
        val heading = glyphs.subList(0, first).takeLastWhile { it.verse == null }.firstOrNull()
        return geometry.lineTop((heading ?: glyphs[first]).row)
    }

    fun bottomOf(verse: VerseKey): Float? =
        glyphs.lastOrNull { it.verse == verse }?.let { geometry.lineTop(it.row + 1) }

    fun topOf(glyph: Int): Float? = glyphs.getOrNull(glyph)?.let { geometry.lineTop(it.row) }

    fun glyphAt(y: Float): Int {
        val row = ((y - geometry.linesTop) / geometry.lineHeight + ROW_ROUNDING).toInt()
        return glyphs.indexOfFirst { it.row >= row }.takeIf { it >= 0 } ?: glyphs.lastIndex
    }

    fun verseAt(y: Float): VerseKey? {
        val from = glyphs.drop(glyphAt(y))
        val first = from.firstOrNull { it.verse != null } ?: return null
        val row = from.filter { it.row == first.row }
        val afterVerseEnd = row.indexOfFirst(PlacedGlyph::isVerseEnd) + 1
        return if (afterVerseEnd > 0 && !startsVerse(first)) {
            (row.getOrNull(afterVerseEnd) ?: first).verse
        } else {
            first.verse
        }
    }

    private fun startsVerse(glyph: PlacedGlyph) = glyphs.first { it.verse == glyph.verse } === glyph

    override fun equals(other: Any?) = other is FlowPositions && page == other.page && geometry == other.geometry

    override fun hashCode() = 31 * page + geometry.hashCode()
}

private const val ROW_ROUNDING = 0.5f
