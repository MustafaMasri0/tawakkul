package com.tawakkul.core.testing

import com.tawakkul.core.alarms.adhan.AdhanDownloads
import com.tawakkul.core.alarms.adhan.AdhanRecording
import com.tawakkul.core.alarms.adhan.AdhanSample
import com.tawakkul.core.alarms.adhan.AdhanSampler
import kotlinx.coroutines.flow.MutableStateFlow

class FakeAdhanDownloads(saved: Set<AdhanRecording> = AdhanRecording.entries.toSet()) : AdhanDownloads {
    override val saved = MutableStateFlow(saved)

    override val failed = MutableStateFlow(emptySet<AdhanRecording>())

    override fun isSaved(recording: AdhanRecording): Boolean = recording in saved.value

    override suspend fun keepReady() = Unit
}

class FakeAdhanSampler : AdhanSampler {
    override val sample = MutableStateFlow(AdhanSample())

    var volume: Float? = null
        private set

    override fun play(recording: AdhanRecording) {
        sample.value = AdhanSample(playing = recording)
    }

    override fun stop() {
        sample.value = AdhanSample()
    }

    override fun setVolume(volume: Float) {
        this.volume = volume
    }
}
