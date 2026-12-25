package com.tawakkul.core.data

import com.tawakkul.core.database.di.IoDispatcher
import com.tawakkul.core.prayertimes.Timetable
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn

@Singleton
internal class OfflinePrayerTimesRepository @Inject constructor(
    timetables: TimetableRepository,
    private val clock: Clock,
    @IoDispatcher dispatcher: CoroutineDispatcher,
) : PrayerTimesRepository {
    @OptIn(ExperimentalCoroutinesApi::class)
    override val prayerTimes: Flow<PrayerTimes> = timetables.timetable
        .flatMapLatest { if (it == null) flowOf(PrayerTimes.NoPlace) else it.ticking() }
        .distinctUntilChanged()
        .flowOn(dispatcher)

    private fun Timetable.ticking(): Flow<PrayerTimes> = flow {
        while (true) {
            emit(timesAt(clock.instant()))
            delay(TICK_MILLIS)
        }
    }

    private fun Timetable.timesAt(now: Instant): PrayerTimes.Ready {
        val shown = at(now)
        val today = now.atZone(place.zone).toLocalDateTime().truncatedTo(ChronoUnit.MINUTES)
        return PrayerTimes.Ready(
            place = place,
            now = today,
            today = shown.today,
            next = shown.next,
            countdown = countdown(Duration.between(now, shown.next.time)),
            iqama = iqama(shown.today),
            khutbah = khutbah(shown.today.date),
            hijriDate = today.toLocalDate().plusDays(settings.hijriDays.toLong()),
        )
    }

    private fun countdown(left: Duration): Duration {
        val seconds = left.plusNanos(NANOS_PER_SECOND - 1).seconds
        return if (seconds <= SECONDS_PER_MINUTE) {
            Duration.ofSeconds(seconds)
        } else {
            Duration.ofMinutes((seconds + SECONDS_PER_MINUTE - 1) / SECONDS_PER_MINUTE)
        }
    }

    private companion object {
        const val TICK_MILLIS = 1_000L
        const val SECONDS_PER_MINUTE = 60L
        const val NANOS_PER_SECOND = 1_000_000_000L
    }
}
