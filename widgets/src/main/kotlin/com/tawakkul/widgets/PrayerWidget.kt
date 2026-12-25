package com.tawakkul.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import com.tawakkul.core.alarms.di.AlarmScope
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@AndroidEntryPoint
abstract class PrayerWidget : AppWidgetProvider() {
    @Inject
    lateinit var widgets: PrayerWidgets

    @Inject
    @AlarmScope
    lateinit var scope: CoroutineScope

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = refresh()

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) =
        refresh()

    override fun onDeleted(context: Context, ids: IntArray) = refresh()

    private fun refresh() {
        val result = goAsync()
        scope.launch {
            try {
                widgets.onPlacedChanged()
            } finally {
                result?.finish()
            }
        }
    }
}

@AndroidEntryPoint
class NextPrayerWidget : PrayerWidget()

@AndroidEntryPoint
class TodayWidget : PrayerWidget()
