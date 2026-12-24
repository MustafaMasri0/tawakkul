package com.tawakkul.feature.reciters

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.audio.Connection
import com.tawakkul.core.audio.NetworkMonitor
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.audio.RecitationStyle
import com.tawakkul.core.audio.ReciterChoice
import com.tawakkul.core.audio.download.RecitationDownloads
import com.tawakkul.core.audio.sample.RecitationSampler
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class RecitersViewModel @Inject constructor(
    private val reciters: ReciterChoice,
    downloads: RecitationDownloads,
    network: NetworkMonitor,
    private val sampler: RecitationSampler,
) : ViewModel() {
    val uiState: StateFlow<RecitersUiState> = combine(
        reciters.recitation,
        downloads.downloads,
        network.connection,
        sampler.playing,
    ) { chosen, saved, connection, sampled ->
        RecitersUiState.Ready(
            Recitation.entries.map {
                ReciterRow(
                    recitation = it,
                    savedSurahs = saved.savedSurahs(it),
                    chosen = it == chosen,
                    sampling = it == sampled,
                    canSample = connection != Connection.Offline || saved.isSaved(it, surah = 1),
                )
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), RecitersUiState.Loading)

    fun onChoose(recitation: Recitation) {
        viewModelScope.launch {
            reciters.choose(recitation)
            sampler.stop()
        }
    }

    fun onToggleSample(recitation: Recitation) {
        if (sampler.playing.value == recitation) sampler.stop() else sampler.play(recitation)
    }

    fun onHidden() = sampler.stop()
}

sealed interface RecitersUiState {
    data object Loading : RecitersUiState

    data class Ready(val reciters: List<ReciterRow>) : RecitersUiState
}

data class ReciterRow(
    val recitation: Recitation,
    val savedSurahs: Int = 0,
    val chosen: Boolean = false,
    val sampling: Boolean = false,
    val canSample: Boolean = true,
)

internal enum class ReciterFilter(val label: Int, val accepts: (ReciterRow) -> Boolean) {
    All(R.string.reciters_all, { true }),
    Murattal(R.string.reciters_murattal, { it.recitation.style == RecitationStyle.Murattal }),
    Mujawwad(R.string.reciters_mujawwad, { it.recitation.style == RecitationStyle.Mujawwad }),
    Teaching(R.string.reciters_teaching, { it.recitation.style == RecitationStyle.Teaching }),
    Downloaded(R.string.reciters_downloaded, { it.savedSurahs > 0 }),
}

internal const val STOP_TIMEOUT_MILLIS = 5_000L
