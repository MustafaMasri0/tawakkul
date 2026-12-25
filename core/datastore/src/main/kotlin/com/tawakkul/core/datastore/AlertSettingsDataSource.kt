package com.tawakkul.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.tawakkul.core.datastore.di.AlertStore
import com.tawakkul.core.model.AlertSettings
import com.tawakkul.core.model.Muezzin
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.PrayerAlerts
import com.tawakkul.core.model.PrayerSound
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class AlertSettingsDataSource @Inject constructor(@param:AlertStore private val dataStore: DataStore<Preferences>) {
    val settings: Flow<AlertSettings> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { it.toSettings() }

    suspend fun update(change: (AlertSettings) -> AlertSettings) {
        dataStore.edit { it.write(change(it.toSettings())) }
    }

    private fun Preferences.toSettings() = AlertSettings(
        adhanAnswered = this[ADHAN_ANSWERED] ?: false,
        prayers = Prayer.entries.associateWith { alerts(it) },
        muezzin = this[MUEZZIN].toEntry(Muezzin.Alafasy),
        fajrMuezzin = this[FAJR_MUEZZIN].toEntry(Muezzin.Alafasy),
        volume = this[VOLUME] ?: 1f,
    )

    private fun Preferences.alerts(prayer: Prayer) = PrayerAlerts(
        sound = this[prayer.sound].toEntry(PrayerSound.Off),
        playsOnSilent = this[prayer.playsOnSilent] ?: false,
        reminderMinutes = this[prayer.reminderMinutes],
        iqamaReminder = this[prayer.iqamaReminder] ?: false,
    )

    private fun MutablePreferences.write(settings: AlertSettings) {
        this[ADHAN_ANSWERED] = settings.adhanAnswered
        this[MUEZZIN] = settings.muezzin.name
        this[FAJR_MUEZZIN] = settings.fajrMuezzin.name
        this[VOLUME] = settings.volume
        settings.prayers.forEach { (prayer, alerts) ->
            this[prayer.sound] = alerts.sound.name
            this[prayer.playsOnSilent] = alerts.playsOnSilent
            this[prayer.iqamaReminder] = alerts.iqamaReminder
            val minutes = alerts.reminderMinutes
            if (minutes == null) remove(prayer.reminderMinutes) else this[prayer.reminderMinutes] = minutes
        }
    }

    private val Prayer.sound get() = stringPreferencesKey("${name}_sound")
    private val Prayer.playsOnSilent get() = booleanPreferencesKey("${name}_plays_on_silent")
    private val Prayer.reminderMinutes get() = intPreferencesKey("${name}_reminder_minutes")
    private val Prayer.iqamaReminder get() = booleanPreferencesKey("${name}_iqama_reminder")

    private companion object {
        val ADHAN_ANSWERED = booleanPreferencesKey("adhan_answered")
        val MUEZZIN = stringPreferencesKey("muezzin")
        val FAJR_MUEZZIN = stringPreferencesKey("fajr_muezzin")
        val VOLUME = floatPreferencesKey("volume")
    }
}
