package com.tawakkul.core.data

import com.tawakkul.core.model.VersePause
import kotlinx.coroutines.flow.Flow

interface ListeningSettingsRepository {
    val mobileDataAllowed: Flow<Boolean>

    val playbackSpeed: Flow<Float>

    val versePause: Flow<VersePause>

    suspend fun allowMobileData()

    suspend fun setPlaybackSpeed(speed: Float)

    suspend fun setVersePause(pause: VersePause)
}
