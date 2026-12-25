package com.tawakkul.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.tawakkul.core.model.PlaybackSpeed
import com.tawakkul.core.model.VersePause
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class ListeningSettingsDataSource @Inject constructor(private val dataStore: DataStore<Preferences>) {
    private val preferences: Flow<Preferences> = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    val mobileDataAllowed: Flow<Boolean> = preferences.map { it[MOBILE_DATA_ALLOWED] ?: false }

    val reciter: Flow<String?> = preferences.map { it[RECITER] }

    val downloadsOnMobileData: Flow<Boolean> = preferences.map { it[DOWNLOADS_ON_MOBILE_DATA] ?: false }

    val playbackSpeed: Flow<Float> = preferences.map { it[PLAYBACK_SPEED] ?: PlaybackSpeed.NORMAL }

    val versePause: Flow<VersePause> = preferences.map { it[VERSE_PAUSE].toEntry(VersePause.None) }

    val wordHighlight: Flow<Boolean> = preferences.map { it[WORD_HIGHLIGHT] ?: true }

    suspend fun allowMobileData() {
        dataStore.edit { it[MOBILE_DATA_ALLOWED] = true }
    }

    suspend fun setReciter(reciter: String) {
        dataStore.edit { it[RECITER] = reciter }
    }

    suspend fun setDownloadsOnMobileData(allowed: Boolean) {
        dataStore.edit { it[DOWNLOADS_ON_MOBILE_DATA] = allowed }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        dataStore.edit { it[PLAYBACK_SPEED] = speed }
    }

    suspend fun setVersePause(pause: VersePause) {
        dataStore.edit { it[VERSE_PAUSE] = pause.name }
    }

    suspend fun setWordHighlight(shown: Boolean) {
        dataStore.edit { it[WORD_HIGHLIGHT] = shown }
    }

    private companion object {
        val MOBILE_DATA_ALLOWED = booleanPreferencesKey("mobile_data_allowed")
        val RECITER = stringPreferencesKey("reciter")
        val DOWNLOADS_ON_MOBILE_DATA = booleanPreferencesKey("downloads_on_mobile_data")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val VERSE_PAUSE = stringPreferencesKey("verse_pause")
        val WORD_HIGHLIGHT = booleanPreferencesKey("word_highlight")
    }
}
