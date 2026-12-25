package com.tawakkul.core.prayertimes

import java.time.DateTimeException
import java.time.ZoneId
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class Coordinates(val latitude: Double, val longitude: Double) {
    fun kilometersTo(other: Coordinates): Double {
        val latitudes = Math.toRadians(other.latitude - latitude)
        val longitudes = Math.toRadians(other.longitude - longitude)
        val chord = sin(latitudes / 2).pow(2) +
            cos(Math.toRadians(latitude)) * cos(Math.toRadians(other.latitude)) * sin(longitudes / 2).pow(2)
        return 2 * EARTH_RADIUS_KILOMETERS * asin(sqrt(chord.coerceAtMost(1.0)))
    }

    private companion object {
        const val EARTH_RADIUS_KILOMETERS = 6371.0
    }
}

data class City(
    val nameEnglish: String,
    val nameArabic: String,
    val country: String,
    val region: String,
    val zone: ZoneId,
    val coordinates: Coordinates,
) {
    fun name(arabic: Boolean): String = if (arabic) nameArabic.ifEmpty { nameEnglish } else nameEnglish
}

data class Place(val city: City, val coordinates: Coordinates, val chosenByHand: Boolean) {
    val zone: ZoneId get() = city.zone
}

fun zoneOrPhones(id: String): ZoneId = try {
    ZoneId.of(id)
} catch (_: DateTimeException) {
    ZoneId.systemDefault()
}
