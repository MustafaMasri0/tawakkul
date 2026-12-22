package com.tawakkul.core.quran

import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.min

@Immutable
data class PageFrame(val width: Dp, val top: Dp, val bottom: Dp)

fun pageFrame(maxWidth: Dp, height: Dp, margin: Dp): PageFrame {
    val available = height - margin * 2
    val lines = PageGeometry.LINES_PER_PAGE * PageGeometry.LINE_PER_PAGE_WIDTH
    val labels = PAGE_LABEL_BAND * 2
    val width = min(maxWidth, available / (lines + labels))
    val padding = (height - width * lines) / 2
    return PageFrame(width = width, top = padding, bottom = padding)
}

@Immutable
class PageInset(
    val top: Dp,
    val bottom: () -> Dp,
    val pivot: Float,
    val amount: () -> Float,
    val widthShown: () -> Float,
)

internal data class PageScale(val scale: Float, val shift: Float) {
    fun towards(other: PageScale, amount: Float) = PageScale(
        scale = scale + (other.scale - scale) * amount,
        shift = shift + (other.shift - shift) * amount,
    )

    companion object {
        val None = PageScale(1f, 0f)

        fun between(geometry: PageGeometry, top: Float, bottom: Float, largest: Float = 1f): PageScale {
            val lines = geometry.linesBottom - geometry.linesTop
            val room = geometry.height - top - bottom
            val scale = (room / lines).coerceAtMost(largest)
            return PageScale(scale, top + (room - lines * scale) / 2 - geometry.linesTop * scale)
        }
    }
}

internal fun PageInset.scaleOf(geometry: PageGeometry, density: Density): PageScale {
    val largest = widthShown()
    val unbarred = PageScale.between(geometry, top = 0f, bottom = 0f, largest = largest)
    val barred = with(density) { PageScale.between(geometry, top.toPx(), bottom().toPx(), largest) }
    return unbarred.towards(barred, amount())
}

internal fun Modifier.resizedWidth(inset: PageInset?, scale: () -> PageScale) = if (inset == null) {
    this
} else {
    graphicsLayer {
        scaleX = scale().scale
        transformOrigin = TransformOrigin(inset.pivot, 0f)
    }
}

internal fun Modifier.resized(inset: PageInset?, scale: () -> PageScale, lift: () -> Float) = if (inset == null) {
    this
} else {
    graphicsLayer {
        val current = scale()
        scaleX = current.scale
        scaleY = current.scale
        translationY = current.shift - lift()
        transformOrigin = TransformOrigin(inset.pivot, 0f)
    }
}

internal const val PAGE_LABEL_BAND = 0.08f
