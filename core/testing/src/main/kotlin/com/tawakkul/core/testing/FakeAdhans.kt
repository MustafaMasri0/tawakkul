package com.tawakkul.core.testing

import com.tawakkul.core.alarms.adhan.AdhanDownloads
import com.tawakkul.core.alarms.adhan.AdhanRecording
import com.tawakkul.core.alarms.adhan.AdhanSampler
import com.tawakkul.core.model.AlertSettings
import kotlinx.coroutines.flow.MutableStateFlow

class FakeAdhanDownloads(saved: Set<AdhanRecording> = AdhanRecording.entries.toSet()) : AdhanDownloads {
    override val saved = MutableStateFlow(saved)

    val asked = mutableListOf<AlertSettings>()

    override fun isSaved(recording: AdhanRecording): Boolean = recording in saved.value

    override fun keepReady(settings: AlertSettings) {
        asked += settings
    }
}

class FakeAdhanSampler : AdhanSampler {
    override val playing = MutableStateFlow<AdhanRecording?>(null)

    var volume: Float? = null
        private set

    override fun play(recording: AdhanRecording) {
        playing.value = recording
    }

    override fun stop() {
        playing.value = null
    }

    override fun setVolume(volume: Float) {
        this.volume = volume
    }
}
