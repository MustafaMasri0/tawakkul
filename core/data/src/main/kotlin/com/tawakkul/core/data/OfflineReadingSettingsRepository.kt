package com.tawakkul.core.data

import com.tawakkul.core.datastore.ReadingSettingsDataSource
import com.tawakkul.core.model.LineSpacing
import com.tawakkul.core.model.PageColour
import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.model.ReadingView
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

internal class OfflineReadingSettingsRepository @Inject constructor(private val dataSource: ReadingSettingsDataSource) :
    ReadingSettingsRepository {
    override val settings: Flow<ReadingSettings> = dataSource.settings

    override suspend fun setView(view: ReadingView) = dataSource.setView(view)

    override suspend fun setTextSize(size: Int) = dataSource.setTextSize(size)

    override suspend fun setLineSpacing(spacing: LineSpacing) = dataSource.setLineSpacing(spacing)

    override suspend fun setPageNumbers(shown: Boolean) = dataSource.setPageNumbers(shown)

    override suspend fun setPageColour(colour: PageColour) = dataSource.setPageColour(colour)

    override suspend fun setKeepScreenOn(enabled: Boolean) = dataSource.setKeepScreenOn(enabled)

    override suspend fun setVolumeKeysTurnPages(enabled: Boolean) = dataSource.setVolumeKeysTurnPages(enabled)
}
