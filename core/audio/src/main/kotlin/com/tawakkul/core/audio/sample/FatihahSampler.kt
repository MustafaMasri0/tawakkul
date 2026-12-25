package com.tawakkul.core.audio.sample

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.ExoPlayer
import com.tawakkul.core.audio.MobileDataGate
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.audio.RecitationPlayer
import com.tawakkul.core.audio.addressOf
import com.tawakkul.core.audio.di.AudioScope
import com.tawakkul.core.audio.di.SavedOrRemoteAudio
import com.tawakkul.core.audio.download.RecitationDownloads
import com.tawakkul.core.audio.forRecitation
import com.tawakkul.core.model.VerseKey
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

@OptIn(UnstableApi::class)
@Singleton
internal class FatihahSampler @Inject constructor(
    @ApplicationContext private val context: Context,
    @SavedOrRemoteAudio private val audio: DataSource.Factory,
    private val recitations: RecitationPlayer,
    private val downloads: RecitationDownloads,
    private val gate: MobileDataGate,
    @AudioScope private val scope: CoroutineScope,
) : RecitationSampler {
    private val sampled = MutableStateFlow<Recitation?>(null)
    private var player: ExoPlayer? = null
    private var starting: Job? = null
    private var interrupted = false

    override val playing: StateFlow<Recitation?> = sampled.asStateFlow()

    override fun play(recitation: Recitation) {
        starting?.cancel()
        starting = scope.launch {
            if (!downloads.downloads.first().isSaved(recitation, FATIHAH) && !gate.pass()) return@launch
            if (recitations.playback.value?.status?.isActive == true) {
                interrupted = true
                recitations.pause()
            }
            release()
            sampled.value = recitation
            player = ExoPlayer.Builder(context).forRecitation(context, audio).build().apply {
                addListener(StopAtTheEnd())
                setMediaItems(
                    (1..SAMPLE_VERSES).map { MediaItem.fromUri(recitation.addressOf(VerseKey(FATIHAH, it))) },
                )
                prepare()
                play()
            }
        }
    }

    override fun stop() {
        starting?.cancel()
        release()
        if (interrupted) recitations.resume()
        interrupted = false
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

    private companion object {
        const val FATIHAH = 1
        const val SAMPLE_VERSES = 4
    }
}
