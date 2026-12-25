package com.tawakkul.core.alarms

import com.tawakkul.core.model.AlertSettings
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.PrayerSound
import com.tawakkul.core.prayertimes.Timetable
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

internal fun nextAlarms(settings: AlertSettings, timetable: Timetable, zone: ZoneId, now: Instant): List<PrayerAlarm> {
    if (!settings.isOn) return emptyList()
    val today = now.atZone(zone).toLocalDate()
    return (-1..DAYS_AHEAD)
        .flatMap { alarmsOn(today.plusDays(it.toLong()), settings, timetable) }
        .filter { it.at > now }
        .distinctBy { it.kind to it.prayer }
}

private fun alarmsOn(date: LocalDate, settings: AlertSettings, timetable: Timetable): List<PrayerAlarm> {
    val day = timetable.day(date)
    val iqama = timetable.iqama(day).orEmpty()
    return Prayer.entries.flatMap { prayer ->
        val alerts = settings.alerts(prayer)
        val adhan = day.adhan.getValue(prayer)
        val isJumuah = prayer == Prayer.Dhuhr && date.dayOfWeek == DayOfWeek.FRIDAY
        listOfNotNull(
            alerts.reminderMinutes?.let {
                PrayerAlarm(AlarmKind.Reminder, prayer, isJumuah, adhan.minus(it.toLong(), ChronoUnit.MINUTES), adhan)
            },
            PrayerAlarm(AlarmKind.Adhan, prayer, isJumuah, adhan, adhan).takeIf { alerts.sound != PrayerSound.Off },
            iqama[prayer]?.takeIf { alerts.iqamaReminder }?.let {
                PrayerAlarm(AlarmKind.Iqama, prayer, isJumuah, it, it)
            },
        )
    }
}

private const val DAYS_AHEAD = 3
