package com.tawakkul.core.quran

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import com.tawakkul.core.designsystem.theme.PageColors
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.WordRange

internal fun DrawScope.drawText(layout: PageLayout, ink: Color, words: WordRange?, colors: WordColors) {
    if (words != null) {
        val padding = layout.geometry.fontSize * WORD_PADDING
        drawRows(layout, layout.wordRows(words), padding, layout.geometry.fontSize * WORD_CORNER, colors.fill)
    }
    layout.glyphs.forEach { glyph ->
        val recited = words != null && glyph.isIn(words)
        scale(scaleX = glyph.scaleX, scaleY = 1f, pivot = glyph.topLeft) {
            drawText(glyph.layout, color = if (recited) colors.ink else ink, topLeft = glyph.topLeft)
        }
    }
}

internal fun DrawScope.drawHighlight(layout: PageLayout, verses: Set<VerseKey>, basmala: Int?, color: Color) {
    val padding = layout.geometry.fontSize * HIGHLIGHT_PADDING
    val rows = verses.flatMap(layout::verseRows) + basmala?.let(layout::basmalaRows).orEmpty()
    drawRows(layout, rows, padding, padding, color)
}

private fun DrawScope.drawRows(
    layout: PageLayout,
    rows: List<Pair<Int, ClosedFloatingPointRange<Float>>>,
    padding: Float,
    corner: Float,
    color: Color,
) {
    val geometry = layout.geometry
    val inset = geometry.lineHeight * HIGHLIGHT_INSET
    rows.forEach { (row, span) ->
        drawRoundRect(
            color = color,
            topLeft = Offset(span.start - padding, geometry.lineTop(row) + inset),
            size = Size(span.endInclusive - span.start + 2 * padding, geometry.lineHeight - 2 * inset),
            cornerRadius = CornerRadius(corner),
        )
    }
}

internal fun DrawScope.drawPageEdges(page: Int, colors: PageColors) {
    val outerLeft = page % 2 == 0
    val stroke = EDGE_STROKE.toPx()
    val step = EDGE_STEP.toPx()
    EDGE_ALPHAS.forEachIndexed { index, alpha ->
        val x = (index * step + stroke).let { if (outerLeft) it else size.width - it }
        drawLine(colors.frame.copy(alpha = alpha), Offset(x, 0f), Offset(x, size.height), stroke)
    }
    val spine = SPINE_WIDTH.toPx()
    val shade = colors.frame.copy(alpha = SPINE_ALPHA)
    val spineLeft = if (outerLeft) size.width - spine else 0f
    drawRect(
        brush = Brush.horizontalGradient(
            colors = if (outerLeft) listOf(Color.Transparent, shade) else listOf(shade, Color.Transparent),
            startX = spineLeft,
            endX = spineLeft + spine,
        ),
        topLeft = Offset(spineLeft, 0f),
        size = Size(spine, size.height),
    )
}

private val EDGE_ALPHAS = listOf(0.55f, 0.4f, 0.28f, 0.16f)
private val EDGE_STROKE = 1.dp
private val EDGE_STEP = 3.dp
private val SPINE_WIDTH = 14.dp
private const val SPINE_ALPHA = 0.12f
private const val HIGHLIGHT_INSET = 0.08f
private const val HIGHLIGHT_PADDING = 0.12f
private const val WORD_PADDING = 0.06f
private const val WORD_CORNER = 0.2f
