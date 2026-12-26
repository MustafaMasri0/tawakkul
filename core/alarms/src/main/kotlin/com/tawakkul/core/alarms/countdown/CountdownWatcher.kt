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
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface CountdownDisplay {
    fun show(times: PrayerTimes.Ready, left: Duration?)

    fun hide()
}

@Singleton
class CountdownWatcher @Inject constructor(
    private val settings: AlertSettingsRepository,
    places: PlaceRepository,
    health: AlertHealth,
    private val prayerTimes: PrayerTimesRepository,
    private val sink: AlarmSink,
    private val display: CountdownDisplay,
    private val clock: Clock,
) : MinuteWatcher {
    private val turn = Mutex()

    private val isOn: Flow<Boolean> =
        combine(settings.settings, places.place, health.report) { settings, place, report ->
            settings.countdown.isOn && place != null && report.phone.showsNotifications
        }

    override val isWatching: Flow<Boolean> = isOn.distinctUntilChanged()
        .onEach { if (!it) turn.withLock { display.hide() } }

    override suspend fun onMinute() {
        val times = prayerTimes.prayerTimes.first() as? PrayerTimes.Ready ?: return
        val left = times.countdown.takeIf { sink.exactAllowed.first() }
        turn.withLock {
            val hiddenUntil = settings.settings.first().countdown.hiddenUntil
            if (isOn.first() && (hiddenUntil == null || clock.instant() >= hiddenUntil)) {
                display.show(times, left)
            }
        }
    }

    suspend fun onDismissed() {
        val times = prayerTimes.prayerTimes.first() as? PrayerTimes.Ready ?: return
        settings.update { it.copy(countdown = it.countdown.copy(hiddenUntil = times.next.time)) }
    }
}
