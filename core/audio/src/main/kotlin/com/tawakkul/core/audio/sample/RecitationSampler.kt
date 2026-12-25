package com.tawakkul.core.audio.sample

import com.tawakkul.core.audio.Recitation
import kotlinx.coroutines.flow.StateFlow

interface RecitationSampler {
    val playing: StateFlow<Recitation?>

    fun play(recitation: Recitation)

    fun stop()
}
