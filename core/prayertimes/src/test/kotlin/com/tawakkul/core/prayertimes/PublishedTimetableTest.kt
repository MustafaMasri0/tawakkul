package com.tawakkul.core.prayertimes

import com.tawakkul.core.model.Prayer
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PublishedTimetableTest {
    @Test
    fun makkahFollowsUmmAlQuraWithALaterIshaInRamadan() {
        makkah.publishes("2027-02-08", fajr = "05:38", maghrib = "18:15", isha = "20:15")
        makkah.publishes("2027-03-08", fajr = "05:20", maghrib = "18:28")
        riyadh.publishes("2027-02-08", fajr = "05:12", maghrib = "17:43", isha = "19:43")
        riyadh.publishes("2027-03-08", fajr = "04:52", maghrib = "17:59")
        assertEquals(Duration.ofMinutes(90), makkah.maghribToIsha("2027-02-07"))
        assertEquals(Duration.ofMinutes(120), makkah.maghribToIsha("2027-02-08"))
    }

    @Test
    fun dohaFollowsQatar() {
        doha.publishes("2026-02-18", "04:49", "06:07", "11:49", "15:05", "17:32", "19:02", tolerance = 1)
        doha.publishes("2026-03-19", "04:22", null, "11:43", "15:09", "17:47", "19:17", tolerance = 0)
        doha.publishes("2026-12-25", "04:54", "06:17", "11:35", "14:32", "16:53", "18:23", tolerance = 0)
    }

    @Test
    fun dubaiFollowsTheGulfMethod() {
        dubai.publishes("2026-02-18", "05:34", "06:48", "12:36", "15:50", "18:18", "19:32")
        dubai.publishes("2026-03-19", "05:07", "06:20", "12:29", "15:54", "18:33", "19:47")
    }

    @Test
    fun kuwaitFollowsItsMinistry() {
        kuwait.publishes("2027-02-08", fajr = "05:12", maghrib = "17:32")
        kuwait.publishes("2027-03-08", fajr = "04:48", maghrib = "17:52")
    }

    @Test
    fun cairoFollowsTheEgyptianAuthority() {
        cairo.publishes("2026-02-26", fajr = "04:58", maghrib = "17:52", isha = "19:09")
        cairo.publishes("2026-11-29", "05:00", null, "11:43", "14:35", "16:55", "18:17")
    }

    @Test
    fun karachiPraysAsrTheHanafiWay() {
        karachi.publishes("2026-12-01", "05:38", "06:58", "12:21", "16:08", "17:44", "19:03")
        karachi.publishes("2026-12-25", "05:52", "07:12", "12:32", "16:15", "17:51", "19:12")
    }

    @Test
    fun singaporeFollowsMuis() {
        singapore.publishes("2026-03-01", "05:57", "07:15", "13:18", "16:31", "19:21", "20:29")
    }

    @Test
    fun istanbulFollowsDiyanet() {
        istanbul.publishes("2026-12-25", "06:48", "08:20", "13:09", "15:27", "17:48", "19:14")
        istanbul.publishes("2027-01-09", "06:51", "08:22", "13:16", "15:39", "18:00", "19:26")
    }

    @Test
    fun iranAddsAMaghribAngle() {
        tehran.publishes("2026-12-25", fajr = "05:42", sunrise = "07:12", dhuhr = "12:04", maghrib = "17:17")
        assertEquals(LocalTime.of(23, 19), tehran.day("2026-12-25").midnight.atZone(tehran.zone).toLocalTime())
    }

    @Test
    fun parisUsesTwelveDegrees() {
        paris.publishes("2026-12-01", "07:07", "08:22", "12:40", "14:38", "16:56", "18:12")
        paris.publishes("2026-12-25", "07:25", "08:43", "12:51", "14:42", "16:58", "18:16")
    }

    @Test
    fun londonFollowsTheMoonsightingCommitteeInItsShortNights() {
        london.publishes("2026-06-01", "02:52", "04:46", "13:04", "17:18", "21:11", "22:27", tolerance = 6)
        london.publishes("2026-06-15", "02:39", "04:40", "13:06", "17:24", "21:23", "22:44", tolerance = 6)
        london.publishes("2026-06-30", "02:47", "04:44", "13:09", "17:27", "21:24", "22:37", tolerance = 6)
    }

    @Test
    fun muslimWorldLeagueMatchesItsPublishedTimes() {
        val method = CalculationMethod.MuslimWorldLeague
        london.publishes("2026-12-01", "05:42", "07:43", "11:50", "13:38", "15:56", "17:51", method)
        london.publishes("2026-12-25", "06:01", "08:05", "12:00", "13:39", "15:55", "17:53", method)
        kuwait.publishes("2026-02-01", "05:16", "06:38", "12:01", "15:03", "17:25", "18:42", method)
    }

    @Test
    fun moscowUsesRussianAngles() {
        moscow.publishes("2026-12-01", asr = "13:46", isha = "17:57")
        moscow.publishes("2026-12-25", asr = "13:48", isha = "17:59")
    }

    @Test
    fun chicagoFollowsDaylightSaving() {
        chicago.publishes("2026-03-07", null, "06:16", "12:03", null, "17:50", "19:07")
        chicago.publishes("2026-03-08", null, "07:15", "13:03", null, "18:51", "20:08")
        chicago.publishes("2026-10-31", null, "07:23", "12:36", null, "17:48", "19:05")
        chicago.publishes("2026-11-01", null, "06:24", "11:36", null, "16:46", "18:04")
    }

    @Test
    fun jafariSitsBetweenSunsetAndTheTehranMethod() {
        fun times(method: CalculationMethod) = tehran.day("2026-12-25", Calculation(method)).adhan
        val jafari = times(CalculationMethod.Jafari)
        val iranian = times(CalculationMethod.Tehran)
        val sunset = times(CalculationMethod.MuslimWorldLeague).getValue(Prayer.Maghrib)

        assertTrue(jafari.getValue(Prayer.Maghrib) > sunset.plusSeconds(600))
        assertTrue(jafari.getValue(Prayer.Maghrib) < iranian.getValue(Prayer.Maghrib))
        assertTrue(jafari.getValue(Prayer.Fajr) > iranian.getValue(Prayer.Fajr))
        assertEquals(iranian[Prayer.Isha], jafari[Prayer.Isha])
    }

    private class Town(val place: Place) {
        val zone: ZoneId get() = place.zone

        fun day(date: String, calculation: Calculation = Calculation.forCountry(place.city.country)) =
            PrayerCalendar(place, calculation).day(LocalDate.parse(date))

        fun maghribToIsha(date: String): Duration = day(date).adhan.let {
            Duration.between(it.getValue(Prayer.Maghrib), it.getValue(Prayer.Isha))
        }

        fun publishes(
            date: String,
            fajr: String? = null,
            sunrise: String? = null,
            dhuhr: String? = null,
            asr: String? = null,
            maghrib: String? = null,
            isha: String? = null,
            method: CalculationMethod = Calculation.forCountry(place.city.country).method,
            tolerance: Int = 2,
        ) {
            val day = day(date, Calculation.forCountry(place.city.country).copy(method = method))
            val published = listOf(fajr, sunrise, dhuhr, asr, maghrib, isha)
            val prayers = Prayer.entries.map(day.adhan::getValue)
            val calculated = listOf(prayers.first(), day.sunrise) + prayers.drop(1)
            val differences = published.zip(calculated).map { (expected, actual) ->
                expected?.let { minutesBetween(LocalTime.parse(it), actual) }
            }
            assertTrue(
                "${place.city.nameEnglish} on $date is off by $differences minutes",
                differences.all { it == null || abs(it) <= tolerance },
            )
        }

        private fun minutesBetween(expected: LocalTime, actual: Instant) =
            Duration.between(expected, actual.atZone(zone).toLocalTime()).toMinutes().toInt()
    }

    private companion object {
        fun town(name: String, country: String, zone: String, latitude: Double, longitude: Double): Town {
            val coordinates = Coordinates(latitude, longitude)
            return Town(Place(City(name, name, country, "", ZoneId.of(zone), coordinates), coordinates, true))
        }

        val makkah = town("Makkah", "SA", "Asia/Riyadh", 21.43, 39.83)
        val riyadh = town("Riyadh", "SA", "Asia/Riyadh", 24.69, 46.72)
        val doha = town("Doha", "QA", "Asia/Qatar", 25.29, 51.53)
        val dubai = town("Dubai", "AE", "Asia/Dubai", 25.08, 55.31)
        val kuwait = town("Kuwait City", "KW", "Asia/Kuwait", 29.37, 47.98)
        val cairo = town("Cairo", "EG", "Africa/Cairo", 30.06, 31.25)
        val karachi = town("Karachi", "PK", "Asia/Karachi", 24.86, 67.01)
        val singapore = town("Singapore", "SG", "Asia/Singapore", 1.29, 103.85)
        val istanbul = town("Istanbul", "TR", "Europe/Istanbul", 41.01, 29.12)
        val tehran = town("Tehran", "IR", "Asia/Tehran", 35.69, 51.42)
        val paris = town("Paris", "FR", "Europe/Paris", 48.85, 2.35)
        val london = town("London", "GB", "Europe/London", 51.51, -0.13)
        val moscow = town("Moscow", "RU", "Europe/Moscow", 55.75, 37.62)
        val chicago = town("Villa Park", "US", "America/Chicago", 41.89, -87.99)
    }
}
