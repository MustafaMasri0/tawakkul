package com.tawakkul.feature.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.audio.Playback
import com.tawakkul.core.audio.PlaybackStatus
import com.tawakkul.core.audio.RecitationFollow
import com.tawakkul.core.audio.RecitationPlayer
import com.tawakkul.core.audio.RecitationProgress
import com.tawakkul.core.data.QuranRepository
import com.tawakkul.core.quran.MushafPageContent
import com.tawakkul.core.quran.mushafPage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val quran: QuranRepository,
    private val player: RecitationPlayer,
    private val follow: RecitationFollow,
) : ViewModel() {
    private var page: MushafPageContent? = null

    val uiState: StateFlow<PlayerUiState> = player.playback
        .runningFold<Playback?, Playback?>(null) { last, playback -> playback ?: last?.atStart() }
        .map { playback -> playback?.let { ready(it) } ?: PlayerUiState.NothingPlaying }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), PlayerUiState.Loading)

    fun onTogglePlay() {
        val shown = (uiState.value as? PlayerUiState.Ready)?.playback ?: return
        when {
            player.playback.value == null -> shown.passage.parts.run { player.play(first().verse, last().verse) }
            shown.status.isActive -> player.pause()
            else -> player.resume()
        }
    }

    fun onNext() = player.next()

    fun onPrevious() = player.previous()

    fun onSeek(position: Long) = player.seekTo(position)

    fun onReadAlong() = follow.start()

    private suspend fun ready(playback: Playback): PlayerUiState.Ready? {
        val number = quran.verse(playback.verse)?.page ?: return null
        val content = page?.takeIf { it.number == number } ?: quran.mushafPage(number).also { page = it }
        return PlayerUiState.Ready(
            playback = playback,
            surah = quran.surahs().first { it.number == playback.verse.surah },
            content = content,
            progress = if (player.playback.value == null) playback.unplayed() else player.progress,
        )
    }

    private fun Playback.atStart() = copy(index = 0, status = PlaybackStatus.Paused)

    private fun Playback.unplayed(): Flow<RecitationProgress> = flowOf(RecitationProgress(0L, passage.duration))

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
