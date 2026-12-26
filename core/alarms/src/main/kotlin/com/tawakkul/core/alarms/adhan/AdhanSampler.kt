package com.tawakkul.core.alarms.adhan

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.ExoPlayer
import com.tawakkul.core.audio.MobileDataGate
import com.tawakkul.core.audio.RecitationPlayer
import com.tawakkul.core.audio.di.AudioScope
import com.tawakkul.core.audio.di.RemoteAudio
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdhanSample(
    val playing: AdhanRecording? = null,
    val isLoading: Boolean = false,
    val failed: AdhanRecording? = null,
)

interface AdhanSampler {
    val sample: StateFlow<AdhanSample>

    fun play(recording: AdhanRecording)

    fun stop()

    fun setVolume(volume: Float)
}

@Singleton
@OptIn(UnstableApi::class)
@Suppress("LongParameterList")
internal class TakbirSampler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val files: AdhanFiles,
    private val settings: AlertSettingsRepository,
    private val recitations: RecitationPlayer,
    private val gate: MobileDataGate,
    @RemoteAudio private val remote: DataSource.Factory,
    @AudioScope private val scope: CoroutineScope,
) : AdhanSampler {
    private val sampled = MutableStateFlow(AdhanSample())
    private var player: ExoPlayer? = null
    private var starting: Job? = null
    private var interrupted = false

    override val sample: StateFlow<AdhanSample> = sampled.asStateFlow()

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
            start(recording, saved?.let { listOf(Uri.fromFile(it)) } ?: recording.addresses.map(String::toUri), volume)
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

    private fun start(recording: AdhanRecording, sources: List<Uri>, volume: Float) {
        release()
        sampled.value = AdhanSample(playing = recording, isLoading = sources.first().scheme != "file")
        player = adhanPlayer(
            context = context,
            usage = C.USAGE_MEDIA,
            source = sources.first(),
            parts = listOf(recording.takbir),
            loudness = volume,
            remote = remote,
        ).apply {
            setHandleAudioBecomingNoisy(true)
            addListener(SampleListener(recording, sources.drop(1)))
        }
    }

    private fun release() {
        sampled.value = AdhanSample()
        player?.release()
        player = null
    }

    private inner class SampleListener(private val recording: AdhanRecording, private val otherSources: List<Uri>) :
        Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            val takenOver = !player.playWhenReady ||
                player.playbackSuppressionReason != Player.PLAYBACK_SUPPRESSION_REASON_NONE
            if (takenOver) interrupted = false
            when {
                player.playerError != null && otherSources.isNotEmpty() ->
                    start(recording, otherSources, player.volume)

                player.playerError != null -> {
                    stop()
                    sampled.value = AdhanSample(failed = recording)
                }

                player.playbackState == Player.STATE_ENDED || takenOver -> stop()

                else -> sampled.update { it.copy(isLoading = player.playbackState == Player.STATE_BUFFERING) }
            }
        }
    }
}
