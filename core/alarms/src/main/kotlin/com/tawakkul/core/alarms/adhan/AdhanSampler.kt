package com.tawakkul.core.alarms.adhan

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.tawakkul.core.audio.MobileDataGate
import com.tawakkul.core.audio.RecitationPlayer
import com.tawakkul.core.audio.di.AudioScope
import com.tawakkul.core.data.AlertSettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

interface AdhanSampler {
    val playing: StateFlow<AdhanRecording?>

    fun play(recording: AdhanRecording)

    fun stop()

    fun setVolume(volume: Float)
}

@Singleton
internal class TakbirSampler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val files: AdhanFiles,
    private val settings: AlertSettingsRepository,
    private val recitations: RecitationPlayer,
    private val gate: MobileDataGate,
    @AudioScope private val scope: CoroutineScope,
) : AdhanSampler {
    private val sampled = MutableStateFlow<AdhanRecording?>(null)
    private var player: ExoPlayer? = null
    private var starting: Job? = null
    private var interrupted = false

    override val playing: StateFlow<AdhanRecording?> = sampled.asStateFlow()

    override fun play(recording: AdhanRecording) {
        starting?.cancel()
        starting = scope.launch {
            val saved = files.savedCopyOf(recording)
            if (saved == null && !gate.pass()) return@launch
            val volume = settings.settings.first().volume
            if (recitations.playback.value?.status?.isActive == true) {
                interrupted = true
                recitations.pause()
            }
            release()
            sampled.value = recording
            val source = saved?.let(Uri::fromFile) ?: recording.address.toUri()
            player = adhanPlayer(context, C.USAGE_MEDIA, source, listOf(recording.takbir), volume).apply {
                setHandleAudioBecomingNoisy(true)
                addListener(StopAtTheEnd())
            }
        }
    }

    override fun stop() {
        starting?.cancel()
        release()
        if (interrupted) recitations.resume()
        interrupted = false
    }

    override fun setVolume(volume: Float) {
        player?.volume = volume
    }

    private fun release() {
        sampled.value = null
        player?.release()
        player = null
    }

    private inner class StopAtTheEnd : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (!player.playWhenReady) interrupted = false
            val finished = player.playbackState == Player.STATE_ENDED || player.playerError != null
            if (finished || !player.playWhenReady) stop()
        }
    }
}
