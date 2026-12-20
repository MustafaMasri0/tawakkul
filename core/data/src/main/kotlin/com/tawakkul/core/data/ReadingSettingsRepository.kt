package com.tawakkul.core.data

import com.tawakkul.core.model.PageColour
import com.tawakkul.core.model.ReadingSettings
import kotlinx.coroutines.flow.Flow

interface ReadingSettingsRepository {
    val settings: Flow<ReadingSettings>

    suspend fun setPageColour(colour: PageColour)

    suspend fun setKeepScreenOn(enabled: Boolean)

    suspend fun setVolumeKeysTurnPages(enabled: Boolean)
}
