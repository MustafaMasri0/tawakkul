package com.tawakkul.core.data

import com.tawakkul.core.datastore.AdhkarSettingsDataSource
import com.tawakkul.core.model.AdhkarSettings
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

interface AdhkarSettingsRepository {
    val settings: Flow<AdhkarSettings>

    suspend fun update(change: (AdhkarSettings) -> AdhkarSettings)
}

internal class OfflineAdhkarSettingsRepository @Inject constructor(private val dataSource: AdhkarSettingsDataSource) :
    AdhkarSettingsRepository {
    override val settings: Flow<AdhkarSettings> = dataSource.settings

    override suspend fun update(change: (AdhkarSettings) -> AdhkarSettings) =
        saveIfPossible(TAG) { dataSource.update(change) }

    private companion object {
        const val TAG = "AdhkarSettings"
    }
}
