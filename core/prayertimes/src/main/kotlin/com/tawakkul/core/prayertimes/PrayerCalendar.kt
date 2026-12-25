package com.tawakkul.core.prayertimes

import com.tawakkul.core.model.Prayer
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class NextPrayer(val prayer: Prayer, val time: Instant, val date: LocalDate) {
    val isJumuah: Boolean get() = prayer == Prayer.Dhuhr && date.dayOfWeek == DayOfWeek.FRIDAY
}

data class ShownTimes(val today: DayTimes, val next: NextPrayer)

class PrayerCalendar(private val place: Place, private val calculation: Calculation) {
    private val days = mutableMapOf<LocalDate, DayTimes>()

    fun day(date: LocalDate): DayTimes = days.getOrPut(date) {
        val today = solarDay(date)
        val tomorrow = solarDay(date.plusDays(1))
        val night = Duration.between(today.sunset, tomorrow.fajr)
        DayTimes(
            date = date,
            adhan = mapOf(
                Prayer.Fajr to today.fajr,
                Prayer.Dhuhr to today.dhuhr,
                Prayer.Asr to today.asr,
                Prayer.Maghrib to today.maghrib,
                Prayer.Isha to today.isha,
            ),
            sunrise = today.sunrise,
            imsak = today.fajr - ImsakBeforeFajr,
            duha = today.sunrise + DuhaAfterSunrise,
            midnight = (today.sunset + night.dividedBy(2)).truncatedTo(ChronoUnit.MINUTES),
            lastThird = (tomorrow.fajr - night.dividedBy(THIRDS)).truncatedTo(ChronoUnit.MINUTES),
        )
    }

    fun at(now: Instant): ShownTimes {
        val date = now.atZone(place.zone).toLocalDate()
        val yesterday = day(date.minusDays(1))
        val today = day(date)
        val tomorrow = day(date.plusDays(1))
        val shown = if (now < yesterday.adhan.getValue(Prayer.Isha)) yesterday else today
        val night = if (now < today.adhan.getValue(Prayer.Fajr)) yesterday else today
        val next = listOf(yesterday, today, tomorrow).firstNotNullOf { day ->
            day.adhan.entries.firstOrNull { it.value > now }?.let { NextPrayer(it.key, it.value, day.date) }
        }
        val fajr = day(maxOf(shown.date, next.date))
        return ShownTimes(
            today = shown.copy(
                adhan = shown.adhan + (Prayer.Fajr to fajr.adhan.getValue(Prayer.Fajr)),
                imsak = fajr.imsak,
                midnight = night.midnight,
                lastThird = night.lastThird,
            ),
            next = next,
        ).also { days.keys.retainAll(setOf(yesterday.date, date, tomorrow.date)) }
    }

    private fun solarDay(date: LocalDate) = solarDay(date, place.coordinates, place.zone, calculation)

    private companion object {
        const val THIRDS = 3L
        val ImsakBeforeFajr: Duration = Duration.ofMinutes(10)
        val DuhaAfterSunrise: Duration = Duration.ofMinutes(15)
    }
}
