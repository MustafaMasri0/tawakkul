package com.tawakkul.core.data

import com.tawakkul.core.model.VersePause
import kotlinx.coroutines.flow.Flow

interface ListeningSettingsRepository {
    val mobileDataAllowed: Flow<Boolean>

    val reciter: Flow<String?>

    val downloadsOnMobileData: Flow<Boolean>

    val playbackSpeed: Flow<Float>

    val versePause: Flow<VersePause>

    val wordHighlight: Flow<Boolean>

    suspend fun allowMobileData()

    suspend fun setReciter(reciter: String)

    suspend fun setDownloadsOnMobileData(allowed: Boolean)

    suspend fun setPlaybackSpeed(speed: Float)

    suspend fun setVersePause(pause: VersePause)

    suspend fun setWordHighlight(shown: Boolean)
}
