package com.tawakkul.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.tawakkul.core.datastore.di.AlertStore
import com.tawakkul.core.model.AlertProblem
import com.tawakkul.core.model.AlertSettings
import com.tawakkul.core.model.Countdown
import com.tawakkul.core.model.Muezzin
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.PrayerAlerts
import com.tawakkul.core.model.PrayerSound
import com.tawakkul.core.model.SilentMode
import java.io.IOException
import java.time.Instant
import javax.inject.Inject
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen

class AlertSettingsDataSource @Inject constructor(@param:AlertStore private val dataStore: DataStore<Preferences>) {
    val settings: Flow<AlertSettings> = dataStore.data
        .retryWhen { error, attempt ->
            (error is IOException).also { retry -> if (retry) delay(retryDelay(attempt)) }
        }
        .map { it.toSettings() }

    suspend fun update(change: (AlertSettings) -> AlertSettings) {
        dataStore.edit { it.write(change(it.toSettings())) }
    }

    private fun retryDelay(attempt: Long) =
        (FIRST_RETRY * (1 shl attempt.coerceAtMost(MAX_DOUBLINGS).toInt())).coerceAtMost(LONGEST_RETRY)

    private fun Preferences.toSettings() = AlertSettings(
        adhanAnswered = this[ADHAN_ANSWERED] ?: false,
        prayers = Prayer.entries.associateWith { alerts(it) },
        muezzin = this[MUEZZIN].toEntry(Muezzin.Alafasy),
        fajrMuezzin = this[FAJR_MUEZZIN].toEntry(Muezzin.Alafasy),
        volume = this[VOLUME] ?: 1f,
        silentMode = SilentMode(
            isOn = this[SILENT_MODE] ?: false,
            minutes = this[SILENT_MINUTES] ?: SilentMode.MINUTES,
            lastStart = this[SILENT_LAST_START]?.let(Instant::ofEpochMilli),
            lastPrayer = this[SILENT_LAST_PRAYER]?.let { name -> Prayer.entries.find { it.name == name } },
            until = this[SILENT_UNTIL]?.let(Instant::ofEpochMilli),
        ),
        countdown = Countdown(
            isOn = this[COUNTDOWN] ?: false,
            hiddenUntil = this[COUNTDOWN_HIDDEN_UNTIL]?.let(Instant::ofEpochMilli),
        ),
        hiddenProblems = this[HIDDEN_PROBLEMS].orEmpty()
            .mapNotNullTo(mutableSetOf()) { name -> AlertProblem.entries.find { it.name == name } },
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
        this[SILENT_MODE] = settings.silentMode.isOn
        this[SILENT_MINUTES] = settings.silentMode.minutes
        setOrRemove(SILENT_LAST_START, settings.silentMode.lastStart?.toEpochMilli())
        setOrRemove(SILENT_LAST_PRAYER, settings.silentMode.lastPrayer?.name)
        setOrRemove(SILENT_UNTIL, settings.silentMode.until?.toEpochMilli())
        this[COUNTDOWN] = settings.countdown.isOn
        setOrRemove(COUNTDOWN_HIDDEN_UNTIL, settings.countdown.hiddenUntil?.toEpochMilli())
        this[HIDDEN_PROBLEMS] = settings.hiddenProblems.mapTo(mutableSetOf()) { it.name }
        settings.prayers.forEach { (prayer, alerts) ->
            this[prayer.sound] = alerts.sound.name
            this[prayer.playsOnSilent] = alerts.playsOnSilent
            this[prayer.iqamaReminder] = alerts.iqamaReminder
            setOrRemove(prayer.reminderMinutes, alerts.reminderMinutes)
        }
    }

    private fun <T> MutablePreferences.setOrRemove(key: Preferences.Key<T>, value: T?) {
        if (value == null) remove(key) else this[key] = value
    }

    private val Prayer.sound get() = stringPreferencesKey("${name}_sound")
    private val Prayer.playsOnSilent get() = booleanPreferencesKey("${name}_plays_on_silent")
    private val Prayer.reminderMinutes get() = intPreferencesKey("${name}_reminder_minutes")
    private val Prayer.iqamaReminder get() = booleanPreferencesKey("${name}_iqama_reminder")

    private companion object {
        val FIRST_RETRY = 1.seconds
        val LONGEST_RETRY = 1.minutes
        const val MAX_DOUBLINGS = 6L
        val ADHAN_ANSWERED = booleanPreferencesKey("adhan_answered")
        val MUEZZIN = stringPreferencesKey("muezzin")
        val FAJR_MUEZZIN = stringPreferencesKey("fajr_muezzin")
        val VOLUME = floatPreferencesKey("volume")
        val SILENT_MODE = booleanPreferencesKey("silent_mode")
        val SILENT_MINUTES = intPreferencesKey("silent_minutes")
        val SILENT_LAST_START = longPreferencesKey("silent_last_start")
        val SILENT_LAST_PRAYER = stringPreferencesKey("silent_last_prayer")
        val SILENT_UNTIL = longPreferencesKey("silent_until")
        val COUNTDOWN = booleanPreferencesKey("countdown")
        val COUNTDOWN_HIDDEN_UNTIL = longPreferencesKey("countdown_hidden_until")
        val HIDDEN_PROBLEMS = stringSetPreferencesKey("hidden_problems")
    }
}
