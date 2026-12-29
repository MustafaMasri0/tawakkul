package com.tawakkul.core.alarms

import com.tawakkul.core.model.AdhkarReminder
import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.prayertimes.DayTimes
import com.tawakkul.core.prayertimes.Timetable
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal fun adhkarAlarms(
    settings: AdhkarSettings,
    timetable: Timetable?,
    phoneZone: ZoneId,
    dates: List<LocalDate>,
): List<PrayerAlarm> {
    val adhans = timetable?.let { times ->
        (listOf(dates.first().minusDays(1)) + dates + dates.last().plusDays(1))
            .flatMap { times.day(it).adhan.values }
            .sorted()
    }.orEmpty()
    return dates.flatMap { date ->
        val prayerTied = timetable?.let { it.afterPrayers(date, settings, adhans) + it.nudge(date, settings, adhans) }
        prayerTied.orEmpty() + sleep(date, settings, phoneZone, adhans)
    }.merged()
}

private fun Timetable.afterPrayers(date: LocalDate, settings: AdhkarSettings, adhans: List<Instant>) =
    Prayer.entries.mapNotNull { prayer ->
        val day = day(date)
        val adhan = day.adhan.getValue(prayer)
        val next = adhans.first { it > adhan }
        (standsAt(day, prayer) + AfterItStands).clearOf(adhans, adhan..next)
            ?.let { PrayerAlarm(AlarmKind.Adhkar, prayer, date, it, adhan, setOf(AdhkarReminder.after(prayer))) }
            ?.takeIf { settings.reminders.containsAll(it.reminders) }
    }

private fun Timetable.nudge(date: LocalDate, settings: AdhkarSettings, adhans: List<Instant>): List<PrayerAlarm> {
    if (AdhkarReminder.EveningUnfinished !in settings.reminders) return emptyList()
    val day: DayTimes = day(date)
    val maghrib = day.adhan.getValue(Prayer.Maghrib)
    val at = (maghrib - BeforeMaghrib).clearOf(adhans, day.adhan.getValue(Prayer.Asr)..maghrib)
    return listOfNotNull(
        at?.let {
            PrayerAlarm(
                kind = AlarmKind.EveningUnfinished,
                prayer = Prayer.Maghrib,
                date = date,
                at = it,
                prayerTime = maghrib,
                reminders = setOf(AdhkarReminder.EveningUnfinished),
            )
        },
    )
}

private fun sleep(date: LocalDate, settings: AdhkarSettings, zone: ZoneId, adhans: List<Instant>): List<PrayerAlarm> {
    if (AdhkarReminder.Sleep !in settings.reminders) return emptyList()
    val chosen = date.atTime(settings.sleepTime).atZone(zone).toInstant()
    val at = chosen.clearOf(adhans, chosen - Alone..chosen + Alone + Alone) ?: chosen
    return listOf(PrayerAlarm(AlarmKind.Sleep, Prayer.Isha, date, at, at, setOf(AdhkarReminder.Sleep)))
}

private fun Instant.clearOf(adhans: List<Instant>, window: ClosedRange<Instant>): Instant? {
    val moved = adhans.filter { isTooCloseTo(it) }.flatMap { listOf(it - Alone, it + Alone) }
    return moved.ifEmpty { listOf(this) }
        .filter { time -> time in window && adhans.none(time::isTooCloseTo) }
        .minByOrNull { Duration.between(this, it).abs() }
}

private fun Instant.isTooCloseTo(adhan: Instant) = Duration.between(adhan, this).abs() < Alone

private fun List<PrayerAlarm>.merged(): List<PrayerAlarm> = sortedBy(PrayerAlarm::at).fold(emptyList()) { kept, next ->
    val previous = kept.lastOrNull()
    if (previous != null && next.at <= previous.at + Together) {
        val main = if (previous.kind == AlarmKind.Adhkar) previous else next
        kept.dropLast(1) + main.copy(at = next.at, reminders = previous.reminders + next.reminders)
    } else {
        kept + next
    }
}

private val AfterItStands: Duration = Duration.ofMinutes(10)
private val BeforeMaghrib: Duration = Duration.ofMinutes(30)
private val Alone: Duration = Duration.ofMinutes(10)
private val Together: Duration = Duration.ofMinutes(15)
