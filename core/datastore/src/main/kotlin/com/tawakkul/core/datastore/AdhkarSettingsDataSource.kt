package com.tawakkul.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import com.tawakkul.core.datastore.di.AdhkarSettingsStore
import com.tawakkul.core.model.AdhkarSettings
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class AdhkarSettingsDataSource @Inject constructor(
    @param:AdhkarSettingsStore private val dataStore: DataStore<Preferences>,
) {
    val settings: Flow<AdhkarSettings> =
        SteadyPreferences(dataStore, "adhkar settings", fallback = emptyPreferences()).data.map { it.settings() }

    suspend fun update(change: (AdhkarSettings) -> AdhkarSettings) {
        dataStore.edit { preferences ->
            val settings = change(preferences.settings())
            preferences[TEXT_SIZE] = settings.textSize
            preferences[TRANSLATION] = settings.translation
            preferences[TRANSLITERATION] = settings.transliteration
            preferences[PLAIN_READING] = settings.plainReading
        }
    }

    private fun Preferences.settings(): AdhkarSettings {
        val defaults = AdhkarSettings()
        return AdhkarSettings(
            textSize = this[TEXT_SIZE] ?: defaults.textSize,
            translation = this[TRANSLATION] ?: defaults.translation,
            transliteration = this[TRANSLITERATION] ?: defaults.transliteration,
            plainReading = this[PLAIN_READING] ?: defaults.plainReading,
        )
    }

    private companion object {
        val TEXT_SIZE = intPreferencesKey("text_size")
        val TRANSLATION = booleanPreferencesKey("translation")
        val TRANSLITERATION = booleanPreferencesKey("transliteration")
        val PLAIN_READING = booleanPreferencesKey("plain_reading")
    }
}
