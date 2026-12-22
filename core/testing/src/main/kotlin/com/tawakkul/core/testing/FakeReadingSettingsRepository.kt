package com.tawakkul.core.testing

import com.tawakkul.core.data.ReadingSettingsRepository
import com.tawakkul.core.model.LineSpacing
import com.tawakkul.core.model.PageColour
import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.model.ReadingView
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeReadingSettingsRepository(settings: ReadingSettings = ReadingSettings()) : ReadingSettingsRepository {
    val current = MutableStateFlow(settings)

    override val settings: Flow<ReadingSettings> = current

    override suspend fun setView(view: ReadingView) = current.update { it.copy(view = view) }

    override suspend fun setTextSize(size: Int) = current.update { it.copy(textSize = size) }

    override suspend fun setLineSpacing(spacing: LineSpacing) = current.update { it.copy(lineSpacing = spacing) }

    override suspend fun setPageNumbers(shown: Boolean) = current.update { it.copy(pageNumbers = shown) }

    override suspend fun setPageColour(colour: PageColour) = current.update { it.copy(pageColour = colour) }

    override suspend fun setKeepScreenOn(enabled: Boolean) = current.update { it.copy(keepScreenOn = enabled) }

    override suspend fun setVolumeKeysTurnPages(enabled: Boolean) =
        current.update { it.copy(volumeKeysTurnPages = enabled) }
}
