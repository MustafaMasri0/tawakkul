package com.tawakkul.core.data

import com.tawakkul.core.datastore.PlaceDataSource
import com.tawakkul.core.prayertimes.City
import com.tawakkul.core.prayertimes.Coordinates
import com.tawakkul.core.prayertimes.Place
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

internal class OfflinePlaceRepository @Inject constructor(
    private val dataSource: PlaceDataSource,
    private val cities: CityRepository,
    private val locator: Locator,
) : PlaceRepository {
    override val place: Flow<Place?> = dataSource.place

    override suspend fun choose(city: City) = save(Place(city, city.coordinates, chosenByHand = true))

    override suspend fun locate(): Boolean {
        val here = locator.locate() ?: return false
        save(placeAt(here))
        return true
    }

    override suspend fun followThePhone() {
        val known = place.first()?.takeUnless(Place::chosenByHand) ?: return
        val here = locator.locate() ?: return
        if (here.kilometersTo(known.coordinates) >= MOVED_KILOMETERS) {
            val found = placeAt(here)
            if (place.first() == known) save(found)
        }
    }

    private suspend fun placeAt(here: Coordinates) = Place(cities.nearest(here), here, chosenByHand = false)

    private suspend fun save(place: Place) = saveIfPossible(TAG) { dataSource.save(place) }

    private companion object {
        const val TAG = "Place"
        const val MOVED_KILOMETERS = 5
    }
}
