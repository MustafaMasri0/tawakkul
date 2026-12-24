package com.tawakkul.core.quran

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.tawakkul.core.model.PageLine
import com.tawakkul.core.model.QuranPage
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.Word

enum class PageFit { FillHeight, FitWidth }

internal data class PageFonts(
    val page: FontFamily,
    val surahNames: FontFamily,
    val basmala: FontFamily,
    val textScale: Float = 1f,
)

internal data class PageGeometry(
    val width: Float,
    val height: Float,
    val margin: Float,
    val linesTop: Float,
    val lineHeight: Float,
    val fontSize: Float,
) {
    val textWidth: Float get() = width - 2 * margin

    val linesBottom: Float get() = linesTop + LINES_PER_PAGE * lineHeight

    fun lineTop(row: Int): Float = linesTop + row * lineHeight

    companion object {
        const val LINES_PER_PAGE = 15
        private const val MARGIN_PER_WIDTH = 0.046f
        private const val FONT_PER_TEXT_WIDTH = 0.0689f
        private const val LINE_PER_FONT = 1.76f
        private const val MIN_LINE_PER_FONT = 1.55f
        const val LINE_PER_PAGE_WIDTH = MIN_LINE_PER_FONT * FONT_PER_TEXT_WIDTH * (1 - 2 * MARGIN_PER_WIDTH)

        fun filling(width: Float, height: Float, top: Float, bottom: Float): PageGeometry {
            val margin = width * MARGIN_PER_WIDTH
            val lineHeight = (height - top - bottom) / LINES_PER_PAGE
            val fontSize = minOf((width - 2 * margin) * FONT_PER_TEXT_WIDTH, lineHeight / MIN_LINE_PER_FONT)
            return PageGeometry(width, height, margin, top, lineHeight, fontSize)
        }

        fun flowing(width: Float, fontSize: Float, lineSpacing: Float) = PageGeometry(
            width = width,
            height = 0f,
            margin = 0f,
            linesTop = 0f,
            lineHeight = fontSize * lineSpacing,
            fontSize = fontSize,
        )

        fun scrolling(width: Float, top: Float, bottom: Float): PageGeometry {
            val margin = width * MARGIN_PER_WIDTH
            val fontSize = (width - 2 * margin) * FONT_PER_TEXT_WIDTH
            val lineHeight = fontSize * LINE_PER_FONT
            return PageGeometry(width, top + LINES_PER_PAGE * lineHeight + bottom, margin, top, lineHeight, fontSize)
        }
    }
}

internal data class PlacedGlyph(
    val layout: TextLayoutResult,
    val topLeft: Offset,
    val scaleX: Float,
    val verse: VerseKey?,
    val row: Int,
    val isVerseEnd: Boolean = false,
    val basmalaOf: Int? = null,
) {
    val bounds: Rect
        get() = Rect(topLeft, Size(layout.size.width * scaleX, layout.size.height.toFloat()))
}

internal data class PageLayout(val geometry: PageGeometry, val glyphs: List<PlacedGlyph>, val rowOf: Map<Int, Int>) {
    fun verseRows(verse: VerseKey) = rowsWhere { it.verse == verse }

    fun basmalaRows(surah: Int) = rowsWhere { it.basmalaOf == surah }

    private fun rowsWhere(matches: (PlacedGlyph) -> Boolean): List<Pair<Int, ClosedFloatingPointRange<Float>>> = glyphs
        .filter(matches)
        .groupBy(PlacedGlyph::row)
        .map { (row, words) -> row to words.minOf { it.bounds.left }..words.maxOf { it.bounds.right } }

    fun verseBounds(verse: VerseKey): Rect? {
        val rows = verseRows(verse)
        if (rows.isEmpty()) return null
        return Rect(
            left = rows.minOf { it.second.start },
            top = geometry.lineTop(rows.minOf { it.first }),
            right = rows.maxOf { it.second.endInclusive },
            bottom = geometry.lineTop(rows.maxOf { it.first } + 1),
        )
    }

    fun liftFor(verses: Set<VerseKey>, scale: PageScale, covered: Float): Float {
        val bounds = verses.mapNotNull(::verseBounds)
        if (covered == 0f || bounds.isEmpty()) return 0f
        val lowest = bounds.maxOf { it.bottom } * scale.scale + scale.shift
        val room = (bounds.minOf { it.top } - geometry.linesTop) * scale.scale
        return (lowest - (geometry.height - covered)).coerceIn(0f, room.coerceAtLeast(0f))
    }

    fun firstRowOf(verse: VerseKey): Int? = glyphs.firstOrNull { it.verse == verse }?.row

    fun hit(point: Offset): PageHit? {
        val inside = point.y >= geometry.linesTop && point.x in geometry.margin..geometry.width - geometry.margin
        val row = ((point.y - geometry.linesTop) / geometry.lineHeight).toInt()
        val glyph = glyphs
            .filter { inside && it.row == row && it.verse != null }
            .minByOrNull { it.distanceTo(point.x) }
        return glyph?.verse?.let { PageHit(it, onMarker = glyph.isVerseEnd && glyph.distanceTo(point.x) == 0f) }
    }
}

private fun PlacedGlyph.distanceTo(x: Float): Float = when {
    x < bounds.left -> bounds.left - x
    x > bounds.right -> x - bounds.right
    else -> 0f
}

internal data class PageHit(val verse: VerseKey, val onMarker: Boolean)

private val QuranPage.firstRow: Int get() = (PageGeometry.LINES_PER_PAGE - lines.size).coerceAtLeast(0) / 2

fun QuranPage.verseSpan(verse: VerseKey): ClosedFloatingPointRange<Float> {
    val holdsVerse = { line: PageLine -> line is PageLine.Verses && line.words.any { it.verse == verse } }
    val first = firstRow + lines.indexOfFirst(holdsVerse).coerceAtLeast(0)
    val last = firstRow + lines.indexOfLast(holdsVerse).coerceAtLeast(0)
    return first.toFloat() / PageGeometry.LINES_PER_PAGE..(last + 1f) / PageGeometry.LINES_PER_PAGE
}

internal fun layoutPage(
    page: QuranPage,
    geometry: PageGeometry,
    fonts: PageFonts,
    measurer: TextMeasurer,
    density: Density,
): PageLayout {
    val firstRow = page.firstRow
    val rowOf = page.lines.mapIndexed { index, line -> line.number to firstRow + index }.toMap()
    val glyphs = page.lines.flatMap { line ->
        val row = rowOf.getValue(line.number)
        when (line) {
            is PageLine.Verses -> placeWords(line, row, geometry, fonts.page, measurer, density)

            is PageLine.SurahName -> listOf(
                placeSurahName(line.surah, row, geometry, fonts, measurer, density),
            )

            is PageLine.Basmala -> listOf(placeBasmala(line.surah, row, geometry, fonts, measurer, density))
        }
    }
    return PageLayout(geometry, glyphs, rowOf)
}

private fun placeWords(
    line: PageLine.Verses,
    row: Int,
    geometry: PageGeometry,
    font: FontFamily,
    measurer: TextMeasurer,
    density: Density,
): List<PlacedGlyph> {
    if (line.words.isEmpty()) return emptyList()
    val style = glyphStyle(font, geometry.fontSize, density)
    val layouts = line.words.map { measure(measurer, it.glyph, style) }
    val widths = layouts.sumOf { it.size.width }.toFloat()
    val count = layouts.size
    val justified = !line.centered && count > 1
    val minimumGap = geometry.fontSize * if (justified) JUSTIFIED_MIN_GAP else CENTRED_GAP
    val natural = widths + minimumGap * (count - 1)
    val scale = if (natural > geometry.textWidth) geometry.textWidth / natural else 1f
    val gap = when {
        scale < 1f -> minimumGap * scale
        justified -> (geometry.textWidth - widths) / (count - 1)
        else -> minimumGap
    }
    val total = widths * scale + gap * (count - 1)
    var end = if (justified ||
        scale < 1f
    ) {
        geometry.margin + geometry.textWidth
    } else {
        geometry.margin + (geometry.textWidth + total) / 2
    }
    return line.words.zip(layouts) { word, layout ->
        val width = layout.size.width * scale
        val left = end - width
        end = left - gap
        placeWord(word, layout, left, scale, row, geometry)
    }
}

internal fun placeWord(
    word: Word,
    layout: TextLayoutResult,
    left: Float,
    scale: Float,
    row: Int,
    geometry: PageGeometry,
) = PlacedGlyph(
    layout = layout,
    topLeft = Offset(left, geometry.lineTop(row) + (geometry.lineHeight - layout.size.height) / 2),
    scaleX = scale,
    verse = word.verse,
    row = row,
    isVerseEnd = word.isVerseEnd,
)

internal fun placeSurahName(
    surah: Int,
    row: Int,
    geometry: PageGeometry,
    fonts: PageFonts,
    measurer: TextMeasurer,
    density: Density,
) = placeCentred(
    text = MadaniV1Fonts.surahNameGlyph(surah) + MadaniV1Fonts.SURAH_WORD_GLYPH,
    style = glyphStyle(fonts.surahNames, geometry.fontSize * SURAH_NAME_SCALE, density),
    row = row,
    geometry = geometry,
    measurer = measurer,
)

internal fun placeBasmala(
    surah: Int,
    row: Int,
    geometry: PageGeometry,
    fonts: PageFonts,
    measurer: TextMeasurer,
    density: Density,
) = placeCentred(
    text = MadaniV1Fonts.BASMALA_GLYPHS,
    style = glyphStyle(fonts.basmala, geometry.fontSize * BASMALA_SCALE, density),
    row = row,
    geometry = geometry,
    measurer = measurer,
).copy(basmalaOf = surah)

private fun placeCentred(
    text: String,
    style: TextStyle,
    row: Int,
    geometry: PageGeometry,
    measurer: TextMeasurer,
): PlacedGlyph {
    val layout = measure(measurer, text, style)
    val scale = minOf(1f, geometry.textWidth / layout.size.width)
    val width = layout.size.width * scale
    return PlacedGlyph(
        layout = layout,
        topLeft = Offset(
            geometry.margin + (geometry.textWidth - width) / 2,
            geometry.lineTop(row) + (geometry.lineHeight - layout.size.height) / 2,
        ),
        scaleX = scale,
        verse = null,
        row = row,
    )
}

internal fun measure(measurer: TextMeasurer, text: String, style: TextStyle) = measurer.measure(
    text = AnnotatedString(text),
    style = style,
    overflow = TextOverflow.Visible,
    softWrap = false,
    maxLines = 1,
    layoutDirection = LayoutDirection.Ltr,
    constraints = Constraints(),
)

internal fun glyphStyle(font: FontFamily, sizePx: Float, density: Density) =
    TextStyle(fontFamily = font, fontSize = density.fixedSp(sizePx))

internal fun Density.fixedSp(px: Float) = (px / (density * fontScale)).sp

private const val SURAH_NAME_SCALE = 1.3f
private const val BASMALA_SCALE = 1f
private const val JUSTIFIED_MIN_GAP = 0.05f
private const val CENTRED_GAP = 0.2f
