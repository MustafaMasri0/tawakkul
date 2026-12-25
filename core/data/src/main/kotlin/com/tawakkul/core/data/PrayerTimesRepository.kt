package com.tawakkul.core.data

import com.tawakkul.core.model.Prayer
import com.tawakkul.core.prayertimes.DayTimes
import com.tawakkul.core.prayertimes.NextPrayer
import com.tawakkul.core.prayertimes.Place
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow

interface PrayerTimesRepository {
    val prayerTimes: Flow<PrayerTimes>
}

sealed interface PrayerTimes {
    data object NoPlace : PrayerTimes

    data class Ready(
        val place: Place,
        val now: LocalDateTime,
        val today: DayTimes,
        val next: NextPrayer,
        val countdown: Duration,
        val iqama: Map<Prayer, Instant>?,
        val khutbah: LocalTime?,
        val hijriDate: LocalDate = now.toLocalDate(),
    ) : PrayerTimes {
        val zone: ZoneId get() = place.zone

        val isFriday: Boolean get() = today.date.dayOfWeek == DayOfWeek.FRIDAY
    }
}
