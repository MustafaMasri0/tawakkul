package com.tawakkul.feature.reciters

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.audio.ReciterChoice
import com.tawakkul.core.audio.download.RecitationDownloads
import com.tawakkul.core.data.ListeningSettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class DownloadsViewModel @Inject constructor(
    reciters: ReciterChoice,
    downloads: RecitationDownloads,
    private val settings: ListeningSettingsRepository,
) : ViewModel() {
    val uiState: StateFlow<DownloadsUiState> = combine(
        reciters.recitation,
        downloads.downloads,
        settings.wordHighlight,
        settings.downloadsOnMobileData,
    ) { chosen, saved, wordHighlight, onMobileData ->
        DownloadsUiState.Ready(
            chosen = chosen,
            wordHighlight = wordHighlight,
            onMobileData = onMobileData,
            reciters = Recitation.entries.map { recitation ->
                SavedRecitation(
                    recitation = recitation,
                    savedSurahs = saved.savedSurahs(recitation),
                    bytes = saved.of(recitation).values.sumOf { it.savedBytes },
                )
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), DownloadsUiState.Loading)

    fun onWordHighlightChange(shown: Boolean) {
        viewModelScope.launch { settings.setWordHighlight(shown) }
    }

    fun onMobileDataChange(allowed: Boolean) {
        viewModelScope.launch { settings.setDownloadsOnMobileData(allowed) }
    }
}

sealed interface DownloadsUiState {
    data object Loading : DownloadsUiState

    data class Ready(
        val chosen: Recitation,
        val wordHighlight: Boolean,
        val onMobileData: Boolean,
        val reciters: List<SavedRecitation>,
    ) : DownloadsUiState {
        val bytes: Long get() = reciters.sumOf { it.bytes }
    }
}

data class SavedRecitation(val recitation: Recitation, val savedSurahs: Int = 0, val bytes: Long = 0L)
