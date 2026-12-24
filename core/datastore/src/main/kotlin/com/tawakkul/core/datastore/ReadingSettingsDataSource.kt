package com.tawakkul.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.tawakkul.core.model.LineSpacing
import com.tawakkul.core.model.PageColour
import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.model.ReadingView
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
            view = preferences[VIEW].toEntry(defaults.view),
            pageColour = preferences[PAGE_COLOUR].toEntry(defaults.pageColour),
            textSize = preferences[TEXT_SIZE] ?: defaults.textSize,
            lineSpacing = preferences[LINE_SPACING].toEntry(defaults.lineSpacing),
            pageNumbers = preferences[PAGE_NUMBERS] ?: defaults.pageNumbers,
            keepScreenOn = preferences[KEEP_SCREEN_ON] ?: defaults.keepScreenOn,
            volumeKeysTurnPages = preferences[VOLUME_KEYS_TURN_PAGES] ?: defaults.volumeKeysTurnPages,
        )
    }

    suspend fun setView(view: ReadingView) {
        dataStore.edit { it[VIEW] = view.name }
    }

    suspend fun setTextSize(size: Int) {
        dataStore.edit { it[TEXT_SIZE] = size }
    }

    suspend fun setLineSpacing(spacing: LineSpacing) {
        dataStore.edit { it[LINE_SPACING] = spacing.name }
    }

    suspend fun setPageNumbers(shown: Boolean) {
        dataStore.edit { it[PAGE_NUMBERS] = shown }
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
        val VIEW = stringPreferencesKey("view")
        val TEXT_SIZE = intPreferencesKey("text_size")
        val LINE_SPACING = stringPreferencesKey("line_spacing")
        val PAGE_NUMBERS = booleanPreferencesKey("page_numbers")
        val PAGE_COLOUR = stringPreferencesKey("page_colour")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val VOLUME_KEYS_TURN_PAGES = booleanPreferencesKey("volume_keys_turn_pages")
    }
}

internal inline fun <reified T : Enum<T>> String?.toEntry(default: T): T =
    enumValues<T>().firstOrNull { it.name == this } ?: default
