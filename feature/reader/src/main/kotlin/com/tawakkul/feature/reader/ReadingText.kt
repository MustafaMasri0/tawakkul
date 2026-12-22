package com.tawakkul.feature.reader

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.tawakkul.core.model.LineSpacing
import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.model.TextSize
import com.tawakkul.core.quran.QuranTextStyle

internal fun ReadingSettings.quranTextStyle() = QuranTextStyle(
    size = textSize.dp,
    lineSpacing = when (lineSpacing) {
        LineSpacing.Compact -> COMPACT_LINES
        LineSpacing.Normal -> NORMAL_LINES
        LineSpacing.Relaxed -> RELAXED_LINES
    },
)

@Composable
internal fun Modifier.pinchTextSize(size: Int, onSizeChange: (Int) -> Unit): Modifier {
    val currentSize by rememberUpdatedState(size)
    val change by rememberUpdatedState(onSizeChange)
    return pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var scaled = currentSize.toFloat()
            var last = currentSize
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.changes.count(PointerInputChange::pressed) > 1) {
                    scaled = (scaled * event.calculateZoom())
                        .coerceIn(TextSize.MIN.toFloat(), TextSize.MAX.toFloat())
                    event.changes.forEach(PointerInputChange::consume)
                    val next = TextSize.nearest(scaled)
                    if (next != last) change(next)
                    last = next
                }
            } while (event.changes.any(PointerInputChange::pressed))
        }
    }
}

private const val COMPACT_LINES = 1.75f
private const val NORMAL_LINES = 2.1f
private const val RELAXED_LINES = 2.5f
