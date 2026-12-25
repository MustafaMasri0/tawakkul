package com.tawakkul.widgets

import com.tawakkul.core.model.Prayer
import com.tawakkul.core.prayertimes.City
import com.tawakkul.core.prayertimes.IqamaTimes
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.prayertimes.PrayerSettings
import com.tawakkul.core.prayertimes.Timetable
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime

internal fun City.timetable(iqama: Boolean = false, khutbah: LocalTime? = null, hijriDays: Int = 0) = Timetable(
    place = Place(this, coordinates, chosenByHand = true),
    settings = PrayerSettings(
        mosqueIqama = if (iqama) MosqueMinutes else emptyMap(),
        mosqueKhutbah = khutbah,
        hijriDays = hijriDays,
    ),
    published = IqamaTimes.None,
)

internal fun City.at(time: String): Instant = LocalDateTime.parse(time).atZone(zone).toInstant()

private val MosqueMinutes = Prayer.entries.zip(listOf(25, 15, 15, 5, 15)).toMap()
