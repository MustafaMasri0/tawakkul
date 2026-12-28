package com.tawakkul.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.tawakkul.core.datastore.di.AlertArrivalsStore
import com.tawakkul.core.model.AlertArrivals
import com.tawakkul.core.model.ExpectedAlert
import com.tawakkul.core.model.Prayer
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class AlertArrivalsDataSource @Inject constructor(
    @param:AlertArrivalsStore private val dataStore: DataStore<Preferences>,
) {
    val arrivals: Flow<AlertArrivals> =
        SteadyPreferences(dataStore, "alert arrivals", fallback = emptyPreferences()).data.map { it.toArrivals() }

    suspend fun update(change: (AlertArrivals) -> AlertArrivals) {
        dataStore.edit { preferences ->
            val changed = change(preferences.toArrivals())
            preferences[EXPECTED] = changed.expected.mapTo(mutableSetOf()) { it.toText() }
            val missed = changed.missed
            if (missed == null) preferences.remove(MISSED) else preferences[MISSED] = missed.toText()
        }
    }

    private fun Preferences.toArrivals() = AlertArrivals(
        expected = this[EXPECTED].orEmpty().mapNotNullTo(mutableSetOf()) { it.toAlert() },
        missed = this[MISSED]?.toAlert(),
    )

    private fun ExpectedAlert.toText() = listOf(kind, prayer.name, at.toEpochMilli()).joinToString(SEPARATOR)

    private fun String.toAlert(): ExpectedAlert? {
        val parts = split(SEPARATOR)
        val prayer = Prayer.entries.find { it.name == parts.getOrNull(1) }
        val at = parts.getOrNull(2)?.toLongOrNull()
        return if (prayer == null || at == null) null else ExpectedAlert(parts[0], prayer, Instant.ofEpochMilli(at))
    }

    private companion object {
        const val SEPARATOR = "|"
        val EXPECTED = stringSetPreferencesKey("expected")
        val MISSED = stringPreferencesKey("missed")
    }
}
