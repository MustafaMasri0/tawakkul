package com.tawakkul.feature.reciters

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.audio.download.DownloadStatus
import com.tawakkul.core.audio.download.RecitationDownloads
import com.tawakkul.core.audio.download.RecitationSizes
import com.tawakkul.core.audio.download.SurahDownload
import com.tawakkul.core.data.QuranRepository
import com.tawakkul.core.model.Surah
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel(assistedFactory = SurahDownloadsViewModel.Factory::class)
class SurahDownloadsViewModel @AssistedInject constructor(
    @Assisted private val recitation: Recitation,
    private val downloads: RecitationDownloads,
    private val sizes: RecitationSizes,
    private val quran: QuranRepository,
) : ViewModel() {
    val uiState: StateFlow<SurahDownloadsUiState> = flow {
        val surahs = quran.surahs().zip(sizes.of(recitation))
        downloads.downloads.map { it.of(recitation) }.collect { saved ->
            emit(
                SurahDownloadsUiState.Ready(
                    recitation = recitation,
                    surahs = surahs.map { (surah, size) -> SurahRow(surah, size, saved[surah.number]) },
                ),
            )
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        SurahDownloadsUiState.Loading(recitation),
    )

    fun onDownload(surah: Int) = downloads.download(recitation, listOf(surah))

    fun onDownloadAll() = downloads.download(recitation, surahs { it.download?.status != DownloadStatus.Saved })

    fun onDownloadNow() = downloads.downloadNow(recitation, surahs(SurahRow::isPending))

    fun onRetry() = downloads.download(recitation, surahs(SurahRow::isPending))

    fun onRemove(surah: Int) = downloads.remove(recitation, listOf(surah))

    fun onCancelAll() = downloads.remove(recitation, surahs(SurahRow::isPending))

    fun onDeleteAll() = downloads.remove(recitation, surahs { it.download != null })

    private fun surahs(which: (SurahRow) -> Boolean): List<Int> =
        (uiState.value as? SurahDownloadsUiState.Ready)?.surahs.orEmpty().filter(which).map { it.surah.number }

    @AssistedFactory
    interface Factory {
        fun create(recitation: Recitation): SurahDownloadsViewModel
    }
}

sealed interface SurahDownloadsUiState {
    val recitation: Recitation

    data class Loading(override val recitation: Recitation) : SurahDownloadsUiState

    data class Ready(override val recitation: Recitation, val surahs: List<SurahRow>) : SurahDownloadsUiState {
        val size: Long get() = surahs.sumOf { it.size }

        val saved: List<SurahRow> get() = surahs.filter { it.download?.status == DownloadStatus.Saved }

        val pending: List<SurahRow> get() = surahs.filter(SurahRow::isPending)

        val requestedAll: Boolean get() = surahs.all { it.download != null }
    }
}

data class SurahRow(val surah: Surah, val size: Long, val download: SurahDownload? = null) {
    val isPending: Boolean get() = download != null && download.status != DownloadStatus.Saved
}
