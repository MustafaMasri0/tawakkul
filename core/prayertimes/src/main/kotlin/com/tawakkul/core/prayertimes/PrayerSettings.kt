package com.tawakkul.core.prayertimes

import com.tawakkul.core.model.Prayer
import java.time.LocalTime

data class PrayerSettings(
    val method: CalculationMethod? = null,
    val asr: AsrRule? = null,
    val farNorth: FarNorthRule? = null,
    val minutes: Map<Prayer, Int> = emptyMap(),
    val hijriDays: Int = 0,
    val mosqueIqama: Map<Prayer, Int> = emptyMap(),
    val mosqueKhutbah: LocalTime? = null,
) {
    fun calculationIn(country: String): Calculation {
        val usual = Calculation.forCountry(country)
        return Calculation(
            method = method ?: usual.method,
            asr = asr ?: usual.asr,
            farNorth = farNorth,
            minutes = minutes,
            hijriDays = hijriDays,
        )
    }

    fun moveAdhan(prayer: Prayer, by: Int): PrayerSettings {
        val moved = ((minutes[prayer] ?: 0) + by).coerceIn(AdhanMinutes)
        return copy(minutes = if (moved == 0) minutes - prayer else minutes + (prayer to moved))
    }

    fun moveHijri(by: Int): PrayerSettings = copy(hijriDays = (hijriDays + by).coerceIn(HijriDays))

    fun withMosqueIqama(prayer: Prayer, after: Int?): PrayerSettings = copy(
        mosqueIqama = if (after == null) {
            mosqueIqama - prayer
        } else {
            mosqueIqama + (prayer to after.coerceIn(IqamaMinutes))
        },
    )

    companion object {
        val AdhanMinutes = -30..30
        val HijriDays = -2..2
        val IqamaMinutes = 0..60
    }
}
