package com.tawakkul.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import android.util.Log
import androidx.core.content.ContextCompat
import com.tawakkul.core.alarms.AlarmSink
import com.tawakkul.core.alarms.ticks.MinuteWatcher
import com.tawakkul.core.data.TimetableRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class PrayerWidgets @Inject constructor(
    @ApplicationContext private val context: Context,
    private val timetables: TimetableRepository,
    private val sink: AlarmSink,
    private val clock: Clock,
    private val batterySaver: BatterySaver,
) : MinuteWatcher {
    private val drawing = Mutex()

    private val isPlaced = MutableStateFlow(placed().isNotEmpty())

    override val isWatching: Flow<Boolean> = combine(isPlaced, batterySaver.holdsBackTicks) { placed, _ -> placed }

    override suspend fun onMinute() = draw()

    suspend fun onLanguageChanged() = draw()

    suspend fun onPlacedChanged() {
        isPlaced.value = placed().isNotEmpty()
        draw()
    }

    private suspend fun draw(): Unit = drawing.withLock {
        val failure = runCatching { drawPlaced() }.exceptionOrNull()
        if (failure != null) {
            if (failure !is Exception || failure is CancellationException) throw failure
            Log.w("PrayerWidgets", "The widgets could not be drawn", failure)
        }
    }

    private suspend fun drawPlaced() {
        val placed = placed()
        if (placed.isEmpty()) return
        val localized = ContextCompat.getContextForLanguage(context).facingItsLanguage()
        val state = widgetState(timetables.timetable.first(), clock.instant(), canCountDown(), localized)
        val views = WidgetViews(localized)
        val manager = AppWidgetManager.getInstance(context)
        placed.forEach { (id, kind) ->
            manager.updateAppWidget(id, views.draw(kind, state, manager.getAppWidgetOptions(id)))
        }
    }

    private fun placed(): Map<Int, WidgetKind> {
        val manager = AppWidgetManager.getInstance(context) ?: return emptyMap()
        return WidgetKind.entries.flatMap { kind ->
            manager.getAppWidgetIds(ComponentName(context, kind.provider)).map { it to kind }
        }.toMap()
    }

    private fun Context.facingItsLanguage(): Context = createConfigurationContext(
        Configuration(resources.configuration).apply { setLayoutDirection(locales[0]) },
    )

    private suspend fun canCountDown(): Boolean = sink.exactAllowed.first() && !batterySaver.holdsBackTicks.first()
}
