package com.tawakkul.core.data

import com.tawakkul.core.datastore.AlertSettingsDataSource
import com.tawakkul.core.model.AlertSettings
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.PrayerAlerts
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

interface AlertSettingsRepository {
    val settings: Flow<AlertSettings>

    suspend fun update(change: (AlertSettings) -> AlertSettings): Boolean
}

suspend fun AlertSettingsRepository.updatePrayer(prayer: Prayer, change: (PrayerAlerts) -> PrayerAlerts) =
    update { it.copy(prayers = it.prayers + (prayer to change(it.alerts(prayer)))) }

internal class OfflineAlertSettingsRepository @Inject constructor(private val dataSource: AlertSettingsDataSource) :
    AlertSettingsRepository {
    override val settings: Flow<AlertSettings> = dataSource.settings

    override suspend fun update(change: (AlertSettings) -> AlertSettings) =
        withContext(NonCancellable) { savedIfPossible(TAG) { dataSource.update(change) } }

    private companion object {
        const val TAG = "AlertSettings"
    }
}
