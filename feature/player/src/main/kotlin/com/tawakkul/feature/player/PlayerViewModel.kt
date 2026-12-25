package com.tawakkul.feature.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.audio.ListeningControls
import com.tawakkul.core.audio.Playback
import com.tawakkul.core.audio.PlaybackStatus
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.audio.RecitationFollow
import com.tawakkul.core.audio.RecitationPlayer
import com.tawakkul.core.audio.RecitationProgress
import com.tawakkul.core.audio.ReciterChoice
import com.tawakkul.core.audio.SleepTimer
import com.tawakkul.core.audio.download.Downloads
import com.tawakkul.core.audio.download.RecitationDownloads
import com.tawakkul.core.audio.download.RecitationSizes
import com.tawakkul.core.data.QuranRepository
import com.tawakkul.core.quran.MushafPageContent
import com.tawakkul.core.quran.mushafPage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

@Suppress("TooManyFunctions")
@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val quran: QuranRepository,
    private val player: RecitationPlayer,
    private val follow: RecitationFollow,
    private val downloads: RecitationDownloads,
    private val sizes: RecitationSizes,
    reciters: ReciterChoice,
    controls: ListeningControls,
    sleepTimer: SleepTimer,
) : ViewModel() {
    private var page: MushafPageContent? = null
    private var last: Playback? = null

    private val shown: Flow<PlayerUiState.Ready?> =
        combine(player.playback, downloads.downloads, reciters.recitation) { playback, saved, recitation ->
            last = playback ?: last?.atStart()?.recitedBy(recitation)
            last?.let { ready(it, saved) }
        }

    val uiState: StateFlow<PlayerUiState> =
        combine(shown, controls.options, sleepTimer.sleep) { shown, options, sleep ->
            shown?.copy(options = options, sleep = sleep) ?: PlayerUiState.NothingPlaying
        }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), PlayerUiState.Loading)

    internal val listening = ListeningActions(
        onRepeatVerse = controls::repeatVerse,
        onRepeatRange = controls::repeatRange,
        onRangeChange = player::changeRange,
        onPauseChange = controls::pauseBetweenVerses,
        onSpeedChange = controls::playAt,
        onSleepChange = sleepTimer::choose,
    )

    fun onTogglePlay() {
        val shown = (uiState.value as? PlayerUiState.Ready)?.playback ?: return
        when {
            player.playback.value == null -> shown.passage.run { player.play(first, last, again = true) }
            shown.status.isActive -> player.pause()
            else -> player.resume()
        }
    }

    fun onNext() = player.next()

    fun onPrevious() = player.previous()

    fun onSeek(position: Long) = player.seekTo(position)

    fun onReadAlong() = follow.start()

    fun onDownload() = shownSurah { recitation, surah -> downloads.download(recitation, listOf(surah)) }

    fun onDownloadNow() = shownSurah { recitation, surah -> downloads.downloadNow(recitation, listOf(surah)) }

    private fun shownSurah(action: (Recitation, surah: Int) -> Unit) {
        val shown = (uiState.value as? PlayerUiState.Ready)?.playback ?: return
        action(shown.passage.recitation, shown.verse.surah)
    }

    private suspend fun ready(playback: Playback, saved: Downloads): PlayerUiState.Ready? {
        val number = quran.verse(playback.verse)?.page ?: return null
        val content = page?.takeIf { it.number == number } ?: quran.mushafPage(number).also { page = it }
        val recitation = playback.passage.recitation
        val surah = playback.verse.surah
        return PlayerUiState.Ready(
            playback = playback,
            surah = quran.surahs().first { it.number == surah },
            content = content,
            progress = if (player.playback.value == null) playback.unplayed() else player.progress,
            downloadSize = sizes.of(recitation)[surah - 1],
            download = saved[recitation, surah],
            finished = player.playback.value == null,
        )
    }

    private fun Playback.atStart() = Playback(passage, index = 0, status = PlaybackStatus.Paused)

    private suspend fun Playback.recitedBy(recitation: Recitation) = if (passage.recitation == recitation) {
        this
    } else {
        copy(passage = player.passage(passage.parts.first().verse, passage.parts.last().verse))
    }

    private fun Playback.unplayed(): Flow<RecitationProgress> = flowOf(RecitationProgress(0L, passage.duration))

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
