package com.tawakkul.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.tawakkul.core.datastore.di.PrayerSettingsStore
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.prayertimes.AsrRule
import com.tawakkul.core.prayertimes.CalculationMethod
import com.tawakkul.core.prayertimes.FarNorthRule
import com.tawakkul.core.prayertimes.PrayerSettings
import java.io.IOException
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class PrayerSettingsDataSource @Inject constructor(
    @param:PrayerSettingsStore private val dataStore: DataStore<Preferences>,
) {
    val settings: Flow<PrayerSettings> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { it.toSettings() }

    suspend fun update(change: (PrayerSettings) -> PrayerSettings) {
        dataStore.edit { it.write(change(it.toSettings())) }
    }

    private fun Preferences.toSettings() = PrayerSettings(
        method = entry<CalculationMethod>(METHOD),
        asr = entry<AsrRule>(ASR),
        farNorth = entry<FarNorthRule>(FAR_NORTH),
        minutes = byPrayer(ADHAN_MINUTES),
        hijriDays = this[HIJRI_DAYS] ?: 0,
        mosqueIqama = byPrayer(MOSQUE_IQAMA),
        mosqueKhutbah = this[MOSQUE_KHUTBAH]?.let { LocalTime.ofSecondOfDay(it * SECONDS_PER_MINUTE) },
    )

    private fun MutablePreferences.write(settings: PrayerSettings) {
        put(METHOD, settings.method?.name)
        put(ASR, settings.asr?.name)
        put(FAR_NORTH, settings.farNorth?.name)
        put(HIJRI_DAYS, settings.hijriDays)
        put(MOSQUE_KHUTBAH, settings.mosqueKhutbah?.run { toSecondOfDay() / SECONDS_PER_MINUTE.toInt() })
        Prayer.entries.forEach {
            put(ADHAN_MINUTES.getValue(it), settings.minutes[it])
            put(MOSQUE_IQAMA.getValue(it), settings.mosqueIqama[it])
        }
    }

    private fun <T : Any> MutablePreferences.put(key: Preferences.Key<T>, value: T?) {
        if (value == null) remove(key) else this[key] = value
    }

    private fun Preferences.byPrayer(keys: Map<Prayer, Preferences.Key<Int>>): Map<Prayer, Int> =
        keys.mapNotNull { (prayer, key) -> this[key]?.let { prayer to it } }.toMap()

    private inline fun <reified T : Enum<T>> Preferences.entry(key: Preferences.Key<String>): T? =
        enumValues<T>().find { it.name == this[key] }

    private companion object {
        const val SECONDS_PER_MINUTE = 60L
        val METHOD = stringPreferencesKey("method")
        val ASR = stringPreferencesKey("asr")
        val FAR_NORTH = stringPreferencesKey("far_north")
        val HIJRI_DAYS = intPreferencesKey("hijri_days")
        val MOSQUE_KHUTBAH = intPreferencesKey("mosque_khutbah")
        val ADHAN_MINUTES = keys("adhan_minutes")
        val MOSQUE_IQAMA = keys("mosque_iqama")

        fun keys(setting: String) = Prayer.entries.associateWith { intPreferencesKey("${setting}_${it.name}") }
    }
}
