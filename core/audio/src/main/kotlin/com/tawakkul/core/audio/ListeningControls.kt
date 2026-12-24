package com.tawakkul.core.audio

import com.tawakkul.core.audio.di.AudioScope
import com.tawakkul.core.data.ListeningSettingsRepository
import com.tawakkul.core.model.PlaybackSpeed
import com.tawakkul.core.model.VersePause
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ListeningOptions(
    val verseTimes: Int = 1,
    val rangeTimes: Int = 1,
    val pause: VersePause = VersePause.None,
    val speed: Float = PlaybackSpeed.NORMAL,
)

object Repeats {
    const val MAX = 10
    const val ENDLESS = Int.MAX_VALUE
}

@Singleton
class ListeningControls @Inject constructor(
    private val settings: ListeningSettingsRepository,
    @AudioScope private val scope: CoroutineScope,
) {
    private val chosen = MutableStateFlow<ListeningOptions?>(null)

    val options: Flow<ListeningOptions> = chosen.filterNotNull()

    init {
        scope.launch {
            chosen.value = ListeningOptions(pause = settings.versePause.first(), speed = settings.playbackSpeed.first())
        }
    }

    fun repeatVerse(times: Int) = change { it.copy(verseTimes = times) }

    fun repeatRange(times: Int) = change { it.copy(rangeTimes = times) }

    fun pauseBetweenVerses(pause: VersePause) {
        change { it.copy(pause = pause) }
        scope.launch { settings.setVersePause(pause) }
    }

    fun playAt(speed: Float) {
        change { it.copy(speed = speed) }
        scope.launch { settings.setPlaybackSpeed(speed) }
    }

    internal fun forgetRepeats() = change { it.copy(verseTimes = 1, rangeTimes = 1) }

    private fun change(edit: (ListeningOptions) -> ListeningOptions) = chosen.update { it?.let(edit) }
}
