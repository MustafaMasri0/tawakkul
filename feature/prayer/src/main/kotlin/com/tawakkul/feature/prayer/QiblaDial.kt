package com.tawakkul.feature.prayer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import com.tawakkul.core.prayertimes.shortestTurn
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun QiblaDial(qibla: Int, heading: Int?, modifier: Modifier = Modifier) {
    val facing = remember { ContinuousDegrees(heading ?: 0) }.follow(heading ?: 0)
    val top by animateFloatAsState(facing)
    val colors = dialColors()
    val letters = letters()
    val mosque = painterResource(R.drawable.prayer_ic_mosque)
    Canvas(
        modifier
            .padding(vertical = dimensionResource(R.dimen.prayer_dial_gap))
            .widthIn(max = dimensionResource(R.dimen.prayer_dial))
            .fillMaxWidth()
            .aspectRatio(1f),
    ) {
        drawCircle(colors.face, radius = unit(FACE))
        for (mark in 0 until MARKS) drawMark(mark, top, colors.marks)
        letters.forEachIndexed { quarter, letter ->
            val color = if (quarter == 0) colors.qibla else colors.marks
            val center = at(quarter * QUARTER - top, LETTERS)
            drawLetter(letter, color, center)
        }
        drawNeedle(qibla - top, colors)
        drawMosque(mosque, at(qibla - top, MOSQUE), colors)
        if (heading != null) drawPointer(colors.pointer)
    }
}

private class ContinuousDegrees(start: Int) {
    private var degrees = start.toFloat()

    fun follow(heading: Int): Float {
        degrees += shortestTurn(degrees, heading.toFloat())
        return degrees
    }
}

private class DialColors(val face: Color, val marks: Color, val qibla: Color, val onQibla: Color, val pointer: Color)

@Composable
private fun dialColors() = MaterialTheme.colorScheme.run {
    DialColors(
        face = surfaceContainer,
        marks = onSurfaceVariant,
        qibla = primary,
        onQibla = onPrimary,
        pointer = onSurface,
    )
}

@Composable
private fun letters(): List<TextLayoutResult> {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.titleMedium
    return listOf(R.string.prayer_north, R.string.prayer_east, R.string.prayer_south, R.string.prayer_west)
        .map { measurer.measure(stringResource(it), style) }
}

private fun DrawScope.unit(length: Float) = length * size.minDimension / DIAL

private fun DrawScope.at(degrees: Float, distance: Float): Offset {
    val angle = Math.toRadians(degrees.toDouble())
    return center + Offset(sin(angle).toFloat(), -cos(angle).toFloat()) * unit(distance)
}

private fun DrawScope.drawMark(mark: Int, top: Float, color: Color) {
    val isLong = mark % LONG_MARK_EVERY == 0
    val degrees = mark * QUARTER * QUARTERS / MARKS - top
    drawLine(
        color = color,
        start = at(degrees, MARKS_END),
        end = at(degrees, if (isLong) LONG_MARK_START else SHORT_MARK_START),
        strokeWidth = unit(if (isLong) LONG_MARK_WIDTH else SHORT_MARK_WIDTH),
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawLetter(text: TextLayoutResult, color: Color, center: Offset) {
    val corner = center - Offset(text.size.width / 2f, text.size.height / 2f)
    drawText(textLayoutResult = text, color = color, topLeft = corner)
}

private fun DrawScope.drawNeedle(degrees: Float, colors: DialColors) {
    drawLine(colors.qibla, center, at(degrees, NEEDLE), unit(NEEDLE_WIDTH), StrokeCap.Round)
    drawCircle(colors.qibla, unit(HUB))
}

private fun DrawScope.drawMosque(mosque: Painter, center: Offset, colors: DialColors) {
    drawCircle(colors.qibla, unit(BADGE), center)
    val icon = unit(BADGE_ICON)
    translate(center.x - icon / 2, center.y - icon / 2) {
        with(mosque) { draw(Size(icon, icon), colorFilter = ColorFilter.tint(colors.onQibla)) }
    }
}

private fun DrawScope.drawPointer(color: Color) {
    val tip = at(0f, POINTER_TIP)
    val base = at(0f, POINTER_BASE)
    val half = Offset(unit(POINTER_HALF_WIDTH), 0f)
    drawPath(
        Path().apply {
            moveTo(tip.x, tip.y)
            lineTo((base - half).x, base.y)
            lineTo((base + half).x, base.y)
            close()
        },
        color,
    )
}

private const val DIAL = 360f
private const val FACE = 140f
private const val MARKS = 36
private const val LONG_MARK_EVERY = 3
private const val MARKS_END = 126f
private const val LONG_MARK_START = 116f
private const val SHORT_MARK_START = 121f
private const val LONG_MARK_WIDTH = 2f
private const val SHORT_MARK_WIDTH = 1f
private const val LETTERS = 96f
private const val NEEDLE = 70f
private const val NEEDLE_WIDTH = 6f
private const val HUB = 8f
private const val MOSQUE = 140f
private const val BADGE = 22f
private const val BADGE_ICON = 24f
private const val POINTER_TIP = 165f
private const val POINTER_BASE = 179f
private const val POINTER_HALF_WIDTH = 9f
private const val QUARTERS = 4
private const val QUARTER = 90f
