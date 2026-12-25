package com.tawakkul.widgets

import android.content.Context
import android.content.res.Configuration
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.TypedValue
import androidx.annotation.ColorRes
import androidx.annotation.DimenRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.color.ColorProvider
import androidx.glance.unit.ColorProvider

internal data class Line(val text: String, @param:DimenRes val size: Int)

internal class WidgetKit(val context: Context) {
    private val metrics = context.resources.displayMetrics
    private val day = context.inNightMode(Configuration.UI_MODE_NIGHT_NO)
    private val night = context.inNightMode(Configuration.UI_MODE_NIGHT_YES)
    private val paint = TextPaint().apply { typeface = Typeface.DEFAULT_BOLD }

    val hasLargeText: Boolean get() = context.resources.configuration.fontScale >= LARGE_TEXT

    fun color(@ColorRes id: Int): ColorProvider =
        ColorProvider(day = Color(day.getColor(id)), night = Color(night.getColor(id)))

    fun dp(@DimenRes id: Int): Dp = (context.resources.getDimension(id) / metrics.density).dp

    fun fit(line: Line, width: Dp): TextUnit = fit(listOf(line), width).single()

    fun fit(lines: List<Line>, width: Dp, height: Dp = Dp.Infinity): List<TextUnit> {
        val room = width.value * metrics.density
        val sizes = lines.map { line ->
            val wanted = context.resources.getDimension(line.size)
            val needed = line.width(wanted)
            if (needed <= room) wanted else wanted * room / needed
        }
        val needed = lines.zip(sizes) { line, size -> line.height(size) }.sum()
        val shrink = (height.value * metrics.density / needed).coerceAtMost(1f)
        val smallest = context.resources.getDimension(R.dimen.widget_text_smallest)
        return sizes.map { (it * shrink).coerceAtLeast(smallest).toSp() }
    }

    private fun Line.width(size: Float): Float {
        paint.textSize = size
        return Layout.getDesiredWidth(text, paint) + 1
    }

    private fun Line.height(size: Float): Int {
        paint.textSize = size
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, Int.MAX_VALUE / 2)
            .apply { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) setUseLineSpacingFromFallbacks(true) }
            .build()
            .height
    }

    private fun Float.toSp(): TextUnit = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        TypedValue.deriveDimension(TypedValue.COMPLEX_UNIT_SP, this, metrics)
    } else {
        this / TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 1f, metrics)
    }.sp

    private fun Context.inNightMode(mode: Int): Context = createConfigurationContext(
        Configuration(resources.configuration).apply {
            uiMode = uiMode and Configuration.UI_MODE_NIGHT_MASK.inv() or mode
        },
    )

    private companion object {
        const val LARGE_TEXT = 1.3f
    }
}
