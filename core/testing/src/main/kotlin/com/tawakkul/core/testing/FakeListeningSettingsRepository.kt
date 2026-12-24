package com.tawakkul.core.testing

import com.tawakkul.core.data.ListeningSettingsRepository
import com.tawakkul.core.model.PlaybackSpeed
import com.tawakkul.core.model.VersePause
import kotlinx.coroutines.flow.MutableStateFlow

class FakeListeningSettingsRepository(allowed: Boolean = false) : ListeningSettingsRepository {
    override val mobileDataAllowed = MutableStateFlow(allowed)

    override val playbackSpeed = MutableStateFlow(PlaybackSpeed.NORMAL)

    override val versePause = MutableStateFlow(VersePause.None)

    override suspend fun allowMobileData() {
        mobileDataAllowed.value = true
    }

    override suspend fun setPlaybackSpeed(speed: Float) {
        playbackSpeed.value = speed
    }

    override suspend fun setVersePause(pause: VersePause) {
        versePause.value = pause
    }
}
