package com.tawakkul.core.testing

import com.tawakkul.core.data.PlaceRepository
import com.tawakkul.core.prayertimes.City
import com.tawakkul.core.prayertimes.Coordinates
import com.tawakkul.core.prayertimes.Place
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow

class FakePlaceRepository(place: Place? = null) : PlaceRepository {
    override val place = MutableStateFlow(place)

    var here: Place? = null

    override suspend fun choose(city: City) {
        place.value = Place(city, city.coordinates, chosenByHand = true)
    }

    override suspend fun locate(): Boolean {
        place.value = here ?: return false
        return true
    }

    override suspend fun followThePhone() {
        locate()
    }
}

object Cities {
    val Amman = city("Amman", "عمّان", "JO", "Asia/Amman", Coordinates(31.96, 35.95))
    val Riyadh = city("Riyadh", "الرياض", "SA", "Asia/Riyadh", Coordinates(24.69, 46.72))
    val Dubai = city("Dubai", "دبي", "AE", "Asia/Dubai", Coordinates(25.08, 55.31))

    private fun city(english: String, arabic: String, country: String, zone: String, coordinates: Coordinates) =
        City(english, arabic, country, region = "", ZoneId.of(zone), coordinates)
}
