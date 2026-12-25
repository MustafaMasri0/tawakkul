package com.tawakkul.core.testing

import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.audio.sample.RecitationSampler
import kotlinx.coroutines.flow.MutableStateFlow

class FakeRecitationSampler : RecitationSampler {
    override val playing = MutableStateFlow<Recitation?>(null)

    override fun play(recitation: Recitation) {
        playing.value = recitation
    }

    override fun stop() {
        playing.value = null
    }
}
