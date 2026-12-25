package com.tawakkul.core.prayertimes

import com.tawakkul.core.model.Prayer
import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerCalendarTest {
    private val amman = calendar("JO", "Asia/Amman", 31.96, 35.95)

    @Test
    fun marksTheNextPrayerThroughTheDay() {
        val expected = listOf(
            "2026-12-23T03:00" to Prayer.Fajr,
            "2026-12-23T08:00" to Prayer.Dhuhr,
            "2026-12-23T12:40" to Prayer.Asr,
            "2026-12-23T16:00" to Prayer.Maghrib,
            "2026-12-23T18:00" to Prayer.Isha,
        )

        expected.forEach { (time, prayer) -> assertEquals(time, prayer, amman.at(amman(time)).next.prayer) }
    }

    @Test
    fun aPrayerStopsBeingNextWhenItsTimeComes() {
        val maghrib = amman.day(LocalDate.parse("2026-12-23")).adhan.getValue(Prayer.Maghrib)

        assertEquals(Prayer.Maghrib, amman.at(maghrib.minusSeconds(1)).next.prayer)
        assertEquals(Prayer.Isha, amman.at(maghrib).next.prayer)
    }

    @Test
    fun afterIshaTheListShowsTomorrowsFajr() {
        val shown = amman.at(amman("2026-12-23T22:00"))
        val tomorrow = amman.day(LocalDate.parse("2026-12-24"))

        assertEquals(LocalDate.parse("2026-12-24"), shown.next.date)
        assertEquals(LocalDate.parse("2026-12-23"), shown.today.date)
        assertEquals(tomorrow.adhan[Prayer.Fajr], shown.today.adhan[Prayer.Fajr])
        assertEquals(tomorrow.imsak, shown.today.imsak)
    }

    @Test
    fun midnightAndTheLastThirdBelongToTheNightInProgress() {
        val evening = amman.at(amman("2026-12-23T22:00")).today
        val night = amman.at(amman("2026-12-24T01:00")).today
        val morning = amman.at(amman("2026-12-24T07:00")).today

        assertEquals(evening.lastThird, night.lastThird)
        assertEquals(evening.midnight, night.midnight)
        assertTrue(morning.lastThird > night.lastThird)
    }

    @Test
    fun anIshaAfterMidnightStillBelongsToTheDayBefore() {
        val oslo = calendar("NO", "Europe/Oslo", 63.43, 10.40)
        val shown = oslo.at(LocalDateTime.parse("2026-06-21T00:05").atZone(ZoneId.of("Europe/Oslo")).toInstant())

        assertEquals(Prayer.Isha, shown.next.prayer)
        assertEquals(LocalDate.parse("2026-06-20"), shown.today.date)
    }

    @Test
    fun jumuahIsFridaysDhuhr() {
        assertTrue(amman.at(amman("2026-12-25T08:00")).next.isJumuah)
        assertFalse(amman.at(amman("2026-12-25T13:00")).next.isJumuah)
        assertFalse(amman.at(amman("2026-12-26T08:00")).next.isJumuah)
    }

    @Test
    fun everyKindOfPlaceGetsItsPrayersInOrderAllYear() {
        val places = File("../data/src/main/assets/cities.tsv").readLines().map { it.split('\t') }
            .groupBy { it[2] to it[5].toDouble().toInt() }
            .map { (_, cities) -> cities.first() }
        val dates = listOf("2026-03-20", "2026-06-21", "2026-08-01", "2026-12-21").map(LocalDate::parse)

        places.forEach { fields ->
            val name = fields[0]
            val zone = fields[4]
            val calendar = calendar(fields[2], zone, fields[5].toDouble(), fields[6].toDouble())
            dates.forEach { date ->
                val day = calendar.day(date)
                val times = with(day) { listOf(imsak, adhan[Prayer.Fajr], sunrise) } +
                    listOf(Prayer.Dhuhr, Prayer.Asr, Prayer.Maghrib, Prayer.Isha).map(day.adhan::getValue)
                val ordered = times.zipWithNext { a, b -> checkNotNull(a) < checkNotNull(b) }.all { it }
                val dhuhr = day.adhan.getValue(Prayer.Dhuhr).atZone(ZoneId.of(zone))
                assertTrue("$name $date $times", ordered)
                assertEquals("$name", date, dhuhr.toLocalDate())
                assertTrue("$name $times", Duration.between(times[1], times.last()) < Duration.ofHours(24))
            }
        }
    }

    private fun amman(time: String): Instant = LocalDateTime.parse(time).atZone(ZoneId.of("Asia/Amman")).toInstant()

    private fun calendar(country: String, zone: String, latitude: Double, longitude: Double): PrayerCalendar {
        val coordinates = Coordinates(latitude, longitude)
        val city = City("", "", country, "", ZoneId.of(zone), coordinates)
        return PrayerCalendar(Place(city, coordinates, chosenByHand = true), Calculation.forCountry(country))
    }
}
