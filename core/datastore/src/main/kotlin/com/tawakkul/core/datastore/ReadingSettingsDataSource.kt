package com.tawakkul.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.tawakkul.core.model.PageColour
import com.tawakkul.core.model.ReadingSettings
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class ReadingSettingsDataSource @Inject constructor(private val dataStore: DataStore<Preferences>) {
    val settings: Flow<ReadingSettings> = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }.map { preferences ->
        val defaults = ReadingSettings()
        ReadingSettings(
            pageColour = preferences[PAGE_COLOUR]
                ?.let { name -> PageColour.entries.firstOrNull { it.name == name } }
                ?: defaults.pageColour,
            keepScreenOn = preferences[KEEP_SCREEN_ON] ?: defaults.keepScreenOn,
            volumeKeysTurnPages = preferences[VOLUME_KEYS_TURN_PAGES] ?: defaults.volumeKeysTurnPages,
        )
    }

    suspend fun setPageColour(colour: PageColour) {
        dataStore.edit { it[PAGE_COLOUR] = colour.name }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        dataStore.edit { it[KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setVolumeKeysTurnPages(enabled: Boolean) {
        dataStore.edit { it[VOLUME_KEYS_TURN_PAGES] = enabled }
    }

    private companion object {
        val PAGE_COLOUR = stringPreferencesKey("page_colour")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val VOLUME_KEYS_TURN_PAGES = booleanPreferencesKey("volume_keys_turn_pages")
    }
}
