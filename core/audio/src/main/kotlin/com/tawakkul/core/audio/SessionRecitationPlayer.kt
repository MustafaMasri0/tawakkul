package com.tawakkul.core.audio

import android.os.SystemClock
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.tawakkul.core.audio.di.AudioScope
import com.tawakkul.core.audio.download.Downloads
import com.tawakkul.core.audio.download.RecitationDownloads
import com.tawakkul.core.model.VerseKey
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("TooManyFunctions")
@Singleton
internal class SessionRecitationPlayer @Inject constructor(
    private val connection: PlayerConnection,
    private val passages: Passages,
    private val gate: MobileDataGate,
    private val network: NetworkMonitor,
    private val reciters: ReciterChoice,
    private val downloads: RecitationDownloads,
    @AudioScope private val scope: CoroutineScope,
) : RecitationPlayer {
    private val current = MutableStateFlow<Playback?>(null)
    private val jumps = MutableStateFlow(0)
    private var player: Player? = null
    private var starting: Job? = null
    private var returning: Job? = null
    private var resting = false

    override val playback: StateFlow<Playback?> = current
        .flatMapLatest { if (it?.status == PlaybackStatus.Buffering) buffering(it) else flowOf(it) }
        .stateIn(scope, SharingStarted.Eagerly, null)

    override val progress: Flow<RecitationProgress> = flow {
        val position = SteadyPosition()
        var lastJump = jumps.value
        emitAll(
            combine(current, jumps, ::Pair).transformLatest { (playback, jump) ->
                if (playback == null) {
                    position.reset()
                    return@transformLatest
                }
                if (jump != lastJump) position.reset()
                lastJump = jump
                emit(playback.progress(position))
                while (playback.status == PlaybackStatus.Playing) {
                    delay(playback.passage.tick())
                    emit(playback.progress(position))
                }
            },
        )
    }

    private val events = object : Player.Listener {
        private var jumped = false

        override fun onPositionDiscontinuity(old: Player.PositionInfo, new: Player.PositionInfo, reason: Int) {
            if (reason in Jumps) jumped = true
        }

        override fun onEvents(player: Player, events: Player.Events) {
            val passage = current.value?.passage ?: return
            if (player.playbackState != Player.STATE_IDLE) resting = false
            if (player.hasEnded() && !resting) {
                finish()
            } else {
                current.value = Playback(passage, player.currentMediaItemIndex, player.status())
                if (jumped) jumps.update { it + 1 }
            }
            jumped = false
        }
    }

    init {
        scope.launch { reciters.recitation.collect(::changeTo) }
        scope.launch {
            combine(gate.blocked, current, downloads.downloads) { blocked, playback, downloads ->
                blocked && playback?.status?.isActive == true && !downloads.has(playback.passage)
            }
                .distinctUntilChanged()
                .filter { it }
                .collect {
                    player?.pause()
                    returnWhenAllowed()
                }
        }
    }

    override suspend fun passage(from: VerseKey, to: VerseKey): RecitedPassage =
        passages.passage(from, to, reciters.recitation.first())

    override fun play(from: VerseKey, to: VerseKey?) {
        starting?.cancel()
        starting = scope.launch {
            val passage = passages.passage(from, to, reciters.recitation.first())
            if (!mayPlay(passage)) return@launch
            current.value = Playback(passage, 0, PlaybackStatus.Buffering)
            connected().run {
                setMediaItems(latestItems(passage))
                prepare()
                play()
            }
        }
    }

    override fun pause() {
        starting?.cancel()
        returning?.cancel()
        player?.pause() ?: finish()
    }

    override fun resume() {
        starting?.cancel()
        starting = scope.launch { continuePlaying() }
    }

    override fun next() {
        player?.seekToNextMediaItem()
    }

    override fun previous() {
        player?.seekToPrevious()
    }

    override fun seekTo(position: Long) {
        val index = current.value?.passage?.nearestTo(position) ?: return
        player?.seekTo(index, 0L)
    }

    private fun returnWhenAllowed() {
        if (returning?.isActive == true) return
        returning = scope.launch { continuePlaying() }
    }

    private suspend fun continuePlaying() {
        val passage = current.value?.passage ?: return
        if (mayPlay(passage)) player?.keepPlaying()
    }

    private suspend fun latestItems(passage: RecitedPassage): List<MediaItem> {
        val latest = current.value?.passage ?: passage
        val items = passages.mediaItems(latest)
        val changed = current.value?.passage?.let { it != latest } == true
        return if (changed) latestItems(latest) else items
    }

    private suspend fun mayPlay(passage: RecitedPassage) = downloads.downloads.first().has(passage) || gate.pass()

    private suspend fun changeTo(recitation: Recitation) {
        val before = current.value?.passage?.takeIf { it.recitation != recitation } ?: return
        val passage = passages.passage(before.parts.first().verse, before.parts.last().verse, recitation)
        val items = passages.mediaItems(passage)
        val playing = current.value?.takeIf { it.passage === before } ?: return
        current.value = playing.copy(passage = passage)
        val rests = !playing.status.isActive && gate.blocked.first() && !downloads.downloads.first().has(passage)
        player?.run {
            resting = rests
            if (rests) stop()
            setMediaItems(items, playing.index, 0L)
            if (!rests) prepare()
        }
    }

    private suspend fun connected(): Player = player ?: connection.connect(onLost = ::finish).also {
        player = it
        it.addListener(events)
    }

    private fun finish() {
        returning?.cancel()
        current.value = null
        player?.removeListener(events)
        player?.clearMediaItems()
        player = null
        connection.release()
    }

    private fun buffering(playback: Playback): Flow<Playback> = combine(
        network.connection,
        downloads.downloads.map { it.has(playback.passage) }.distinctUntilChanged(),
        ::Pair,
    ).transformLatest { (connection, saved) ->
        if (connection != Connection.Offline || saved) {
            emit(playback)
            delay(PATIENCE_MILLIS)
        }
        emit(playback.copy(status = PlaybackStatus.Waiting))
    }

    private fun Playback.progress(position: SteadyPosition) = RecitationProgress(
        elapsed = position.read(
            reported = passage.elapsed(player.indexIn(this), player?.currentPosition ?: 0L),
            now = SystemClock.elapsedRealtime(),
            playing = status == PlaybackStatus.Playing,
        ).coerceAtMost(passage.duration),
        duration = passage.duration,
    )

    private companion object {
        const val PATIENCE_MILLIS = 5_000L
        val Jumps = setOf(
            Player.DISCONTINUITY_REASON_SEEK,
            Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT,
            Player.DISCONTINUITY_REASON_REMOVE,
        )
    }
}

private fun Downloads.has(passage: RecitedPassage) = isSaved(passage.recitation, passage.parts.first().verse.surah)

private fun Player?.indexIn(playback: Playback) =
    (this?.currentMediaItemIndex ?: playback.index).coerceIn(playback.passage.parts.indices)

private fun Player.keepPlaying() {
    if (playbackState == Player.STATE_IDLE) prepare()
    play()
}

private fun Player.hasEnded() =
    playbackState == Player.STATE_ENDED || (playbackState == Player.STATE_IDLE && playerError == null)

private fun Player.status() = when {
    !playWhenReady || playbackState == Player.STATE_IDLE -> PlaybackStatus.Paused
    playbackSuppressionReason != Player.PLAYBACK_SUPPRESSION_REASON_NONE -> PlaybackStatus.Paused
    playbackState == Player.STATE_BUFFERING -> PlaybackStatus.Buffering
    else -> PlaybackStatus.Playing
}

private fun RecitedPassage.tick() = (duration / STEPS).coerceIn(FRAME_MILLIS, TICK_MILLIS)

private const val STEPS = 2_000L
private const val FRAME_MILLIS = 16L
private const val TICK_MILLIS = 50L
