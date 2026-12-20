package com.tawakkul.core.testing

import com.tawakkul.core.data.ReadingSettingsRepository
import com.tawakkul.core.model.PageColour
import com.tawakkul.core.model.ReadingSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeReadingSettingsRepository(settings: ReadingSettings = ReadingSettings()) : ReadingSettingsRepository {
    val current = MutableStateFlow(settings)

    override val settings: Flow<ReadingSettings> = current

    override suspend fun setPageColour(colour: PageColour) = current.update { it.copy(pageColour = colour) }

    override suspend fun setKeepScreenOn(enabled: Boolean) = current.update { it.copy(keepScreenOn = enabled) }

    override suspend fun setVolumeKeysTurnPages(enabled: Boolean) =
        current.update { it.copy(volumeKeysTurnPages = enabled) }
}
