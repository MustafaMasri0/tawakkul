package com.tawakkul.core.data

import com.tawakkul.core.datastore.ReadingSettingsDataSource
import com.tawakkul.core.model.PageColour
import com.tawakkul.core.model.ReadingSettings
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

internal class OfflineReadingSettingsRepository @Inject constructor(private val dataSource: ReadingSettingsDataSource) :
    ReadingSettingsRepository {
    override val settings: Flow<ReadingSettings> = dataSource.settings

    override suspend fun setPageColour(colour: PageColour) = dataSource.setPageColour(colour)

    override suspend fun setKeepScreenOn(enabled: Boolean) = dataSource.setKeepScreenOn(enabled)

    override suspend fun setVolumeKeysTurnPages(enabled: Boolean) = dataSource.setVolumeKeysTurnPages(enabled)
}
