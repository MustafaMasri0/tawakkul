package com.tawakkul.core.audio

import android.os.SystemClock
import androidx.media3.common.Player
import com.tawakkul.core.audio.di.AudioScope
import com.tawakkul.core.model.VerseKey
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
internal class SessionRecitationPlayer @Inject constructor(
    private val connection: PlayerConnection,
    private val passages: Passages,
    private val gate: MobileDataGate,
    private val network: NetworkMonitor,
    private val controls: ListeningControls,
    private val sleepTimer: SleepTimer,
    @AudioScope private val scope: CoroutineScope,
) : RecitationPlayer {
    private val conductor = RecitationConductor(sleepTimer)
    private val current = conductor.current
    private val jumps = conductor.jumps
    private var player: Player? = null
    private var starting: Job? = null
    private var returning: Job? = null

    override val playback: StateFlow<Playback?> = current
        .flatMapLatest { if (it?.status == PlaybackStatus.Buffering) network.untilLoaded(it) else flowOf(it) }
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
            if (current.value == null) return
            if (player.hasEnded()) finish() else conductor.arrive(player.status(), jumped)
            jumped = false
        }
    }

    init {
        scope.launch {
            combine(gate.blocked, current) { blocked, playback -> blocked && playback?.status?.isActive == true }
                .distinctUntilChanged()
                .filter { it }
                .collect {
                    conductor.awaitsAnswer = true
                    player?.pause()
                    returnWhenAllowed()
                }
        }
        scope.launch {
            combine(controls.options, sleepTimer.sleep, ::Pair).collect { (options) -> conductor.adopt(options) }
        }
    }

    override fun play(from: VerseKey, to: VerseKey?, again: Boolean) {
        starting?.cancel()
        starting = scope.launch {
            if (!gate.pass()) return@launch
            val passage = passages.passage(from, to)
            val items = passages.mediaItems(passage)
            if (!again) {
                controls.forgetRepeats()
                sleepTimer.clear()
            }
            sleepTimer.clearIfOverdue()
            conductor.adopt(controls.options.first())
            conductor.announce(passage)
            connected().run {
                conductor.begin(this, passage, items, PlaybackStatus.Buffering)
                prepare()
                play()
            }
        }
    }

    override fun changeRange(ayahs: IntRange) {
        val surah = current.value?.verse?.surah ?: return
        scope.launch {
            val passage = passages.passage(VerseKey(surah, ayahs.first), VerseKey(surah, ayahs.last))
            val items = passages.mediaItems(passage)
            if (current.value?.verse?.surah == surah) conductor.changePassage(passage, items)
        }
    }

    override fun pause() {
        starting?.cancel()
        returning?.cancel()
        player?.pause() ?: finish()
    }

    override fun resume() {
        starting?.cancel()
        starting = scope.launch {
            if (!gate.pass()) return@launch
            sleepTimer.clearIfOverdue()
            player?.keepPlaying()
        }
    }

    override fun next() {
        conductor.moveTo { verseAfter(it) }
    }

    override fun previous() {
        conductor.moveTo { verseBefore(it) }
    }

    override fun seekTo(position: Long) {
        conductor.moveTo { RecitedStep(passage.nearestTo(position), rangeRound = it.rangeRound) }
    }

    private fun returnWhenAllowed() {
        if (returning?.isActive == true) return
        returning = scope.launch {
            if (gate.pass()) player?.keepPlaying() else conductor.awaitsAnswer = false
        }
    }

    private suspend fun connected(): Player = player ?: connection.connect(onLost = ::finish).also {
        player = it
        it.addListener(events)
    }

    private fun finish() {
        returning?.cancel()
        conductor.end()
        player?.removeListener(events)
        player?.clearMediaItems()
        player = null
        connection.release()
    }

    private fun Playback.progress(position: SteadyPosition): RecitationProgress {
        val step = conductor.step ?: RecitedStep(index)
        val reported = passage.elapsed(
            index = step.index.coerceIn(passage.parts.indices),
            position = if (step.kind == StepKind.Verse) player?.currentPosition ?: 0L else Long.MAX_VALUE,
        )
        val elapsed = position.read(
            reported = reported,
            now = SystemClock.elapsedRealtime(),
            playing = status == PlaybackStatus.Playing && step.kind == StepKind.Verse,
            speed = conductor.speed,
        )
        return RecitationProgress(elapsed.coerceAtMost(passage.duration), passage.duration)
    }

    private companion object {
        val Jumps = setOf(
            Player.DISCONTINUITY_REASON_SEEK,
            Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT,
            Player.DISCONTINUITY_REASON_REMOVE,
        )
    }
}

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
private const val PATIENCE_MILLIS = 5_000L

@OptIn(ExperimentalCoroutinesApi::class)
private fun NetworkMonitor.untilLoaded(playback: Playback): Flow<Playback> = connection.transformLatest { connection ->
    if (connection != Connection.Offline) {
        emit(playback)
        delay(PATIENCE_MILLIS)
    }
    emit(playback.copy(status = PlaybackStatus.Waiting))
}
