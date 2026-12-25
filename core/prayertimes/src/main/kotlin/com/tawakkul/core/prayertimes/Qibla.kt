package com.tawakkul.core.prayertimes

import com.batoulapps.adhan2.Coordinates as LibraryCoordinates
import com.batoulapps.adhan2.Qibla as LibraryQibla

data class Qibla(val degrees: Double, val kilometers: Double) {
    companion object {
        private val Kaaba = Coordinates(latitude = 21.4225241, longitude = 39.8261818)

        fun from(place: Coordinates): Qibla = Qibla(
            degrees = LibraryQibla(LibraryCoordinates(place.latitude, place.longitude)).direction,
            kilometers = place.kilometersTo(Kaaba),
        )
    }
}

fun shortestTurn(from: Float, to: Float): Float = (to - from + THREE_HALVES).mod(FULL_TURN) - HALF_TURN

private const val HALF_TURN = 180f
private const val FULL_TURN = 360f
private const val THREE_HALVES = 540f
