package com.tawakkul.core.data

import android.content.Context
import com.tawakkul.core.database.di.IoDispatcher
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.prayertimes.Calculation
import com.tawakkul.core.prayertimes.IqamaTimes
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.prayertimes.PrayerCalendar
import dagger.hilt.android.qualifiers.ApplicationContext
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
    @param:ApplicationContext private val context: Context,
    places: PlaceRepository,
    private val clock: Clock,
    @IoDispatcher dispatcher: CoroutineDispatcher,
) : PrayerTimesRepository {
    private val iqamaTimes by lazy {
        IqamaTimes.parse(context.assets.open(IQAMA).bufferedReader().use { it.readText() })
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override val prayerTimes: Flow<PrayerTimes> = places.place
        .distinctUntilChanged()
        .flatMapLatest { place -> if (place == null) flowOf(PrayerTimes.NoPlace) else timesAt(place) }
        .distinctUntilChanged()
        .flowOn(dispatcher)

    private fun timesAt(place: Place): Flow<PrayerTimes> = flow {
        val calendar = PrayerCalendar(place, Calculation.forCountry(place.city.country))
        while (true) {
            emit(calendar.timesAt(clock.instant(), place))
            delay(TICK_MILLIS)
        }
    }

    private fun PrayerCalendar.timesAt(now: Instant, place: Place): PrayerTimes.Ready {
        val shown = at(now)
        val rule = iqamaTimes.ruleFor(place.city.country, shown.next.date)
        val times = PrayerTimes.Ready(
            place = place,
            now = now.atZone(place.zone).toLocalDateTime().truncatedTo(ChronoUnit.MINUTES),
            today = shown.today,
            next = shown.next,
            countdown = countdown(Duration.between(now, shown.next.time)),
            iqama = null,
            khutbah = null,
        )
        val congregations = if (times.isFriday) Prayer.entries - Prayer.Dhuhr else Prayer.entries
        return times.copy(
            iqama = rule?.minutes?.let { minutes ->
                congregations.associateWith {
                    shown.today.adhan.getValue(it).plus(minutes.getValue(it).toLong(), ChronoUnit.MINUTES)
                }
            },
            khutbah = rule?.khutbah?.takeIf { times.isFriday },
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
        const val IQAMA = "iqama.json"
        const val TICK_MILLIS = 1_000L
        const val SECONDS_PER_MINUTE = 60L
        const val NANOS_PER_SECOND = 1_000_000_000L
    }
}
