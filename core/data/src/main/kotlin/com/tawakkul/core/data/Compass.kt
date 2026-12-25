package com.tawakkul.core.data

import com.tawakkul.core.prayertimes.Coordinates
import kotlinx.coroutines.flow.Flow

interface Compass {
    fun readings(place: Coordinates): Flow<CompassReading>
}

sealed interface CompassReading {
    data object NoCompass : CompassReading

    data class Heading(val degreesFromTrueNorth: Float, val accuracy: CompassAccuracy) : CompassReading
}

enum class CompassAccuracy { Low, Fair, Good }
