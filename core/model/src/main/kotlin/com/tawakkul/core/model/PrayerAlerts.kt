package com.tawakkul.core.model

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

data class AlertSettings(
    val adhanAnswered: Boolean = false,
    val prayers: Map<Prayer, PrayerAlerts> = emptyMap(),
    val muezzin: Muezzin = Muezzin.Alafasy,
    val fajrMuezzin: Muezzin = Muezzin.Alafasy,
    val volume: Float = 1f,
) {
    val isOn: Boolean get() = prayers.values.any(PrayerAlerts::isOn)

    val isAudible: Boolean get() = prayers.values.any(PrayerAlerts::isAudible)

    fun alerts(prayer: Prayer): PrayerAlerts = prayers[prayer] ?: PrayerAlerts()

    fun muezzin(prayer: Prayer): Muezzin = if (prayer == Prayer.Fajr) fajrMuezzin else muezzin
}
