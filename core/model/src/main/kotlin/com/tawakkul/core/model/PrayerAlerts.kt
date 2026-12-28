package com.tawakkul.core.model

import java.time.Instant

enum class PrayerSound { Off, Silent, Short, Adhan }

enum class Muezzin { Alafasy, AliMulla }

data class PrayerAlerts(
    val sound: PrayerSound = PrayerSound.Off,
    val playsOnSilent: Boolean = false,
    val reminderMinutes: Int? = null,
    val iqamaReminder: Boolean = false,
) {
    val isAudible: Boolean get() = sound == PrayerSound.Short || sound == PrayerSound.Adhan

    val isOn: Boolean get() = sound != PrayerSound.Off || reminderMinutes != null || iqamaReminder

    companion object {
        const val REMINDER_MINUTES = 15
        const val REMINDER_STEP = 5
        val ReminderRange = REMINDER_STEP..60
    }
}

data class SilentMode(
    val isOn: Boolean = false,
    val minutes: Int = MINUTES,
    val lastStart: Instant? = null,
    val lastPrayer: Prayer? = null,
    val until: Instant? = null,
) {
    companion object {
        const val MINUTES = 20
        const val STEP = 5
        val Range = 2 * STEP..60
    }
}

data class Countdown(val isOn: Boolean = false, val hiddenUntil: Instant? = null)

enum class AlertProblem {
    NoneOn,
    City,
    Notifications,
    SomeNotifications,
    Battery,
    ExactAlarms,
    Clock,
    AlarmVolume,
    Missed,
}

data class AlertSettings(
    val adhanAnswered: Boolean = false,
    val prayers: Map<Prayer, PrayerAlerts> = emptyMap(),
    val muezzin: Muezzin = Muezzin.Alafasy,
    val fajrMuezzin: Muezzin = Muezzin.Alafasy,
    val volume: Float = 1f,
    val silentMode: SilentMode = SilentMode(),
    val countdown: Countdown = Countdown(),
) {
    val isOn: Boolean get() = prayers.values.any(PrayerAlerts::isOn)

    val isAudible: Boolean get() = prayers.values.any(PrayerAlerts::isAudible)

    fun alerts(prayer: Prayer): PrayerAlerts = prayers[prayer] ?: PrayerAlerts()

    fun muezzin(prayer: Prayer): Muezzin = if (prayer == Prayer.Fajr) fajrMuezzin else muezzin
}
