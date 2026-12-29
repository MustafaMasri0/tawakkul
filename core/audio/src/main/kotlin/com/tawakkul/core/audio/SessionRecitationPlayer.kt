package com.tawakkul.core.audio

import android.os.SystemClock
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.tawakkul.core.audio.di.AudioScope
import com.tawakkul.core.audio.download.Downloads
import com.tawakkul.core.audio.download.RecitationDownloads
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.WordRange
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("TooManyFunctions")
@Singleton
internal class SessionRecitationPlayer @Inject constructor(
    private val connection: PlayerConnection,
    private val passages: Passages,
    private val gate: MobileDataGate,
    private val network: NetworkMonitor,
    reciters: ReciterChoice,
    private val downloads: RecitationDownloads,
    private val controls: ListeningControls,
    private val sleepTimer: SleepTimer,
    @AudioScope private val scope: CoroutineScope,
) : RecitationPlayer {
    private val conductor = RecitationConductor(sleepTimer)
    private val current = conductor.current
    private val jumps = conductor.jumps
    private val reciter = reciters.recitation.stateIn(scope, SharingStarted.Eagerly, null)
    private var player: Player? = null
    private var starting: Job? = null
    private var returning: Job? = null
    private var resting = false

    override val abandonedRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override val playback: StateFlow<Playback?> = current
        .flatMapLatest {
            if (it?.status ==
                PlaybackStatus.Buffering
            ) {
                network.untilLoaded(it, isSaved(it))
            } else {
                flowOf(it)
            }
        }
        .stateIn(scope, SharingStarted.Eagerly, null)

    override val progress: Flow<RecitationProgress> = steadily { (playback) -> playback.passage.tick() }
        .filterNotNull()
        .map { (playback, elapsed) -> RecitationProgress(elapsed, playback.passage.duration) }

    override val words: Flow<WordRange?> = steadily(::untilNextWord)
        .map { it?.takeIf { conductor.step?.kind == StepKind.Verse }?.run { playback.part.wordsAt(position) } }
        .distinctUntilChanged()

    private fun steadily(wait: (Moment) -> Long): Flow<Moment?> = flow {
        val position = SteadyPosition()
        var lastJump = jumps.value
        emitAll(
            combine(current, jumps, ::Pair).transformLatest { (playback, jump) ->
                if (playback == null) {
                    position.reset()
                    emit(null)
                    return@transformLatest
                }
                if (jump != lastJump) position.reset()
                lastJump = jump
                var moment = playback.at(position)
                emit(moment)
                while (playback.status == PlaybackStatus.Playing) {
                    delay(wait(moment))
                    moment = playback.at(position)
                    emit(moment)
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
            if (player.playbackState != Player.STATE_IDLE) resting = false
            if (player.hasEnded() && !resting) finish() else conductor.arrive(player.status(), jumped)
            jumped = false
        }
    }

    init {
        scope.launch { reciter.filterNotNull().collect(::changeTo) }
        scope.launch {
            combine(gate.blocked, current, downloads.downloads) { blocked, playback, downloads ->
                blocked && playback?.status?.isActive == true && !downloads.has(playback.passage)
            }
                .distinctUntilChanged()
                .filter { it }
                .collect { pauseAndAsk() }
        }
        scope.launch {
            combine(controls.options, sleepTimer.sleep, ::Pair).collect { (options) -> conductor.adopt(options) }
        }
    }

    override suspend fun passage(from: VerseKey, to: VerseKey): RecitedPassage =
        passages.passage(from, to, reciter.filterNotNull().first())

    override fun play(from: VerseKey, to: VerseKey?, again: Boolean, sleep: SleepChoice?) {
        request { start(from, to, again, sleep = sleep) }
    }

    private fun request(start: suspend () -> Boolean) {
        starting?.cancel()
        starting = scope.launch { if (!start()) abandonedRequests.tryEmit(Unit) }
    }

    private suspend fun start(
        from: VerseKey,
        to: VerseKey?,
        again: Boolean,
        target: RecitedWord? = null,
        sleep: SleepChoice? = null,
    ): Boolean {
        val passage = passages.passage(from, to, reciter.filterNotNull().first())
        if (!mayPlay(passage)) return false
        val items = passages.mediaItems(passage)
        if (!again) controls.forgetRepeats()
        if (!again || sleep != null) sleepTimer.choose(sleep)
        sleepTimer.clearIfOverdue()
        conductor.adopt(controls.options.first())
        val step = RecitedStep(target?.let { passage.indexOf(it.verse) } ?: 0)
        val position = target?.let { passage.parts[step.index].startOf(it.word) } ?: 0L
        conductor.announce(passage, step)
        val player = connected()
        return if (reciter.value == passage.recitation) {
            conductor.begin(player, passage, items, PlaybackStatus.Buffering, step, position)
            player.prepare()
            player.play()
            true
        } else {
            finish()
            start(from, to, again = true, target, sleep)
        }
    }

    override fun changeRange(ayahs: IntRange) {
        val surah = current.value?.verse?.surah ?: return
        scope.launch { changeRange(surah, ayahs) }
    }

    private suspend fun changeRange(surah: Int, ayahs: IntRange) {
        val recitation = current.value?.passage?.recitation ?: return
        val passage = passages.passage(VerseKey(surah, ayahs.first), VerseKey(surah, ayahs.last), recitation)
        val items = passages.mediaItems(passage)
        val playing = current.value?.takeIf { it.verse.surah == surah } ?: return
        if (playing.passage.recitation == recitation) {
            conductor.changePassage(passage, items)
        } else {
            changeRange(surah, ayahs)
        }
    }

    override fun pause() {
        if (starting?.isActive == true) abandonedRequests.tryEmit(Unit)
        starting?.cancel()
        returning?.cancel()
        player?.pause() ?: finish()
    }

    override fun stop() {
        if (starting?.isActive == true) abandonedRequests.tryEmit(Unit)
        starting?.cancel()
        finish()
    }

    override fun resume() {
        request {
            val passage = current.value?.passage ?: return@request false
            if (!mayPlay(passage)) return@request false
            sleepTimer.clearIfOverdue()
            player?.keepPlaying()
            true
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

    override fun moveTo(verse: VerseKey, word: Int) {
        val passage = current.value?.passage
        val index = passage?.indexOf(verse) ?: -1
        val target = RecitedWord(verse, word)
        when {
            passage == null || index < 0 -> request { start(verse, to = null, again = false, target) }

            player == null -> request { start(passage.first, passage.last, again = true, target) }

            else -> conductor.moveTo(passage.parts[index].startOf(word)) {
                RecitedStep(index, rangeRound = it.rangeRound)
            }
        }
    }

    private fun pauseAndAsk() {
        conductor.awaitsAnswer = true
        player?.pause()
        if (returning?.isActive == true) return
        returning = scope.launch {
            val passage = current.value?.passage ?: return@launch
            if (mayPlay(passage)) player?.keepPlaying() else conductor.awaitsAnswer = false
        }
    }

    private suspend fun mayPlay(passage: RecitedPassage) = downloads.downloads.first().has(passage) || gate.pass()

    private suspend fun changeTo(recitation: Recitation) {
        val before = current.value?.passage?.takeIf { it.recitation != recitation } ?: return
        val passage = passages.passage(before.first, before.last, recitation)
        val items = passages.mediaItems(passage)
        val asks = gate.blocked.first() && !downloads.downloads.first().has(passage)
        if (current.value?.passage === before) swap(passage, items, asks) else changeTo(recitation)
    }

    private fun swap(passage: RecitedPassage, items: Map<RecitedPart, MediaItem>, asks: Boolean) {
        val player = player ?: return
        val active = current.value?.status?.isActive == true
        resting = asks
        if (asks) player.stop()
        conductor.changeReciter(passage, items)
        when {
            !asks -> player.prepare()
            active -> pauseAndAsk()
        }
    }

    private fun isSaved(playback: Playback) = downloads.downloads.map {
        it.has(playback.passage)
    }.distinctUntilChanged()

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

    private fun Playback.at(position: SteadyPosition): Moment {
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
        return Moment(this, elapsed.coerceAtMost(passage.duration))
    }

    private fun untilNextWord(moment: Moment): Long {
        val next = moment.playback.part.words.firstOrNull { it.start > moment.position } ?: return LONGEST_WAIT_MILLIS
        return ((next.start - moment.position) / conductor.speed).toLong().coerceIn(FRAME_MILLIS, LONGEST_WAIT_MILLIS)
    }

    private companion object {
        val Jumps = setOf(
            Player.DISCONTINUITY_REASON_SEEK,
            Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT,
            Player.DISCONTINUITY_REASON_REMOVE,
        )
    }
}

private data class RecitedWord(val verse: VerseKey, val word: Int)

private data class Moment(val playback: Playback, val elapsed: Long) {
    val position: Long get() = (elapsed - playback.passage.startOf(playback.index)).coerceAtLeast(0L)
}

private fun RecitedPassage.indexOf(verse: VerseKey) = parts.indexOfFirst { it.verse == verse && !it.basmala }

private fun Downloads.has(passage: RecitedPassage) = isSaved(passage.recitation, passage.first.surah)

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
private const val LONGEST_WAIT_MILLIS = 250L
private const val PATIENCE_MILLIS = 5_000L

@OptIn(ExperimentalCoroutinesApi::class)
private fun NetworkMonitor.untilLoaded(playback: Playback, saved: Flow<Boolean>): Flow<Playback> =
    combine(connection, saved, ::Pair).transformLatest { (connection, saved) ->
        if (connection != Connection.Offline || saved) {
            emit(playback)
            delay(PATIENCE_MILLIS)
        }
        emit(playback.copy(status = PlaybackStatus.Waiting))
    }
