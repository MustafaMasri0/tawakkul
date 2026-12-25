package com.tawakkul.core.data

import com.tawakkul.core.prayertimes.City
import com.tawakkul.core.prayertimes.Place
import kotlinx.coroutines.flow.Flow

interface PlaceRepository {
    val place: Flow<Place?>

    suspend fun choose(city: City)

    suspend fun locate(): Boolean

    suspend fun followThePhone()
}
