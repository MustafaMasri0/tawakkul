package com.tawakkul.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.tawakkul.core.datastore.di.PlaceStore
import com.tawakkul.core.prayertimes.City
import com.tawakkul.core.prayertimes.Coordinates
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.prayertimes.zoneOrPhones
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class PlaceDataSource @Inject constructor(@param:PlaceStore private val dataStore: DataStore<Preferences>) {
    val place: Flow<Place?> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { it.toPlace() }

    suspend fun save(place: Place) {
        dataStore.edit { it.write(place) }
    }

    private fun Preferences.toPlace(): Place? {
        val city = toCity()
        val coordinates = coordinates(LATITUDE, LONGITUDE)
        return if (city == null || coordinates == null) {
            null
        } else {
            Place(city, coordinates, chosenByHand = this[CHOSEN_BY_HAND] ?: false)
        }
    }

    private fun Preferences.toCity(): City? {
        val name = this[NAME_ENGLISH]
        val zone = this[ZONE]
        val coordinates = coordinates(CITY_LATITUDE, CITY_LONGITUDE)
        return if (name == null || zone == null || coordinates == null) {
            null
        } else {
            City(
                nameEnglish = name,
                nameArabic = this[NAME_ARABIC].orEmpty(),
                country = this[COUNTRY].orEmpty(),
                region = this[REGION].orEmpty(),
                zone = zoneOrPhones(zone),
                coordinates = coordinates,
            )
        }
    }

    private fun Preferences.coordinates(latitude: Preferences.Key<Double>, longitude: Preferences.Key<Double>) =
        this[latitude]?.let { north -> this[longitude]?.let { east -> Coordinates(north, east) } }

    private fun MutablePreferences.write(place: Place) {
        this[NAME_ENGLISH] = place.city.nameEnglish
        this[NAME_ARABIC] = place.city.nameArabic
        this[COUNTRY] = place.city.country
        this[REGION] = place.city.region
        this[ZONE] = place.city.zone.id
        this[CITY_LATITUDE] = place.city.coordinates.latitude
        this[CITY_LONGITUDE] = place.city.coordinates.longitude
        this[LATITUDE] = place.coordinates.latitude
        this[LONGITUDE] = place.coordinates.longitude
        this[CHOSEN_BY_HAND] = place.chosenByHand
    }

    private companion object {
        val NAME_ENGLISH = stringPreferencesKey("name_english")
        val NAME_ARABIC = stringPreferencesKey("name_arabic")
        val COUNTRY = stringPreferencesKey("country")
        val REGION = stringPreferencesKey("region")
        val ZONE = stringPreferencesKey("zone")
        val CITY_LATITUDE = doublePreferencesKey("city_latitude")
        val CITY_LONGITUDE = doublePreferencesKey("city_longitude")
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val CHOSEN_BY_HAND = booleanPreferencesKey("chosen_by_hand")
    }
}
