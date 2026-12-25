package com.tawakkul.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.os.BundleCompat
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import androidx.glance.appwidget.R as GlanceR
import com.tawakkul.core.alarms.notify.EXTRA_OPEN_PRAYER_TIMES

internal enum class WidgetKind(val provider: Class<out PrayerWidget>) {
    NextPrayer(NextPrayerWidget::class.java),
    Today(TodayWidget::class.java),
}

@OptIn(ExperimentalGlanceRemoteViewsApi::class)
internal class WidgetViews(private val context: Context) {
    private val glance = GlanceRemoteViews()
    private val kit = WidgetKit(context)

    suspend fun draw(kind: WidgetKind, state: WidgetState, options: Bundle): RemoteViews {
        val sizes = options.sizes()
        val views = sizes.map { draw(kind, state, it) }
        return when {
            views.size == 1 -> views.single()

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                RemoteViews(sizes.map { SizeF(it.width.value, it.height.value) }.zip(views).toMap())

            else -> RemoteViews(views.first(), views.last())
        }
    }

    private suspend fun draw(kind: WidgetKind, state: WidgetState, size: DpSize): RemoteViews {
        val content = glance.compose(context, size) { Content(kind, state, size) }.remoteViews
        return RemoteViews(context.packageName, R.layout.widget_root).apply {
            removeAllViews(android.R.id.background)
            addView(android.R.id.background, content)
            faceTheLanguage()
            setContentDescription(android.R.id.background, state.spoken(kind, context))
            setOnClickPendingIntent(android.R.id.background, openPrayerTimes())
        }
    }

    private fun RemoteViews.faceTheLanguage() {
        val direction = context.resources.configuration.layoutDirection
        val drawnByGlance = List(MOST_VIEWS) { GlanceR.id.glance_view_id_000 + it }
        (drawnByGlance + android.R.id.background).forEach { setInt(it, "setLayoutDirection", direction) }
    }

    @Composable
    private fun Content(kind: WidgetKind, state: WidgetState, size: DpSize) = when (kind) {
        WidgetKind.NextPrayer -> NextPrayerLayout(state, size, kit)
        WidgetKind.Today -> TodayLayout(state, size, kit)
    }

    private fun openPrayerTimes(): PendingIntent? =
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            it.putExtra(EXTRA_OPEN_PRAYER_TIMES, true)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            PendingIntent.getActivity(context, WIDGET_TAP, it, PendingIntent.FLAG_IMMUTABLE)
        }

    private companion object {
        const val WIDGET_TAP = 6_001
        const val MOST_VIEWS = 100
    }
}

private fun Bundle.sizes(): List<DpSize> {
    val exact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        BundleCompat.getParcelableArrayList(this, AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF::class.java)
            ?.map { DpSize(it.width.dp, it.height.dp) }
    } else {
        null
    }
    return exact?.distinct()?.ifEmpty { null } ?: listOf(
        DpSize(
            getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH).dp,
            getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT).dp,
        ),
        DpSize(
            getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).dp,
            getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).dp,
        ),
    )
}
