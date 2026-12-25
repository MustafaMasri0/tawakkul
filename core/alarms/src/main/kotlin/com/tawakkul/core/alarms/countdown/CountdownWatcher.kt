package com.tawakkul.core.alarms.countdown

import com.tawakkul.core.alarms.AlarmSink
import com.tawakkul.core.alarms.health.AlertHealth
import com.tawakkul.core.alarms.ticks.MinuteWatcher
import com.tawakkul.core.data.AlertSettingsRepository
import com.tawakkul.core.data.PlaceRepository
import com.tawakkul.core.data.PrayerTimes
import com.tawakkul.core.data.PrayerTimesRepository
import java.time.Clock
import java.time.Duration
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach

interface CountdownDisplay {
    fun show(times: PrayerTimes.Ready, left: Duration?)

    fun hide()
}

class CountdownWatcher @Inject constructor(
    private val settings: AlertSettingsRepository,
    places: PlaceRepository,
    health: AlertHealth,
    private val prayerTimes: PrayerTimesRepository,
    private val sink: AlarmSink,
    private val display: CountdownDisplay,
    private val clock: Clock,
) : MinuteWatcher {
    override val isWatching: Flow<Boolean> =
        combine(settings.settings, places.place, health.report) { settings, place, report ->
            settings.countdown.isOn && place != null && report.phone.showsNotifications
        }.distinctUntilChanged()
            .onEach { if (!it) display.hide() }

    override suspend fun onMinute() {
        val times = prayerTimes.prayerTimes.first() as? PrayerTimes.Ready ?: return
        val hiddenUntil = settings.settings.first().countdown.hiddenUntil
        if (hiddenUntil == null || clock.instant() >= hiddenUntil) {
            display.show(times, left = times.countdown.takeIf { sink.exactAllowed.first() })
        }
    }

    suspend fun onDismissed() {
        val times = prayerTimes.prayerTimes.first() as? PrayerTimes.Ready ?: return
        settings.update { it.copy(countdown = it.countdown.copy(hiddenUntil = times.next.time)) }
    }
}
