package com.tawakkul.core.prayertimes

import com.tawakkul.core.model.Prayer
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

class Timetable(val place: Place, val settings: PrayerSettings, private val published: IqamaTimes) {
    val calculation: Calculation = settings.calculationIn(place.city.country)

    private val calendar = PrayerCalendar(place, calculation)

    fun day(date: LocalDate): DayTimes = calendar.day(date)

    fun at(now: Instant): ShownTimes = calendar.at(now)

    fun publishedIqama(date: LocalDate): Map<Prayer, Int> =
        published.ruleFor(place.city.country, date)?.minutes.orEmpty()

    fun publishedKhutbah(date: LocalDate): LocalTime? = published.ruleFor(place.city.country, date)?.khutbah

    fun iqama(day: DayTimes): Map<Prayer, Instant>? {
        val prayers = if (day.date.dayOfWeek == DayOfWeek.FRIDAY) Prayer.entries - Prayer.Dhuhr else Prayer.entries
        val fajrDate = day.adhan.getValue(Prayer.Fajr).atZone(place.zone).toLocalDate()
        return prayers.mapNotNull { prayer ->
            val date = if (prayer == Prayer.Fajr) fajrDate else day.date
            val minutes = settings.mosqueIqama[prayer] ?: publishedIqama(date)[prayer]
            minutes?.let { prayer to day.adhan.getValue(prayer).plus(it.toLong(), ChronoUnit.MINUTES) }
        }.toMap().ifEmpty { null }
    }

    fun khutbah(date: LocalDate): LocalTime? =
        if (date.dayOfWeek == DayOfWeek.FRIDAY) settings.mosqueKhutbah ?: publishedKhutbah(date) else null

    fun standsAt(day: DayTimes, prayer: Prayer): Instant {
        val adhan = day.adhan.getValue(prayer)
        val khutbah = if (prayer == Prayer.Dhuhr) khutbah(day.date)?.atDate(day.date)?.atZone(place.zone) else null
        return khutbah?.toInstant()?.plus(Khutbah)?.coerceAtLeast(adhan)
            ?: iqama(day)?.get(prayer)
            ?: (adhan + UsualIqama)
    }

    private companion object {
        val Khutbah: Duration = Duration.ofMinutes(30)
        val UsualIqama: Duration = Duration.ofMinutes(20)
    }
}
