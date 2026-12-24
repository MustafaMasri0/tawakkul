package com.tawakkul.core.data

import kotlinx.coroutines.flow.Flow

interface ListeningSettingsRepository {
    val mobileDataAllowed: Flow<Boolean>

    val reciter: Flow<String?>

    val downloadsOnMobileData: Flow<Boolean>

    suspend fun allowMobileData()

    suspend fun setReciter(reciter: String)

    suspend fun setDownloadsOnMobileData(allowed: Boolean)
}
