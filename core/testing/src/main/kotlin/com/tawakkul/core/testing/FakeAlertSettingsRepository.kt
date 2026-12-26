package com.tawakkul.core.testing

import com.tawakkul.core.data.AlertSettingsRepository
import com.tawakkul.core.model.AlertSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeAlertSettingsRepository(settings: AlertSettings = AlertSettings()) : AlertSettingsRepository {
    override val settings = MutableStateFlow(settings)
    var refusesSaves = false

    override suspend fun update(change: (AlertSettings) -> AlertSettings): Boolean {
        if (!refusesSaves) settings.update(change)
        return !refusesSaves
    }
}
