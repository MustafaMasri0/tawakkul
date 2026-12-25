package com.tawakkul.core.prayertimes

import org.junit.Assert.assertEquals
import org.junit.Test

class QiblaTest {
    @Test
    fun pointsToTheKaabaFromEverySide() {
        val published = mapOf(
            Coordinates(51.5074, -0.1278) to 119.0,
            Coordinates(40.7128, -74.0060) to 58.5,
            Coordinates(-6.2088, 106.8456) to 295.2,
            Coordinates(-33.8688, 151.2093) to 277.5,
            Coordinates(-33.9249, 18.4241) to 23.4,
        )

        published.forEach { (place, degrees) -> assertEquals("$place", degrees, Qibla.from(place).degrees, 0.5) }
    }

    @Test
    fun knowsTheDistance() {
        assertEquals(1234.0, Qibla.from(Coordinates(31.9552, 35.945)).kilometers, 10.0)
        assertEquals(0.0, Qibla.from(Coordinates(21.4225, 39.8262)).kilometers, 0.1)
    }

    @Test
    fun turnsTheShorterWay() {
        assertEquals(20f, shortestTurn(from = 350f, to = 10f), 0f)
        assertEquals(-20f, shortestTurn(from = 10f, to = 350f), 0f)
        assertEquals(90f, shortestTurn(from = 725f, to = 95f), 0f)
        assertEquals(0f, shortestTurn(from = 0f, to = 360f), 0f)
    }
}
