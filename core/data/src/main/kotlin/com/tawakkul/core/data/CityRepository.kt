package com.tawakkul.core.data

import com.tawakkul.core.prayertimes.City
import com.tawakkul.core.prayertimes.Coordinates
import java.time.ZoneId

interface CityRepository {
    suspend fun search(query: String): List<City>

    suspend fun nearest(coordinates: Coordinates, phoneZone: ZoneId): City
}
