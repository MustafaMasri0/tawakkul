package com.tawakkul.core.prayertimes

import com.batoulapps.adhan2.CalculationMethod as Preset
import com.batoulapps.adhan2.CalculationParameters
import com.batoulapps.adhan2.Coordinates as LibraryCoordinates
import com.batoulapps.adhan2.HighLatitudeRule
import com.batoulapps.adhan2.Madhab
import com.batoulapps.adhan2.PrayerAdjustments
import com.batoulapps.adhan2.PrayerTimes
import com.batoulapps.adhan2.data.DateComponents
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.sign
import kotlin.time.toJavaInstant

internal data class SolarDay(
    val fajr: Instant,
    val sunrise: Instant,
    val dhuhr: Instant,
    val asr: Instant,
    val sunset: Instant,
    val maghrib: Instant,
    val isha: Instant,
) {
    val isInOrder: Boolean
        get() = listOf(fajr, sunrise, dhuhr, asr, maghrib).zipWithNext { a, b -> a < b }.all { it } && maghrib <= isha
}

internal fun solarDay(date: LocalDate, coordinates: Coordinates, zone: ZoneId, calculation: Calculation): SolarDay {
    val angles = calculation.angles(date)
    val first = nearestWithDayAndNight(date, coordinates, angles)
    val offset = ChronoUnit.DAYS.between(first.dhuhr.atZone(zone).toLocalDate(), date)
    return if (offset == 0L) first else nearestWithDayAndNight(date.plusDays(offset), coordinates, angles)
}

private class Angles(
    val parameters: CalculationParameters,
    val maghrib: Double? = null,
    val farNorth: FarNorthRule? = null,
)

private fun Calculation.angles(date: LocalDate): Angles {
    val angles = OurAngles[method] ?: Angles(Presets.getValue(method).parameters)
    val isLateIsha = method == CalculationMethod.UmmAlQura && date.plusDays(hijriDays.toLong()).isInRamadan
    return Angles(
        parameters = angles.parameters.copy(
            madhab = if (asr == AsrRule.Hanafi) Madhab.HANAFI else Madhab.SHAFI,
            ishaInterval = if (isLateIsha) RAMADAN_ISHA_MINUTES else angles.parameters.ishaInterval,
        ),
        maghrib = angles.maghrib,
        farNorth = farNorth,
    )
}

private val Presets = mapOf(
    CalculationMethod.MuslimWorldLeague to Preset.MUSLIM_WORLD_LEAGUE,
    CalculationMethod.NorthAmerica to Preset.NORTH_AMERICA,
    CalculationMethod.Egyptian to Preset.EGYPTIAN,
    CalculationMethod.UmmAlQura to Preset.UMM_AL_QURA,
    CalculationMethod.Karachi to Preset.KARACHI,
    CalculationMethod.Gulf to Preset.DUBAI,
    CalculationMethod.Kuwait to Preset.KUWAIT,
    CalculationMethod.Singapore to Preset.SINGAPORE,
    CalculationMethod.Turkey to Preset.TURKEY,
    CalculationMethod.MoonsightingCommittee to Preset.MOON_SIGHTING_COMMITTEE,
)

private val QatarCalendarHouse = PrayerAdjustments(fajr = -1, dhuhr = 1, asr = 1, maghrib = 2, isha = 2)

private val OurAngles = mapOf(
    CalculationMethod.Qatar to Angles(Preset.QATAR.parameters.copy(methodAdjustments = QatarCalendarHouse)),
    CalculationMethod.Tehran to angles(fajr = 17.7, isha = 14.0, maghrib = 4.5),
    CalculationMethod.Jafari to angles(fajr = 16.0, isha = 14.0, maghrib = 4.0),
    CalculationMethod.France to angles(fajr = 12.0, isha = 12.0),
    CalculationMethod.Russia to angles(fajr = 16.0, isha = 15.0),
)

private fun angles(fajr: Double, isha: Double, maghrib: Double? = null) =
    Angles(CalculationParameters(fajrAngle = fajr, ishaAngle = isha, method = Preset.OTHER), maghrib)

data class Twilight(val fajr: Double, val isha: Double, val ishaMinutes: Int)

val CalculationMethod.twilight: Twilight
    get() = (OurAngles[this]?.parameters ?: Presets.getValue(this).parameters)
        .run { Twilight(fajrAngle, ishaAngle, ishaInterval) }

private val LocalDate.isInRamadan: Boolean
    get() = HijrahDate.from(this).get(ChronoField.MONTH_OF_YEAR) == RAMADAN

private fun nearestWithDayAndNight(date: LocalDate, coordinates: Coordinates, angles: Angles): SolarDay {
    var latitude = coordinates.latitude
    while (true) {
        solarDayOrNull(date, coordinates.copy(latitude = latitude), angles)?.let { return it }
        latitude -= latitude.sign * LATITUDE_STEP
    }
}

private fun solarDayOrNull(date: LocalDate, coordinates: Coordinates, angles: Angles): SolarDay? = try {
    val place = LibraryCoordinates(coordinates.latitude, coordinates.longitude)
    val day = DateComponents(date.year, date.monthValue, date.dayOfMonth)
    val parameters = angles.parameters.copy(highLatitudeRule = highLatitudeRule(angles.farNorth, coordinates.latitude))
    val times = PrayerTimes(place, day, parameters)
    val maghrib = angles.maghrib?.let { PrayerTimes(place, day, parameters.copy(ishaAngle = it)).isha } ?: times.maghrib
    SolarDay(
        fajr = times.fajr.toJavaInstant(),
        sunrise = times.sunrise.toJavaInstant(),
        dhuhr = times.dhuhr.toJavaInstant(),
        asr = times.asr.toJavaInstant(),
        sunset = times.maghrib.toJavaInstant(),
        maghrib = maghrib.toJavaInstant(),
        isha = times.isha.toJavaInstant(),
    ).takeIf(SolarDay::isInOrder)
} catch (_: IllegalStateException) {
    null
}

private fun highLatitudeRule(chosen: FarNorthRule?, latitude: Double): HighLatitudeRule = when (chosen) {
    FarNorthRule.MiddleOfTheNight -> HighLatitudeRule.MIDDLE_OF_THE_NIGHT
    FarNorthRule.SeventhOfTheNight -> HighLatitudeRule.SEVENTH_OF_THE_NIGHT
    FarNorthRule.TwilightAngle -> HighLatitudeRule.TWILIGHT_ANGLE
    null -> automaticRule(latitude)
}

private fun automaticRule(latitude: Double) =
    if (abs(latitude) > HIGH_LATITUDE) HighLatitudeRule.SEVENTH_OF_THE_NIGHT else HighLatitudeRule.MIDDLE_OF_THE_NIGHT

private const val RAMADAN = 9
private const val RAMADAN_ISHA_MINUTES = 120
private const val HIGH_LATITUDE = 48.0
private const val LATITUDE_STEP = 0.25
