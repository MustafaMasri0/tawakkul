package com.tawakkul.core.testing

import com.tawakkul.core.data.ListeningSettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow

class FakeListeningSettingsRepository(allowed: Boolean = false) : ListeningSettingsRepository {
    override val mobileDataAllowed = MutableStateFlow(allowed)

    override val reciter = MutableStateFlow<String?>(null)

    override val downloadsOnMobileData = MutableStateFlow(false)

    override suspend fun allowMobileData() {
        mobileDataAllowed.value = true
    }

    override suspend fun setReciter(reciter: String) {
        this.reciter.value = reciter
    }

    override suspend fun setDownloadsOnMobileData(allowed: Boolean) {
        downloadsOnMobileData.value = allowed
    }
}
