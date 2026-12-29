package com.tawakkul.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.tawakkul.core.datastore.di.AdhkarSettingsStore
import com.tawakkul.core.model.AdhkarReminder
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.AdhkarSettings
import java.time.Instant
import java.time.LocalTime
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
            preferences[VIBRATION] = settings.vibration
            preferences[REMINDERS] = settings.reminders.mapTo(mutableSetOf()) { it.name }
            preferences[REMINDERS_CHOSEN] = settings.remindersChosen
            preferences[SLEEP_MINUTE] = settings.sleepTime.run { hour * MINUTES_IN_HOUR + minute }
            preferences[TIMES_ASKED] = settings.timesAskedToRemind
            preferences[TIMES_SLEEP_OFFERED] = settings.timesSleepOffered
            ClosedAt.forEach { (set, key) ->
                val closed = settings.closed[set]
                if (closed == null) preferences.remove(key) else preferences[key] = closed.toEpochMilli()
            }
        }
    }

    private fun Preferences.settings(): AdhkarSettings {
        val defaults = AdhkarSettings()
        return AdhkarSettings(
            textSize = this[TEXT_SIZE] ?: defaults.textSize,
            translation = this[TRANSLATION] ?: defaults.translation,
            transliteration = this[TRANSLITERATION] ?: defaults.transliteration,
            plainReading = this[PLAIN_READING] ?: defaults.plainReading,
            vibration = this[VIBRATION] ?: defaults.vibration,
            reminders = this[REMINDERS]?.mapNotNullTo(mutableSetOf()) { name ->
                AdhkarReminder.entries.find { it.name == name }
            } ?: defaults.reminders,
            remindersChosen = this[REMINDERS_CHOSEN] ?: defaults.remindersChosen,
            sleepTime = this[SLEEP_MINUTE]?.let { LocalTime.of(it / MINUTES_IN_HOUR, it % MINUTES_IN_HOUR) }
                ?: defaults.sleepTime,
            timesAskedToRemind = this[TIMES_ASKED] ?: defaults.timesAskedToRemind,
            timesSleepOffered = this[TIMES_SLEEP_OFFERED] ?: defaults.timesSleepOffered,
            closed = ClosedAt.mapNotNull { (set, key) -> this[key]?.let { set to Instant.ofEpochMilli(it) } }.toMap(),
        )
    }

    private companion object {
        val TEXT_SIZE = intPreferencesKey("text_size")
        val TRANSLATION = booleanPreferencesKey("translation")
        val TRANSLITERATION = booleanPreferencesKey("transliteration")
        val PLAIN_READING = booleanPreferencesKey("plain_reading")
        val VIBRATION = booleanPreferencesKey("vibration")
        val REMINDERS = stringSetPreferencesKey("reminders")
        val REMINDERS_CHOSEN = booleanPreferencesKey("reminders_chosen")
        val SLEEP_MINUTE = intPreferencesKey("sleep_minute")
        val TIMES_ASKED = intPreferencesKey("times_asked_to_remind")
        val TIMES_SLEEP_OFFERED = intPreferencesKey("times_sleep_offered")
        val ClosedAt = AdhkarSet.entries.associateWith { longPreferencesKey("closed_${it.name}") }
        const val MINUTES_IN_HOUR = 60
    }
}
