package com.tawakkul.core.alarms

import com.tawakkul.core.model.AlertSettings
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.PrayerSound
import com.tawakkul.core.prayertimes.Timetable
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

internal data class AlarmPlan(val next: List<PrayerAlarm> = emptyList(), val due: List<PrayerAlarm> = emptyList())

internal fun planAlarms(settings: AlertSettings, timetable: Timetable, zone: ZoneId, now: Instant): AlarmPlan {
    if (!settings.isOn) return AlarmPlan()
    val today = now.atZone(zone).toLocalDate()
    val (coming, past) = (-1..DAYS_AHEAD)
        .flatMap { alarmsOn(today.plusDays(it.toLong()), settings, timetable) }
        .partition { it.at > now }
    return AlarmPlan(
        next = coming.distinctBy { it.kind to it.prayer },
        due = past.filter { it.at >= now - LatestNotification },
    )
}

private fun alarmsOn(date: LocalDate, settings: AlertSettings, timetable: Timetable): List<PrayerAlarm> {
    val day = timetable.day(date)
    val iqama = timetable.iqama(day).orEmpty()
    return Prayer.entries.flatMap { prayer ->
        val alerts = settings.alerts(prayer)
        val adhan = day.adhan.getValue(prayer)
        listOfNotNull(
            alerts.reminderMinutes?.let {
                PrayerAlarm(AlarmKind.Reminder, prayer, date, adhan.minus(it.toLong(), ChronoUnit.MINUTES), adhan)
            },
            PrayerAlarm(AlarmKind.Adhan, prayer, date, adhan, adhan).takeIf { alerts.sound != PrayerSound.Off },
            iqama[prayer]?.takeIf { alerts.iqamaReminder }?.let {
                PrayerAlarm(AlarmKind.Iqama, prayer, date, it, it)
            },
        )
    }
}

internal val LatestNotification: Duration = Duration.ofMinutes(30)

private const val DAYS_AHEAD = 3
