package com.tawakkul.core.prayertimes

import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.Prayer
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdhkarRoundsTest {
    private val monday = LocalDate.parse("2026-12-28")
    private val riyadh = timetable("SA", "Asia/Riyadh", Coordinates(24.69, 46.72))
    private val rounds = AdhkarRounds(riyadh, riyadh.place.zone)

    @Test
    fun eachSetStartsAgainAtItsOwnPrayer() {
        val openings = mapOf(
            AdhkarSet.Morning to Prayer.Fajr,
            AdhkarSet.Evening to Prayer.Asr,
            AdhkarSet.Sleep to Prayer.Maghrib,
        )

        openings.forEach { (set, prayer) ->
            val adhan = riyadh.adhan(prayer, monday)
            val before = rounds.round(set, adhan.minusSeconds(1))
            val after = rounds.round(set, adhan)

            assertEquals(AdhkarRound(riyadh.adhan(prayer, monday.minusDays(1)), adhan), before)
            assertEquals(AdhkarRound(adhan, riyadh.adhan(prayer, monday.plusDays(1))), after)
        }
    }

    @Test
    fun theAfterPrayerSetStartsAgainAtEveryAdhan() {
        Prayer.entries.forEach { prayer ->
            val adhan = riyadh.adhan(prayer, monday)
            val round = rounds.round(AdhkarSet.AfterPrayer, adhan)

            assertEquals(adhan, round.start)
            assertEquals(prayer, round.prayer)
            assertFalse(adhan.minusSeconds(1) in round)
        }
    }

    @Test
    fun afterMidnightTheEveningAndSleepSetsAreStillLastNights() {
        val night = at("2026-12-29T01:00", riyadh.place.zone)

        assertEquals(riyadh.adhan(Prayer.Asr, monday), rounds.round(AdhkarSet.Evening, night).start)
        assertEquals(riyadh.adhan(Prayer.Maghrib, monday), rounds.round(AdhkarSet.Sleep, night).start)
        assertEquals(Prayer.Isha, rounds.round(AdhkarSet.AfterPrayer, night).prayer)
    }

    @Test
    fun theDayTheClocksChangeStillHasOneMorning() {
        val london = timetable("GB", "Europe/London", Coordinates(51.51, -0.13))
        val changes = listOf("2026-03-29", "2026-10-25").map(LocalDate::parse)

        changes.forEach { day ->
            val hours = (0L until 48L).map {
                day.minusDays(1).atStartOfDay(london.place.zone).toInstant().plus(Duration.ofHours(it))
            }
            val mornings = hours.map { AdhkarRounds(london, london.place.zone).round(AdhkarSet.Morning, it).start }

            assertEquals(
                listOf(day.minusDays(2), day.minusDays(1), day).map { london.adhan(Prayer.Fajr, it) },
                mornings.distinct(),
            )
        }
    }

    @Test
    fun theDayTheClocksChangeWithoutACityRunsFromMidnightToMidnight() {
        val zone = ZoneId.of("Europe/London")
        val round = AdhkarRounds(null, zone).round(AdhkarSet.Morning, at("2026-03-29T12:00", zone))

        assertEquals(at("2026-03-29T00:00", zone), round.start)
        assertEquals(Duration.ofHours(23), Duration.between(round.start, round.end))
    }

    @Test
    fun onATravelDayTheNewCitysFajrDecides() {
        val london = timetable("GB", "Europe/London", Coordinates(51.51, -0.13))
        val said = at("2026-12-28T06:30", riyadh.place.zone)
        val landed = at("2026-12-28T14:00", london.place.zone)
        val there = AdhkarRounds(london, london.place.zone)

        assertFalse(said in there.round(AdhkarSet.Morning, landed))
        assertTrue(at("2026-12-28T09:30", riyadh.place.zone) in there.round(AdhkarSet.Morning, landed))
    }

    @Test
    fun inTheFarNorthEveryMomentOfTheYearHasARound() {
        val stockholm = timetable("SE", "Europe/Stockholm", Coordinates(59.33, 18.07))
        val north = AdhkarRounds(stockholm, stockholm.place.zone)
        val start = at("2026-01-01T00:00", stockholm.place.zone)

        (0L until 365L * 4).map { start.plus(Duration.ofHours(it * 6)) }.forEach { now ->
            AdhkarSet.entries.forEach { assertTrue(now in north.round(it, now)) }
            assertTrue(north.offers(now).isNotEmpty())
        }
    }

    @Test
    fun withoutACityTheAfterPrayerSetLastsThreeHours() {
        val now = at("2026-12-28T13:00", riyadh.place.zone)
        val round = AdhkarRounds(null, riyadh.place.zone).round(AdhkarSet.AfterPrayer, now)

        assertTrue(now.minus(Duration.ofMinutes(179)) in round)
        assertFalse(now.minus(Duration.ofMinutes(181)) in round)
        assertNull(round.prayer)
    }

    @Test
    fun thePageOffersWhatFitsTheMoment() {
        val asr = riyadh.adhan(Prayer.Asr, monday)

        assertEquals(listOf(AdhkarSet.Morning), offers("2026-12-28T09:00"))
        assertEquals(listOf(AdhkarSet.AfterPrayer), offers("2026-12-28T13:30"))
        assertEquals(listOf(AdhkarSet.Evening), rounds.offers(asr.plus(Duration.ofMinutes(19))))
        assertEquals(
            listOf(AdhkarSet.AfterPrayer, AdhkarSet.Evening),
            rounds.offers(asr.plus(Duration.ofMinutes(20))),
        )
        assertEquals(listOf(AdhkarSet.Evening), rounds.offers(asr.plus(Duration.ofMinutes(50))))
        assertEquals(listOf(AdhkarSet.AfterPrayer), offers("2026-12-28T20:59"))
        assertEquals(listOf(AdhkarSet.Sleep), offers("2026-12-28T21:00"))
        assertEquals(listOf(AdhkarSet.Sleep), offers("2026-12-29T03:00"))
    }

    @Test
    fun sleepWaitsAnHourAfterALateIsha() {
        val london = timetable("GB", "Europe/London", Coordinates(51.51, -0.13))
        val spring = LocalDate.parse("2026-04-20")
        val isha = london.adhan(Prayer.Isha, spring)
        val offers = AdhkarRounds(london, london.place.zone)
        assertTrue(isha > at("2026-04-20T20:00", london.place.zone))

        assertFalse(AdhkarSet.Sleep in offers.offers(isha.plus(Duration.ofMinutes(59))))
        assertTrue(AdhkarSet.Sleep in offers.offers(isha.plus(Duration.ofMinutes(60))))
    }

    @Test
    fun thePillOffersNothingUntilThePrayerStands() {
        val asr = riyadh.adhan(Prayer.Asr, monday)

        assertEquals(emptyList<AdhkarSet>(), rounds.offersOnceItStands(asr.plus(Duration.ofMinutes(19))))
        assertEquals(
            listOf(AdhkarSet.AfterPrayer, AdhkarSet.Evening),
            rounds.offersOnceItStands(asr.plus(Duration.ofMinutes(20))),
        )
        assertEquals(listOf(AdhkarSet.Evening), rounds.offersOnceItStands(asr.plus(Duration.ofMinutes(50))))
        assertEquals(emptyList<AdhkarSet>(), rounds.offersOnceItStands(at("2026-12-28T14:30", riyadh.place.zone)))
    }

    @Test
    fun withoutACityThePillOffersNothing() {
        val clock = AdhkarRounds(null, riyadh.place.zone)

        assertEquals(emptyList<AdhkarSet>(), clock.offersOnceItStands(at("2026-12-28T09:00", riyadh.place.zone)))
    }

    @Test
    fun theFridayPrayerStandsHalfAnHourAfterTheKhutbah() {
        val mosque = Timetable(riyadh.place, PrayerSettings(mosqueKhutbah = LocalTime.of(12, 15)), IqamaTimes.None)
        val friday = AdhkarRounds(mosque, riyadh.place.zone)

        assertEquals(emptyList<AdhkarSet>(), friday.offersOnceItStands(at("2027-01-01T12:44", riyadh.place.zone)))
        assertEquals(
            listOf(AdhkarSet.AfterPrayer),
            friday.offersOnceItStands(at("2027-01-01T12:45", riyadh.place.zone)),
        )
    }

    @Test
    fun anEarlierBedtimeReminderBringsTheSleepSetForward() {
        val early = AdhkarRounds(riyadh, riyadh.place.zone, sleepReminder = LocalTime.of(20, 0))
        val beforeIsha = AdhkarRounds(riyadh, riyadh.place.zone, sleepReminder = LocalTime.of(18, 0))

        assertEquals(emptyList<AdhkarSet>(), early.offersOnceItStands(at("2026-12-28T19:59", riyadh.place.zone)))
        assertEquals(listOf(AdhkarSet.Sleep), early.offersOnceItStands(at("2026-12-28T20:00", riyadh.place.zone)))
        assertEquals(listOf(AdhkarSet.Sleep), beforeIsha.offersOnceItStands(at("2026-12-28T18:05", riyadh.place.zone)))
    }

    @Test
    fun anotherDailySetsTimeBeginsAtFajrAsrAndBedtime() {
        val fajr = riyadh.adhan(Prayer.Fajr, monday)
        val asr = riyadh.adhan(Prayer.Asr, monday)

        assertEquals(fajr, rounds.dailyTimes(asr.minusSeconds(1))[AdhkarSet.Morning])
        assertEquals(asr, rounds.dailyTimes(at("2026-12-28T20:59", riyadh.place.zone))[AdhkarSet.Evening])
        assertEquals(
            at("2026-12-28T21:00", riyadh.place.zone),
            rounds.dailyTimes(at("2026-12-29T03:00", riyadh.place.zone))[AdhkarSet.Sleep],
        )
    }

    private fun offers(time: String) = rounds.offers(at(time, riyadh.place.zone))

    private fun at(time: String, zone: ZoneId): Instant = LocalDateTime.parse(time).atZone(zone).toInstant()

    private fun Timetable.adhan(prayer: Prayer, date: LocalDate) = day(date).adhan.getValue(prayer)

    private fun timetable(country: String, zone: String, coordinates: Coordinates) = Timetable(
        Place(City("", "", country, "", ZoneId.of(zone), coordinates), coordinates, chosenByHand = true),
        PrayerSettings(),
        IqamaTimes.None,
    )
}
