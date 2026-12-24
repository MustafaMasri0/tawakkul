package com.tawakkul.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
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

    suspend fun allowMobileData() {
        dataStore.edit { it[MOBILE_DATA_ALLOWED] = true }
    }

    suspend fun setReciter(reciter: String) {
        dataStore.edit { it[RECITER] = reciter }
    }

    suspend fun setDownloadsOnMobileData(allowed: Boolean) {
        dataStore.edit { it[DOWNLOADS_ON_MOBILE_DATA] = allowed }
    }

    private companion object {
        val MOBILE_DATA_ALLOWED = booleanPreferencesKey("mobile_data_allowed")
        val RECITER = stringPreferencesKey("reciter")
        val DOWNLOADS_ON_MOBILE_DATA = booleanPreferencesKey("downloads_on_mobile_data")
    }
}
