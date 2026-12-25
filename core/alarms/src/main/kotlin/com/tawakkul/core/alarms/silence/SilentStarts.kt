package com.tawakkul.core.alarms.silence

import com.tawakkul.core.model.AlertSettings
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.SilentMode
import com.tawakkul.core.prayertimes.Timetable
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

internal val SilentMode.length: Duration get() = Duration.ofMinutes(minutes.toLong())

internal data class SilentStart(val prayer: Prayer, val at: Instant)

internal fun Timetable.silentStarts(now: Instant, settings: AlertSettings): List<SilentStart> {
    val today = now.atZone(place.zone).toLocalDate()
    return (-1L..2L).flatMap { startsOn(today.plusDays(it), settings) }.sortedBy { it.at }
}

private fun Timetable.startsOn(date: LocalDate, settings: AlertSettings): List<SilentStart> {
    val day = day(date)
    val iqama = iqama(day).orEmpty()
    val khutbah = khutbah(date)?.atDate(date)?.atZone(place.zone)?.toInstant()
    return Prayer.entries.map { prayer ->
        val congregation = iqama[prayer]
        val adhan = day.adhan.getValue(prayer)
        val start = when {
            congregation != null && settings.alerts(prayer).iqamaReminder -> congregation + AlertSound
            congregation != null -> congregation
            prayer == Prayer.Dhuhr && khutbah != null -> khutbah
            else -> adhan + AdhanLength
        }
        SilentStart(prayer, at = maxOf(start, adhan + AlertSound))
    }
}

private val AdhanLength: Duration = Duration.ofMinutes(5)
private val AlertSound: Duration = Duration.ofSeconds(15)
