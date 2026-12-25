package com.tawakkul.feature.reader

import com.tawakkul.core.audio.Playback
import com.tawakkul.core.audio.PlaybackStatus
import com.tawakkul.core.audio.RecitationFollow
import com.tawakkul.core.audio.RecitationPlayer
import com.tawakkul.core.audio.RecitationProgress
import com.tawakkul.core.audio.RecitedPart
import com.tawakkul.core.data.ListeningSettingsRepository
import com.tawakkul.core.data.QuranRepository
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.WordRange
import com.tawakkul.core.quran.verseSpan
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.launch

data class ReaderRecitation(
    val spot: RecitedSpot,
    val status: PlaybackStatus,
    val following: Boolean,
    val progress: Flow<RecitationProgress>,
    val words: Flow<WordRange?> = emptyFlow(),
    val hasWords: Boolean = false,
)

data class RecitedSpot(val verse: Verse, val basmala: Boolean, val span: ClosedFloatingPointRange<Float>)

@OptIn(ExperimentalCoroutinesApi::class)
internal class RecitationCompanion(
    private val scope: CoroutineScope,
    private val quran: QuranRepository,
    private val player: RecitationPlayer,
    private val follow: RecitationFollow,
    settings: ListeningSettingsRepository,
) {
    private val onScreen = MutableStateFlow(false)
    private var starting: Job? = null
    private var moving: Job? = null

    private val words: Flow<WordRange?> = settings.wordHighlight.distinctUntilChanged()
        .flatMapLatest { shown -> if (shown) player.words else flowOf(null) }

    private val spot: Flow<Pair<RecitedPart?, RecitedSpot?>> = player.playback
        .map { it?.part }
        .distinctUntilChanged()
        .mapLatest { part ->
            part to part?.let { quran.verse(it.verse) }?.let { verse ->
                RecitedSpot(verse, part.basmala, quran.page(verse.page).verseSpan(verse.key))
            }
        }

    val recitation: Flow<ReaderRecitation?> =
        combine(player.playback, spot, follow.following, ::Triple)
            .filter { (playback, located) -> playback?.part == located.first }
            .map { (playback, located, following) ->
                val spot = located.second
                if (playback == null || spot == null) return@map null
                ReaderRecitation(
                    spot,
                    playback.status,
                    following,
                    player.progress,
                    words,
                    playback.passage.hasWords,
                )
            }
            .distinctUntilChanged()

    val followed: Flow<Verse> = combine(recitation, onScreen) { recitation, onScreen ->
        recitation?.takeIf { it.following && onScreen }?.spot?.verse
    }.distinctUntilChanged().filterNotNull()

    fun play(from: VerseKey, to: VerseKey? = null) {
        val before = player.playback.value?.passage
        starting?.cancel()
        moving?.cancel()
        starting = scope.launch {
            player.play(from, to)
            player.playback.first { it != null && it.passage !== before && it.starts(from) }
            if (onScreen.value) follow.start() else follow.leaveAt(from)
        }
    }

    fun moveTo(verse: VerseKey, word: Int) {
        starting?.cancel()
        moving?.cancel()
        moving = scope.launch {
            player.moveTo(verse, word)
            player.playback.first { it?.verse == verse && !it.part.basmala }
            if (onScreen.value) follow.start() else follow.leaveAt(verse)
        }
    }

    fun pause() = player.pause()

    fun resume() {
        follow.start()
        player.resume()
    }

    fun follow() = follow.start()

    fun stopFollowing() {
        moving?.cancel()
        follow.stop()
    }

    suspend fun onShown(pages: IntRange) {
        val left = follow.leftAt
        if (left != null) {
            if (player.playback.value?.isOn(pages, left) == true) follow.start() else follow.stop()
        }
        onScreen.value = true
    }

    fun onHidden() {
        onScreen.value = false
        val verse = player.playback.value?.verse
        if (follow.following.value && verse != null) follow.leaveAt(verse)
    }

    private fun Playback.starts(from: VerseKey) = status.isActive && passage.parts.first().verse == from

    private suspend fun Playback.isOn(pages: IntRange, left: VerseKey): Boolean =
        verse == left || quran.verse(verse)?.page in pages
}
