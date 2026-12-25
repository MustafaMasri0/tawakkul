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
        val fajr = today.fajr.adjusted(Prayer.Fajr)
        val nextFajr = solarDay(date.plusDays(1)).fajr.adjusted(Prayer.Fajr)
        val night = Duration.between(today.sunset, nextFajr)
        DayTimes(
            date = date,
            adhan = mapOf(
                Prayer.Fajr to fajr,
                Prayer.Dhuhr to today.dhuhr.adjusted(Prayer.Dhuhr),
                Prayer.Asr to today.asr.adjusted(Prayer.Asr),
                Prayer.Maghrib to today.maghrib.adjusted(Prayer.Maghrib),
                Prayer.Isha to minOf(today.isha.adjusted(Prayer.Isha), nextFajr),
            ),
            sunrise = today.sunrise,
            imsak = fajr - ImsakBeforeFajr,
            duha = today.sunrise + DuhaAfterSunrise,
            midnight = (today.sunset + night.dividedBy(2)).truncatedTo(ChronoUnit.MINUTES),
            lastThird = (nextFajr - night.dividedBy(THIRDS)).truncatedTo(ChronoUnit.MINUTES),
        )
    }

    fun at(now: Instant): ShownTimes {
        val date = now.atZone(place.zone).toLocalDate()
        val yesterday = day(date.minusDays(1))
        val today = day(date)
        val tomorrow = day(date.plusDays(1))
        val shown = if (now < yesterday.adhan.getValue(Prayer.Isha)) yesterday else today
        val night = if (now < today.adhan.getValue(Prayer.Fajr)) yesterday else today
        val next = listOf(yesterday, today, tomorrow)
            .flatMap { day -> day.adhan.map { NextPrayer(it.key, it.value, day.date) } }
            .filter { it.time > now }
            .minWith(compareBy(NextPrayer::time, NextPrayer::prayer))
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

    private fun Instant.adjusted(prayer: Prayer): Instant =
        plus((calculation.minutes[prayer] ?: 0).toLong(), ChronoUnit.MINUTES)

    private fun solarDay(date: LocalDate) = solarDay(date, place.coordinates, place.zone, calculation)

    private companion object {
        const val THIRDS = 3L
        val ImsakBeforeFajr: Duration = Duration.ofMinutes(10)
        val DuhaAfterSunrise: Duration = Duration.ofMinutes(15)
    }
}
