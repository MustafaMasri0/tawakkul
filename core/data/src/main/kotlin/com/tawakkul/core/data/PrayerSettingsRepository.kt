package com.tawakkul.core.data

import com.tawakkul.core.prayertimes.PrayerSettings
import kotlinx.coroutines.flow.Flow

interface PrayerSettingsRepository {
    val settings: Flow<PrayerSettings>

    suspend fun update(change: (PrayerSettings) -> PrayerSettings)
}
