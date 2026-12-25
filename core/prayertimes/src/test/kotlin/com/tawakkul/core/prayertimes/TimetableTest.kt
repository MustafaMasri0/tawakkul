package com.tawakkul.core.prayertimes

import com.tawakkul.core.model.Prayer
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimetableTest {
    private val friday = LocalDate.parse("2026-12-25")
    private val saturday = friday.plusDays(1)

    @Test
    fun theCountryDecidesUntilThePersonDoes() {
        val country = PrayerSettings().calculationIn("PK")
        val chosen = PrayerSettings(method = CalculationMethod.Turkey, asr = AsrRule.Standard).calculationIn("PK")

        assertEquals(Calculation(CalculationMethod.Karachi, AsrRule.Hanafi), country)
        assertEquals(Calculation(CalculationMethod.Turkey, AsrRule.Standard), chosen)
    }

    @Test
    fun movingAPrayerMovesItsIqamaAndNoOtherPrayer() {
        val usual = riyadh(PrayerSettings())
        val moved = riyadh(PrayerSettings().moveAdhan(Prayer.Maghrib, by = 3))

        val differences = Prayer.entries.map {
            Duration.between(usual.day(saturday).adhan[it], moved.day(saturday).adhan[it]).toMinutes()
        }
        assertEquals(listOf(0L, 0L, 0L, 3L, 0L), differences)
        assertEquals(10L, moved.iqamaMinutes(Prayer.Maghrib, saturday))
    }

    @Test
    fun movingFajrMovesImsakAndTheNight() {
        val usual = riyadh(PrayerSettings()).day(saturday)
        val later = riyadh(PrayerSettings().moveAdhan(Prayer.Fajr, by = 6)).day(saturday)

        assertEquals(Duration.ofMinutes(6), Duration.between(usual.imsak, later.imsak))
        assertEquals(Duration.ofMinutes(3), Duration.between(usual.midnight, later.midnight))
    }

    @Test
    fun theMosqueWinsPrayerByPrayer() {
        val timetable = riyadh(PrayerSettings(mosqueIqama = mapOf(Prayer.Asr to 7)))

        assertEquals(7L, timetable.iqamaMinutes(Prayer.Asr, saturday))
        assertEquals(20L, timetable.iqamaMinutes(Prayer.Isha, saturday))
    }

    @Test
    fun aMosqueFillsInWhereNothingIsPublished() {
        val timetable = amman(PrayerSettings(mosqueIqama = mapOf(Prayer.Isha to 0)))

        assertEquals(setOf(Prayer.Isha), timetable.iqama(timetable.day(saturday))?.keys)
        assertEquals(0L, timetable.iqamaMinutes(Prayer.Isha, saturday))
        assertNull(amman(PrayerSettings()).run { iqama(day(saturday)) })
    }

    @Test
    fun fridayTakesTheMosquesKhutbahAndNoDhuhrIqama() {
        val khutbah = LocalTime.of(12, 10)
        val timetable = amman(PrayerSettings(mosqueIqama = mapOf(Prayer.Dhuhr to 15), mosqueKhutbah = khutbah))

        assertEquals(khutbah, timetable.khutbah(friday))
        assertNull(timetable.khutbah(saturday))
        assertNull(timetable.iqama(timetable.day(friday)))
        assertEquals(15L, timetable.iqamaMinutes(Prayer.Dhuhr, saturday))
    }

    @Test
    fun ramadansLaterIshaFollowsTheMovedHijriDate() {
        fun maghribToIsha(date: String, hijriDays: Int) =
            riyadh(PrayerSettings().moveHijri(hijriDays)).day(LocalDate.parse(date)).adhan.let {
                Duration.between(it[Prayer.Maghrib], it[Prayer.Isha]).toMinutes()
            }

        assertEquals(120L, maghribToIsha("2027-02-08", hijriDays = 0))
        assertEquals(90L, maghribToIsha("2027-02-08", hijriDays = -1))
        assertEquals(120L, maghribToIsha("2027-02-09", hijriDays = -1))
    }

    @Test
    fun theFarNorthRuleChangesShortNights() {
        val summer = LocalDate.parse("2026-06-15")
        val stockholm = place("SE", "Europe/Stockholm", Coordinates(59.33, 18.07))
        val fajrs = (listOf(null) + FarNorthRule.entries).associateWith {
            Timetable(stockholm, PrayerSettings(farNorth = it), IqamaTimes.None).day(summer).adhan[Prayer.Fajr]
        }

        assertEquals(fajrs[FarNorthRule.SeventhOfTheNight], fajrs[null])
        assertNotEquals(fajrs[FarNorthRule.SeventhOfTheNight], fajrs[FarNorthRule.MiddleOfTheNight])
        assertNotEquals(fajrs[FarNorthRule.TwilightAngle], fajrs[FarNorthRule.MiddleOfTheNight])
    }

    @Test
    fun fajrStillComesNextWhenTheShortNightEndsBeforeIsha() {
        val usual = PrayerSettings(CalculationMethod.MuslimWorldLeague, farNorth = FarNorthRule.MiddleOfTheNight)
        val skipped = farNorth.flatMap { place ->
            listOf(usual, usual.moveAdhan(Prayer.Fajr, -5)).flatMap { settings ->
                val timetable = Timetable(place, settings, IqamaTimes.None)
                year.filterNot { date ->
                    val fajr = timetable.day(date).adhan.getValue(Prayer.Fajr)
                    timetable.at(fajr.minusSeconds(60)).next == NextPrayer(Prayer.Fajr, fajr, date)
                }
            }
        }

        assertEquals(emptyList<LocalDate>(), skipped)
    }

    @Test
    fun everyMethodKeepsTheRealSunrise() {
        val wrong = farNorth.flatMap { place ->
            val real = Timetable(place, PrayerSettings(CalculationMethod.MuslimWorldLeague), IqamaTimes.None)
            listOf(CalculationMethod.Tehran, CalculationMethod.Jafari).flatMap { method ->
                val timetable = Timetable(place, PrayerSettings(method), IqamaTimes.None)
                year.filterNot { timetable.day(it).sunrise == real.day(it).sunrise }
            }
        }

        assertEquals(emptyList<LocalDate>(), wrong)
    }

    @Test
    fun changesStayWithinSensibleLimits() {
        val settings = PrayerSettings().moveAdhan(Prayer.Fajr, 99).moveHijri(-9).withMosqueIqama(Prayer.Isha, 99)

        assertEquals(
            PrayerSettings(minutes = mapOf(Prayer.Fajr to 30), hijriDays = -2, mosqueIqama = mapOf(Prayer.Isha to 60)),
            settings,
        )
        assertEquals(PrayerSettings(), PrayerSettings().moveAdhan(Prayer.Asr, 2).moveAdhan(Prayer.Asr, -2))
    }

    private val year = (0L..364L).map { LocalDate.parse("2026-01-01").plusDays(it) }

    private val farNorth = listOf(
        place("GB", "Europe/London", Coordinates(51.51, -0.13)),
        place("SE", "Europe/Stockholm", Coordinates(59.33, 18.07)),
        place("NO", "Europe/Oslo", Coordinates(59.91, 10.75)),
        place("FI", "Europe/Helsinki", Coordinates(60.17, 24.94)),
    )

    private fun Timetable.iqamaMinutes(prayer: Prayer, date: LocalDate): Long = day(date).let {
        Duration.between(it.adhan[prayer], iqama(it)?.get(prayer)).toMinutes()
    }

    private fun riyadh(settings: PrayerSettings) =
        Timetable(place("SA", "Asia/Riyadh", Coordinates(24.69, 46.72)), settings, published)

    private fun amman(settings: PrayerSettings) =
        Timetable(place("JO", "Asia/Amman", Coordinates(31.96, 35.95)), settings, published)

    private fun place(country: String, zone: String, coordinates: Coordinates) =
        Place(City("", "", country, "", ZoneId.of(zone), coordinates), coordinates, chosenByHand = true)

    private val published = IqamaTimes.parse(
        """{"updated": "2026-12-25", "countries": [{"country": "SA", "source": "https://example.com",
            "iqama": {"fajr": 25, "dhuhr": 20, "asr": 20, "maghrib": 10, "isha": 20}}]}""",
    )
}
