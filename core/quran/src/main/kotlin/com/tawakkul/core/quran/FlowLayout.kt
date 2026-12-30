package com.tawakkul.core.quran

import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.unit.Density
import com.tawakkul.core.model.DhikrPart
import com.tawakkul.core.model.PageLine
import com.tawakkul.core.model.QuranPage
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.Word

internal sealed interface FlowBlock {
    data class SurahName(val surah: Int) : FlowBlock

    data class Basmala(val surah: Int) : FlowBlock

    data class Words(val words: List<Word>, val lineEnds: Set<Int>) : FlowBlock
}

internal fun QuranPage.flowBlocks(): List<FlowBlock> = buildList {
    val run = mutableListOf<PageLine.Verses>()
    lines.forEach { line ->
        if (line is PageLine.Verses) {
            run += line
        } else {
            if (run.isNotEmpty()) add(run.toWords())
            run.clear()
            add(if (line is PageLine.SurahName) FlowBlock.SurahName(line.surah) else FlowBlock.Basmala(line.surah))
        }
    }
    if (run.isNotEmpty()) add(run.toWords())
}

internal fun QuranPage.verseBlock(verse: VerseKey): FlowBlock.Words = passageBlock(listOf(verse))

internal fun QuranPage.passageBlock(verses: List<VerseKey>, quote: DhikrPart.Verses? = null): FlowBlock.Words {
    val all = lines.filterIsInstance<PageLine.Verses>().toWords()
    return all.copy(words = all.words.filter { it.verse in verses && quote.holds(it) })
}

private fun List<PageLine.Verses>.toWords() = FlowBlock.Words(
    words = flatMap(PageLine.Verses::words),
    lineEnds = mapNotNullTo(mutableSetOf()) { it.words.lastOrNull()?.id },
)

internal fun layoutFlow(
    blocks: List<FlowBlock>,
    geometry: PageGeometry,
    justified: Boolean,
    fonts: PageFonts,
    measurer: TextMeasurer,
    density: Density,
    centered: Boolean = false,
): PageLayout {
    val glyphs = mutableListOf<PlacedGlyph>()
    var row = 0
    blocks.forEach { block ->
        when (block) {
            is FlowBlock.SurahName -> glyphs += placeSurahName(block.surah, row++, geometry, fonts, measurer, density)

            is FlowBlock.Basmala -> {
                glyphs += placeBasmala(block.surah, row++, geometry, fonts, measurer, density)
            }

            is FlowBlock.Words -> {
                val layouts = glyphStyle(fonts.page, geometry.fontSize * fonts.textScale, density).let { style ->
                    block.words.map { measure(measurer, it.glyph, style) }
                }
                val flow = FlowWords(
                    widths = layouts.map { it.size.width.toFloat() },
                    gaps = block.words.map { word ->
                        geometry.fontSize * if (word.id in block.lineEnds) LINE_END_GAP else WORD_GAP
                    },
                    verseEnds = block.words.map(Word::isVerseEnd),
                )
                val rows = flow.wrap(geometry.textWidth)
                rows.forEachIndexed { index, words ->
                    val fill = justified && index < rows.lastIndex
                    val placed = flow.place(words, geometry.textWidth, fill)
                    val shift = if (centered) placed.last().left / 2 else 0f
                    placed.forEach { (word, start, scale) ->
                        glyphs += placeWord(block.words[word], layouts[word], start - shift, scale, row, geometry)
                    }
                    row++
                }
            }
        }
    }
    return PageLayout(geometry.copy(height = row * geometry.lineHeight), glyphs, emptyMap())
}

internal data class PlacedWord(val index: Int, val left: Float, val scale: Float)

internal class FlowWords(
    private val widths: List<Float>,
    private val gaps: List<Float>,
    private val verseEnds: List<Boolean>,
) {
    fun wrap(maxWidth: Float): List<IntRange> = buildList {
        var start = 0
        for (index in 1..widths.lastIndex) {
            if (width(start..index) > maxWidth) {
                val next = if (verseEnds[index] && index - 1 > start) index - 1 else index
                add(start until next)
                start = next
            }
        }
        if (widths.isNotEmpty()) add(start..widths.lastIndex)
    }

    fun place(words: IntRange, maxWidth: Float, fill: Boolean): List<PlacedWord> {
        val natural = width(words)
        val scale = minOf(1f, maxWidth / natural)
        val extra = if (fill && words.first < words.last) {
            (maxWidth - natural * scale) / (words.last - words.first)
        } else {
            0f
        }
        var end = maxWidth
        return words.map { index ->
            val left = end - widths[index] * scale
            end = left - gaps[index] * scale - extra
            PlacedWord(index, left, scale)
        }
    }

    private fun width(words: IntRange): Float =
        words.sumOf { widths[it].toDouble() }.toFloat() + (words.first until words.last).sumOf { gaps[it].toDouble() }
            .toFloat()
}

private const val WORD_GAP = 0.06f
private const val LINE_END_GAP = 0.22f
