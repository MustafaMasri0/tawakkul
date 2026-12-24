package com.tawakkul.core.testing

import com.tawakkul.core.data.ListeningSettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow

class FakeListeningSettingsRepository(allowed: Boolean = false) : ListeningSettingsRepository {
    override val mobileDataAllowed = MutableStateFlow(allowed)

    override suspend fun allowMobileData() {
        mobileDataAllowed.value = true
    }
}
