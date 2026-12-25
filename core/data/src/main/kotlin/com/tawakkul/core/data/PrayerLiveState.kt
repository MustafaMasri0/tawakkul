package com.tawakkul.core.data

import com.tawakkul.core.navigation.LiveState
import java.time.Duration
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class PrayerLiveState @Inject constructor(prayerTimes: PrayerTimesRepository) : LiveStateSource {
    override val priority = 0

    override val state: Flow<LiveState?> = prayerTimes.prayerTimes.map { it.liveState }.distinctUntilChanged()

    private val PrayerTimes.liveState: LiveState
        get() = when (this) {
            PrayerTimes.NoPlace -> LiveState.SetPrayerTimes

            is PrayerTimes.Ready -> LiveState.NextPrayer(
                prayer = next.prayer,
                isJumuah = next.isJumuah,
                time = next.time.atZone(zone).toLocalTime(),
                countdown = countdown.takeIf { it <= CountsDownFrom },
            )
        }

    private companion object {
        val CountsDownFrom: Duration = Duration.ofMinutes(30)
    }
}
