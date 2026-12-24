package com.tawakkul.feature.reader

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.unit.LayoutDirection

@Composable
internal fun Modifier.progressRing(color: Color, progress: () -> Float): Modifier {
    val width = dimensionResource(R.dimen.reader_pill_ring)
    val joint = dimensionResource(R.dimen.reader_pill_joint)
    return drawWithCache {
        val stroke = width.toPx()
        val outline = ringPath(size, stroke / 2, joint.toPx())
        val measure = PathMeasure().apply { setPath(outline, false) }
        val mirrored = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
        onDrawWithContent {
            drawContent()
            val filled = Path()
            measure.getSegment(0f, measure.length * progress().coerceIn(0f, 1f), filled)
            scale(scaleX = mirrored, scaleY = 1f) {
                drawPath(outline, color.copy(alpha = TRACK_ALPHA), style = Stroke(stroke))
                drawPath(filled, color, style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
    }
}

private fun ringPath(size: Size, inset: Float, joint: Float): Path {
    val bounds = Rect(inset, inset, size.width - inset, size.height - inset)
    val round = CornerRadius(bounds.height / 2)
    val tight = CornerRadius((joint - inset).coerceAtLeast(0f))
    return Path().apply {
        moveTo(bounds.left + round.x, bounds.top)
        lineTo(bounds.right - tight.x, bounds.top)
        corner(Rect(bounds.right - 2 * tight.x, bounds.top, bounds.right, bounds.top + 2 * tight.y), TOP)
        lineTo(bounds.right, bounds.bottom - tight.y)
        corner(Rect(bounds.right - 2 * tight.x, bounds.bottom - 2 * tight.y, bounds.right, bounds.bottom), END)
        lineTo(bounds.left + round.x, bounds.bottom)
        arcTo(Rect(bounds.left, bounds.top, bounds.left + 2 * round.x, bounds.bottom), BOTTOM, HALF_TURN, false)
    }
}

private fun Path.corner(bounds: Rect, start: Float) {
    if (bounds.width > 0f) arcTo(bounds, start, QUARTER_TURN, false)
}

private const val TRACK_ALPHA = 0.22f
private const val TOP = -90f
private const val END = 0f
private const val BOTTOM = 90f
private const val QUARTER_TURN = 90f
private const val HALF_TURN = 180f
