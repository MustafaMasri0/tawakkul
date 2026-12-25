package com.tawakkul.widgets

import android.os.Build
import android.os.SystemClock
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.RowScope
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.wrapContentSize
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

@Composable
internal fun Arch(
    kit: WidgetKit,
    width: Dp,
    color: ColorProvider,
    modifier: GlanceModifier = GlanceModifier,
    @DrawableRes foot: Int = R.drawable.widget_foot,
    content: @Composable () -> Unit,
) {
    val top = width / 2
    Box(modifier, contentAlignment = Alignment.TopCenter) {
        Backdrop(foot, color, GlanceModifier.fillMaxSize().padding(top = top - kit.dp(R.dimen.widget_arch_overlap)))
        Backdrop(R.drawable.widget_arch, color, GlanceModifier.fillMaxWidth().height(top))
        content()
    }
}

@Composable
internal fun Block(
    @DrawableRes shape: Int,
    color: ColorProvider,
    modifier: GlanceModifier = GlanceModifier,
    content: @Composable () -> Unit,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Backdrop(shape, color, GlanceModifier.fillMaxSize())
        content()
    }
}

@Composable
private fun Backdrop(@DrawableRes shape: Int, color: ColorProvider, modifier: GlanceModifier = GlanceModifier) {
    Image(
        provider = ImageProvider(shape),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        colorFilter = ColorFilter.tint(color),
        modifier = modifier,
    )
}

@Composable
internal fun WidgetText(text: String, size: TextUnit, color: ColorProvider, weight: FontWeight = FontWeight.Medium) {
    Text(text, style = TextStyle(color = color, fontSize = size, fontWeight = weight), maxLines = 1)
}

@Composable
internal fun RowScope.FillingText(
    text: String,
    size: TextUnit,
    color: ColorProvider,
    weight: FontWeight = FontWeight.Medium,
) {
    Box(GlanceModifier.defaultWeight()) { WidgetText(text, size, color, weight) }
}

@Composable
internal fun CountdownText(countdown: Countdown?, size: TextUnit, @ColorRes color: Int, kit: WidgetKit) {
    if (countdown is Countdown.Seconds) {
        AndroidRemoteViews(
            remoteViews = seconds(countdown, size, color, kit),
            modifier = GlanceModifier.wrapContentSize(),
        )
    } else {
        WidgetText(countdown.text(kit), size, kit.color(color))
    }
}

internal fun Countdown?.text(kit: WidgetKit): String = when (this) {
    null -> " "
    is Countdown.Minutes -> text
    is Countdown.Seconds -> kit.context.getString(R.string.widget_in, LONGEST_SECONDS)
}

private fun seconds(countdown: Countdown.Seconds, size: TextUnit, @ColorRes color: Int, kit: WidgetKit) =
    RemoteViews(kit.context.packageName, R.layout.widget_seconds).apply {
        val endsAt = SystemClock.elapsedRealtime() + countdown.left.toMillis()
        setChronometer(R.id.widget_seconds, endsAt, kit.context.getString(R.string.widget_in), true)
        setChronometerCountDown(R.id.widget_seconds, true)
        setTextViewTextSize(R.id.widget_seconds, TypedValue.COMPLEX_UNIT_SP, size.value)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            setColor(R.id.widget_seconds, "setTextColor", color)
        } else {
            setTextColor(R.id.widget_seconds, kit.context.getColor(color))
        }
    }

private const val LONGEST_SECONDS = "00:00"
