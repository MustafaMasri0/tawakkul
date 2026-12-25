package com.tawakkul.feature.prayer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.alarms.adhan.AdhanDownloads
import com.tawakkul.core.alarms.adhan.AdhanRecording
import com.tawakkul.core.alarms.adhan.AdhanSampler
import com.tawakkul.core.audio.Connection
import com.tawakkul.core.audio.NetworkMonitor
import com.tawakkul.core.data.AlertSettingsRepository
import com.tawakkul.core.model.Muezzin
import com.tawakkul.core.model.Prayer
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = AdhanVoiceViewModel.Factory::class)
class AdhanVoiceViewModel @AssistedInject constructor(
    @Assisted private val prayer: Prayer,
    private val settings: AlertSettingsRepository,
    private val sampler: AdhanSampler,
    downloads: AdhanDownloads,
    network: NetworkMonitor,
) : ViewModel() {
    val uiState: StateFlow<AdhanVoiceUiState> = combine(
        settings.settings,
        sampler.sample,
        downloads.saved,
        downloads.failed,
        network.connection,
    ) { settings, adhan, saved, failed, connection ->
        val sample = Sample(adhan, saved, isOnline = connection != Connection.Offline)
        AdhanVoiceUiState.Ready(
            prayer = prayer,
            voices = Muezzin.entries.map {
                val recording = AdhanRecording.of(it, prayer)
                VoiceRow(
                    muezzin = it,
                    bytes = recording.bytes,
                    isChosen = it == settings.muezzin(prayer),
                    isSaved = recording in saved,
                    downloadFailed = recording in failed,
                    sample = sample.of(recording),
                )
            },
            volume = settings.volume,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), AdhanVoiceUiState.Loading(prayer))

    fun onChoose(muezzin: Muezzin) {
        viewModelScope.launch {
            settings.update {
                if (prayer == Prayer.Fajr) it.copy(fajrMuezzin = muezzin) else it.copy(muezzin = muezzin)
            }
        }
    }

    fun onToggleSample(muezzin: Muezzin) {
        val recording = AdhanRecording.of(muezzin, prayer)
        if (sampler.sample.value.playing == recording) sampler.stop() else sampler.play(recording)
    }

    fun onVolumeChange(volume: Float) {
        sampler.setVolume(volume)
        viewModelScope.launch { settings.update { it.copy(volume = volume) } }
    }

    fun onHidden() = sampler.stop()

    @AssistedFactory
    interface Factory {
        fun create(prayer: Prayer): AdhanVoiceViewModel
    }
}

sealed interface AdhanVoiceUiState {
    val prayer: Prayer

    data class Loading(override val prayer: Prayer) : AdhanVoiceUiState

    data class Ready(override val prayer: Prayer, val voices: List<VoiceRow>, val volume: Float) : AdhanVoiceUiState
}

data class VoiceRow(
    val muezzin: Muezzin,
    val bytes: Long,
    val isChosen: Boolean = false,
    val isSaved: Boolean = false,
    val downloadFailed: Boolean = false,
    val sample: SampleState = SampleState(),
)
