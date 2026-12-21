package com.tawakkul.core.data

import com.tawakkul.core.model.LineSpacing
import com.tawakkul.core.model.PageColour
import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.model.ReadingView
import kotlinx.coroutines.flow.Flow

interface ReadingSettingsRepository {
    val settings: Flow<ReadingSettings>

    suspend fun setView(view: ReadingView)

    suspend fun setTextSize(size: Int)

    suspend fun setLineSpacing(spacing: LineSpacing)

    suspend fun setPageNumbers(shown: Boolean)

    suspend fun setPageColour(colour: PageColour)

    suspend fun setKeepScreenOn(enabled: Boolean)

    suspend fun setVolumeKeysTurnPages(enabled: Boolean)
}
