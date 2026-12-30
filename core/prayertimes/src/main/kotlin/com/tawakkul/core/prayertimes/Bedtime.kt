package com.tawakkul.core.prayertimes

import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.Prayer
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

internal class Bedtime(
    private val timetable: Timetable?,
    private val zone: ZoneId,
    private val sleepReminder: LocalTime?,
) {
    private val cityZone: ZoneId get() = timetable?.place?.zone ?: zone

    fun round(now: Instant): AdhkarRound {
        val openings = daysAround(now).map { day ->
            val usual = timetable?.run { day(day).adhan.getValue(Prayer.Maghrib) }
                ?: day.atTime(LocalTime.NOON).atZone(zone).toInstant()
            val reminded = sleepReminder?.takeIf { it >= LocalTime.NOON }
                ?.let { day.atTime(it).atZone(zone).toInstant() - BeforeTheReminder }
            minOf(usual, reminded ?: usual)
        }
        return AdhkarRound(openings.last { it <= now }, openings.first { it > now })
    }

    fun reminding(offers: List<AdhkarSet>, now: Instant): List<AdhkarSet> {
        if (!isRemindedOfSleep(now)) return offers
        val afterPrayer = offers.filter { it == AdhkarSet.AfterPrayer }
        return (afterPrayer + AdhkarSet.Sleep + offers).distinct()
    }

    fun on(isha: NextPrayer): Instant {
        val usual = maxOf(isha.time + AfterIsha, isha.date.atTime(Usual).atZone(cityZone).toInstant())
        return minOf(usual, reminded(isha) ?: usual)
    }

    fun daysAround(now: Instant): List<LocalDate> {
        val today = now.atZone(cityZone).toLocalDate()
        return (-DAYS_AROUND..DAYS_AROUND).map(today::plusDays)
    }

    private fun isRemindedOfSleep(now: Instant): Boolean {
        val time = sleepReminder ?: return false
        val adhans = timetable?.adhans(now).orEmpty()
        return daysAround(now).any { day ->
            val chosen = day.atTime(time).atZone(zone).toInstant()
            val start = adhans.firstOrNull { it.time >= chosen && it.time < chosen + ClearOfAnAdhan }
                ?.let { it.time - ClearOfAnAdhan } ?: chosen
            val fajr = adhans.firstOrNull { it.prayer == Prayer.Fajr && it.time > chosen }?.time
            now >= start && now < minOf(chosen + AfterTheReminder, fajr ?: Instant.MAX)
        }
    }

    private fun reminded(adhan: NextPrayer): Instant? = sleepReminder
        ?.let { adhan.date.atTime(it).atZone(zone).toInstant() }
        ?.takeIf { timetable == null || it >= timetable.day(adhan.date).adhan.getValue(Prayer.Maghrib) }

    private companion object {
        val Usual: LocalTime = LocalTime.of(21, 0)
        val AfterIsha: Duration = Duration.ofHours(1)
        val BeforeTheReminder: Duration = Duration.ofHours(1)
        val AfterTheReminder: Duration = Duration.ofHours(6)
        val ClearOfAnAdhan: Duration = Duration.ofMinutes(10)
    }
}
