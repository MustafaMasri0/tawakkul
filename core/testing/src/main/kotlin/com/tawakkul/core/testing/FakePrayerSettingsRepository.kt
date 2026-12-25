package com.tawakkul.core.testing

import com.tawakkul.core.data.PrayerSettingsRepository
import com.tawakkul.core.prayertimes.PrayerSettings
import kotlinx.coroutines.flow.MutableStateFlow

class FakePrayerSettingsRepository(settings: PrayerSettings = PrayerSettings()) : PrayerSettingsRepository {
    override val settings = MutableStateFlow(settings)

    override suspend fun update(change: (PrayerSettings) -> PrayerSettings) {
        settings.value = change(settings.value)
    }
}
