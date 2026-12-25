package com.tawakkul.feature.hub

import com.tawakkul.core.data.PrayerTimes
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.Revelation
import com.tawakkul.core.model.Surah
import com.tawakkul.core.prayertimes.Calculation
import com.tawakkul.core.prayertimes.City
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.prayertimes.PrayerCalendar
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime

internal object HubFixtures {
    val reading = ReadingPlace(
        surah = Surah(2, "البقرة", "Al-Baqarah", "The Cow", 286, Revelation.Medinan, 2),
        ayah = 255,
        page = 42,
    )

    fun times(city: City, time: String, iqama: Boolean = false, khutbah: LocalTime? = null): PrayerTimes.Ready {
        val now = LocalDateTime.parse(time)
        val place = Place(city, city.coordinates, chosenByHand = true)
        val instant = now.atZone(city.zone).toInstant()
        val shown = PrayerCalendar(place, Calculation.forCountry(city.country)).at(instant)
        val times = PrayerTimes.Ready(
            place = place,
            now = now,
            today = shown.today,
            next = shown.next,
            countdown = Duration.between(instant, shown.next.time),
            iqama = null,
            khutbah = khutbah,
        )
        if (!iqama) return times
        val prayers = if (times.isFriday) Prayer.entries - Prayer.Dhuhr else Prayer.entries
        return times.copy(
            iqama = prayers.associateWith {
                times.today.adhan.getValue(it) + Duration.ofMinutes(SaudiMinutes.getValue(it))
            },
        )
    }

    private val SaudiMinutes = Prayer.entries.zip(listOf(25L, 20L, 20L, 10L, 20L)).toMap()
}
