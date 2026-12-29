package com.tawakkul.core.prayertimes

import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.Prayer
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

data class AdhkarRound(val start: Instant, val end: Instant, val prayer: Prayer? = null, val slides: Boolean = false) {
    operator fun contains(time: Instant): Boolean = time >= start && time < end
}

class AdhkarRounds(
    private val timetable: Timetable?,
    private val zone: ZoneId,
    private val sleepReminder: LocalTime? = null,
) {
    fun round(set: AdhkarSet, now: Instant): AdhkarRound = when {
        timetable != null -> timetable.adhans(now).round(set, now)

        set == AdhkarSet.AfterPrayer -> AdhkarRound(now - SetAside, now + SetAside, slides = true)

        else -> {
            val today = now.atZone(zone).toLocalDate()
            AdhkarRound(today.atStartOfDay(zone).toInstant(), today.plusDays(1).atStartOfDay(zone).toInstant())
        }
    }

    fun offers(now: Instant): List<AdhkarSet> =
        (if (timetable == null) offersByTheClock(now) else timetable.offers(now)).ifEmpty {
            listOf(AdhkarSet.AfterPrayer)
        }

    fun offersOnceItStands(now: Instant): List<AdhkarSet> {
        if (timetable == null || now < timetable.standsAt(timetable.adhans(now).last { it.time <= now })) {
            return emptyList()
        }
        return timetable.offers(now)
    }

    fun lastDailyTime(now: Instant): Instant = if (timetable == null) {
        val today = now.atZone(zone).toLocalDate()
        listOf(today.minusDays(1), today)
            .flatMap { day -> ClockHours.map { day.atTime(it, 0).atZone(zone).toInstant() } }
            .last { it <= now }
    } else {
        timetable.adhans(now).mapNotNull {
            when (it.prayer) {
                Prayer.Fajr, Prayer.Asr -> it.time
                Prayer.Isha -> timetable.bedtime(it)
                Prayer.Dhuhr, Prayer.Maghrib -> null
            }
        }.filter { it <= now }.max()
    }

    private fun offersByTheClock(now: Instant): List<AdhkarSet> = when (now.atZone(zone).hour) {
        in MorningHours -> listOf(AdhkarSet.Morning)
        in EveningHours -> listOf(AdhkarSet.Evening)
        in AfternoonAndDusk -> emptyList()
        else -> listOf(AdhkarSet.Sleep)
    }

    private fun Timetable.offers(now: Instant): List<AdhkarSet> {
        val adhan = adhans(now).last { it.time <= now }
        val stands = standsAt(adhan)
        return listOfNotNull(
            AdhkarSet.AfterPrayer.takeIf { now >= stands && now < stands + AfterPrayerOffer },
            when (adhan.prayer) {
                Prayer.Fajr -> AdhkarSet.Morning
                Prayer.Asr -> AdhkarSet.Evening
                Prayer.Isha -> AdhkarSet.Sleep.takeIf { now >= bedtime(adhan) }
                Prayer.Maghrib -> AdhkarSet.Sleep.takeIf { reminded(adhan)?.let { it <= now } == true }
                Prayer.Dhuhr -> null
            },
        )
    }

    private fun Timetable.standsAt(adhan: NextPrayer): Instant = standsAt(day(adhan.date), adhan.prayer)

    private fun Timetable.bedtime(isha: NextPrayer): Instant {
        val usual = maxOf(isha.time + AfterIsha, isha.date.atTime(Bedtime).atZone(place.zone).toInstant())
        return minOf(usual, reminded(isha) ?: usual)
    }

    private fun Timetable.reminded(adhan: NextPrayer): Instant? = sleepReminder
        ?.let { adhan.date.atTime(it).atZone(zone).toInstant() }
        ?.takeIf { it >= day(adhan.date).adhan.getValue(Prayer.Maghrib) }

    private fun Timetable.adhans(now: Instant): List<NextPrayer> {
        val today = now.atZone(place.zone).toLocalDate()
        return (-DAYS_AROUND..DAYS_AROUND).map { day(today.plusDays(it)) }
            .flatMap { day -> Prayer.entries.map { NextPrayer(it, day.adhan.getValue(it), day.date) } }
            .sortedBy(NextPrayer::time)
    }

    private fun List<NextPrayer>.round(set: AdhkarSet, now: Instant): AdhkarRound {
        val opening = when (set) {
            AdhkarSet.Morning -> Prayer.Fajr
            AdhkarSet.Evening -> Prayer.Asr
            AdhkarSet.Sleep -> Prayer.Maghrib
            AdhkarSet.AfterPrayer -> null
        }
        val openings = filter { opening == null || it.prayer == opening }
        val current = openings.last { it.time <= now }
        return AdhkarRound(
            start = current.time,
            end = openings.first { it.time > now }.time,
            prayer = current.prayer.takeIf { opening == null },
        )
    }

    private companion object {
        const val DAYS_AROUND = 2L
        val MorningHours = 4..11
        val EveningHours = 15..18
        val AfternoonAndDusk = 12..20
        val ClockHours = listOf(MorningHours.first, EveningHours.first, AfternoonAndDusk.last + 1)
        val Bedtime: LocalTime = LocalTime.of(21, 0)
        val SetAside: Duration = Duration.ofHours(3)
        val AfterPrayerOffer: Duration = Duration.ofMinutes(30)
        val AfterIsha: Duration = Duration.ofHours(1)
    }
}
