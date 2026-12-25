package com.tawakkul.core.testing

import com.tawakkul.core.data.CityRepository
import com.tawakkul.core.prayertimes.City
import com.tawakkul.core.prayertimes.Coordinates

class FakeCityRepository(private val cities: List<City> = listOf(Cities.Amman, Cities.Riyadh, Cities.Dubai)) :
    CityRepository {
    override suspend fun search(query: String): List<City> =
        cities.filter { it.nameEnglish.startsWith(query, ignoreCase = true) || it.nameArabic.startsWith(query) }

    override suspend fun nearest(coordinates: Coordinates): City =
        cities.minBy { it.coordinates.kilometersTo(coordinates) }
}
