package com.tawakkul.feature.reader

import com.tawakkul.core.audio.Playback
import com.tawakkul.core.audio.PlaybackStatus
import com.tawakkul.core.audio.RecitationFollow
import com.tawakkul.core.audio.RecitationPlayer
import com.tawakkul.core.audio.RecitationProgress
import com.tawakkul.core.data.QuranRepository
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.quran.verseSpan
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest

data class ReaderRecitation(
    val spot: RecitedSpot,
    val status: PlaybackStatus,
    val following: Boolean,
    val progress: Flow<RecitationProgress>,
)

data class RecitedSpot(val verse: Verse, val basmala: Boolean, val span: ClosedFloatingPointRange<Float>)

@OptIn(ExperimentalCoroutinesApi::class)
internal class RecitationCompanion(
    private val quran: QuranRepository,
    private val player: RecitationPlayer,
    private val follow: RecitationFollow,
) {
    private val onScreen = MutableStateFlow(false)
    private var followedBefore: VerseKey? = null

    private val spot: Flow<RecitedSpot?> = player.playback
        .map { it?.part }
        .distinctUntilChanged()
        .mapLatest { part ->
            part?.let { quran.verse(it.verse) }?.let { verse ->
                RecitedSpot(verse, part.basmala, quran.page(verse.page).verseSpan(verse.key))
            }
        }

    val recitation: Flow<ReaderRecitation?> =
        combine(player.playback, spot, follow.following) { playback, spot, following ->
            if (playback == null || spot == null) return@combine null
            ReaderRecitation(spot, playback.status, following, player.progress)
        }.distinctUntilChanged()

    val followed: Flow<Verse> = combine(spot, follow.following, onScreen) { spot, following, onScreen ->
        spot?.verse?.takeIf { following && onScreen }
    }.distinctUntilChanged().filterNotNull()

    fun play(from: VerseKey, to: VerseKey? = null) {
        follow.start()
        player.play(from, to)
    }

    fun pause() = player.pause()

    fun resume() {
        follow.start()
        player.resume()
    }

    fun follow() = follow.start()

    fun stopFollowing() = follow.stop()

    suspend fun onShown(pages: IntRange) {
        val left = followedBefore
        followedBefore = null
        if (left != null && player.playback.value?.isOn(pages, left) == true) follow.start()
        onScreen.value = true
    }

    fun onHidden() {
        onScreen.value = false
        followedBefore = player.playback.value?.verse?.takeIf { follow.following.value }
        follow.stop()
    }

    private suspend fun Playback.isOn(pages: IntRange, left: VerseKey): Boolean =
        verse == left || quran.verse(verse)?.page in pages
}
