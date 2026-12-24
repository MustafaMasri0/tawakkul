package com.tawakkul.feature.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.audio.ReciterChoice
import com.tawakkul.core.audio.download.OfflineHelp
import com.tawakkul.core.audio.download.OfflineOffer
import com.tawakkul.core.audio.download.RecitationDownloads
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class OfflineHelpViewModel @Inject constructor(
    help: OfflineHelp,
    private val reciters: ReciterChoice,
    private val downloads: RecitationDownloads,
) : ViewModel() {
    val offer: StateFlow<OfflineOffer?> = help.offer.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)

    fun onAccept(offer: OfflineOffer) {
        when (offer) {
            is OfflineOffer.Listen -> viewModelScope.launch { reciters.choose(offer.recitation) }
            is OfflineOffer.Download -> downloads.download(offer.recitation, listOf(offer.verse.surah))
        }
    }
}
