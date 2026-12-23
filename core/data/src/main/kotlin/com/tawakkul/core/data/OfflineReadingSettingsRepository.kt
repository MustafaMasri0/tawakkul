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

    override suspend fun setView(view: ReadingView) = saveIfPossible(TAG) { dataSource.setView(view) }

    override suspend fun setTextSize(size: Int) = saveIfPossible(TAG) { dataSource.setTextSize(size) }

    override suspend fun setLineSpacing(spacing: LineSpacing) = saveIfPossible(TAG) {
        dataSource.setLineSpacing(spacing)
    }

    override suspend fun setPageNumbers(shown: Boolean) = saveIfPossible(TAG) { dataSource.setPageNumbers(shown) }

    override suspend fun setPageColour(colour: PageColour) = saveIfPossible(TAG) { dataSource.setPageColour(colour) }

    override suspend fun setKeepScreenOn(enabled: Boolean) = saveIfPossible(TAG) { dataSource.setKeepScreenOn(enabled) }

    override suspend fun setVolumeKeysTurnPages(enabled: Boolean) = saveIfPossible(TAG) {
        dataSource.setVolumeKeysTurnPages(enabled)
    }

    private companion object {
        const val TAG = "ReadingSettings"
    }
}
