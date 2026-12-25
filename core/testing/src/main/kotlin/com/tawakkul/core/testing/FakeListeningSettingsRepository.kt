package com.tawakkul.core.testing

import com.tawakkul.core.data.ListeningSettingsRepository
import com.tawakkul.core.model.PlaybackSpeed
import com.tawakkul.core.model.VersePause
import kotlinx.coroutines.flow.MutableStateFlow

class FakeListeningSettingsRepository(allowed: Boolean = false) : ListeningSettingsRepository {
    override val mobileDataAllowed = MutableStateFlow(allowed)

    override val reciter = MutableStateFlow<String?>(null)

    override val downloadsOnMobileData = MutableStateFlow(false)

    override val playbackSpeed = MutableStateFlow(PlaybackSpeed.NORMAL)

    override val versePause = MutableStateFlow(VersePause.None)

    override val wordHighlight = MutableStateFlow(true)

    override suspend fun allowMobileData() {
        mobileDataAllowed.value = true
    }

    override suspend fun setReciter(reciter: String) {
        this.reciter.value = reciter
    }

    override suspend fun setDownloadsOnMobileData(allowed: Boolean) {
        downloadsOnMobileData.value = allowed
    }

    override suspend fun setPlaybackSpeed(speed: Float) {
        playbackSpeed.value = speed
    }

    override suspend fun setVersePause(pause: VersePause) {
        versePause.value = pause
    }

    override suspend fun setWordHighlight(shown: Boolean) {
        wordHighlight.value = shown
    }
}
