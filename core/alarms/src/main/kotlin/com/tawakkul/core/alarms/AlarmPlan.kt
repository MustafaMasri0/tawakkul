package com.tawakkul.core.alarms

import com.tawakkul.core.model.AdhkarSettings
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

internal fun planAlarms(
    alerts: AlertSettings,
    adhkar: AdhkarSettings,
    timetable: Timetable?,
    phoneZone: ZoneId,
    now: Instant,
): AlarmPlan {
    val today = now.atZone(timetable?.place?.zone ?: phoneZone).toLocalDate()
    val dates = (-1L..DAYS_AHEAD).map(today::plusDays)
    val prayers = timetable?.takeIf { alerts.isOn }?.let { times -> dates.flatMap { alarmsOn(it, alerts, times) } }
    val (coming, past) = (prayers.orEmpty() + adhkarAlarms(adhkar, timetable, phoneZone, dates))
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

private const val DAYS_AHEAD = 3L
