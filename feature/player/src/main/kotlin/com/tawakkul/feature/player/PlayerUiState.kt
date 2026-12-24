package com.tawakkul.feature.player

import com.tawakkul.core.audio.Playback
import com.tawakkul.core.audio.PlaybackStatus
import com.tawakkul.core.audio.RecitationProgress
import com.tawakkul.core.audio.download.SurahDownload
import com.tawakkul.core.model.Surah
import com.tawakkul.core.quran.MushafPageContent
import kotlinx.coroutines.flow.Flow

sealed interface PlayerUiState {
    data object Loading : PlayerUiState

    data object NothingPlaying : PlayerUiState

    data class Ready(
        val playback: Playback,
        val surah: Surah,
        val content: MushafPageContent,
        val progress: Flow<RecitationProgress>,
        val downloadSize: Long = 0L,
        val download: SurahDownload? = null,
    ) : PlayerUiState {
        val playing: Boolean get() = playback.status.isActive

        val waiting: Boolean get() = playback.status == PlaybackStatus.Waiting
    }
}
