package com.tawakkul.core.data

import kotlinx.coroutines.flow.Flow

interface ListeningSettingsRepository {
    val mobileDataAllowed: Flow<Boolean>

    suspend fun allowMobileData()
}
