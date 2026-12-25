package com.tawakkul.core.data

import com.tawakkul.core.datastore.PrayerSettingsDataSource
import com.tawakkul.core.prayertimes.PrayerSettings
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

internal class OfflinePrayerSettingsRepository @Inject constructor(private val dataSource: PrayerSettingsDataSource) :
    PrayerSettingsRepository {
    override val settings: Flow<PrayerSettings> = dataSource.settings

    override suspend fun update(change: (PrayerSettings) -> PrayerSettings) =
        withContext(NonCancellable) { saveIfPossible(TAG) { dataSource.update(change) } }

    private companion object {
        const val TAG = "PrayerSettings"
    }
}
