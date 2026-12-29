package com.tawakkul.core.testing

import com.tawakkul.core.data.AdhkarSettingsRepository
import com.tawakkul.core.model.AdhkarSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeAdhkarSettingsRepository(settings: AdhkarSettings = AdhkarSettings()) : AdhkarSettingsRepository {
    override val settings = MutableStateFlow(settings)

    override suspend fun update(change: (AdhkarSettings) -> AdhkarSettings) = settings.update(change)
}
