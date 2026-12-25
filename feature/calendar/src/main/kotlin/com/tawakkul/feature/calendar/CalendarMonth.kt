package com.tawakkul.feature.calendar

import android.icu.util.Calendar
import android.icu.util.TimeZone
import android.icu.util.ULocale
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset

enum class CalendarSystem { Gregorian, Hijri }

data class CalendarMonth(val first: LocalDate, val last: LocalDate, val hijriDays: Int) {
    val days: List<CalendarDay>
        get() = generateSequence(first) { it.plusDays(1) }
            .takeWhile { it <= last }
            .map { CalendarDay(it, HijriDay.of(it.plusDays(hijriDays.toLong())).day) }
            .toList()

    companion object {
        fun around(date: LocalDate, system: CalendarSystem, hijriDays: Int): CalendarMonth {
            val hijri = HijriDay.of(date.plusDays(hijriDays.toLong()))
            val first = when (system) {
                CalendarSystem.Gregorian -> date.withDayOfMonth(1)
                CalendarSystem.Hijri -> date.minusDays(hijri.day - 1L)
            }
            val last = when (system) {
                CalendarSystem.Gregorian -> first.plusMonths(1).minusDays(1)
                CalendarSystem.Hijri -> first.plusDays(hijri.monthLength - 1L)
            }
            return CalendarMonth(first, last, hijriDays)
        }
    }
}

data class CalendarDay(val date: LocalDate, val hijriDay: Int)

private class HijriDay(val day: Int, val monthLength: Int) {
    companion object {
        private val UmmAlQura = ULocale("@calendar=islamic-umalqura")

        fun of(date: LocalDate): HijriDay {
            val calendar = Calendar.getInstance(TimeZone.GMT_ZONE, UmmAlQura)
            calendar.timeInMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            return HijriDay(calendar.get(Calendar.DAY_OF_MONTH), calendar.getActualMaximum(Calendar.DAY_OF_MONTH))
        }
    }
}

internal val LocalDate.placeInWeek: Int
    get() = (dayOfWeek.value - FirstDayOfWeek.value).mod(DayOfWeek.entries.size)

internal val FirstDayOfWeek = DayOfWeek.SATURDAY
