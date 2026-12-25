package com.tawakkul.core.testing

import com.tawakkul.core.data.Compass
import com.tawakkul.core.data.CompassReading
import com.tawakkul.core.prayertimes.Coordinates
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull

class FakeCompass : Compass {
    val reading = MutableStateFlow<CompassReading?>(null)

    override fun readings(place: Coordinates): Flow<CompassReading> = reading.filterNotNull()
}
