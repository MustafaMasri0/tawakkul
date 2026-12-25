package com.tawakkul.feature.hub

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.data.LocationSearch
import com.tawakkul.core.data.PlaceRepository
import com.tawakkul.core.data.PrayerTimes
import com.tawakkul.core.data.PrayerTimesRepository
import com.tawakkul.core.data.QuranRepository
import com.tawakkul.core.data.ReadingPositionRepository
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.VerseKey
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class HubViewModel @Inject constructor(
    prayerTimes: PrayerTimesRepository,
    positions: ReadingPositionRepository,
    private val places: PlaceRepository,
    private val quran: QuranRepository,
) : ViewModel() {
    private val location = MutableStateFlow(LocationSearch.Idle)

    val uiState: StateFlow<HubUiState> = combine(
        prayerTimes.prayerTimes,
        positions.position().map { readingPlace(it ?: OpeningVerse) },
        location,
        HubUiState::Ready,
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), HubUiState.Loading)

    fun onLocationAnswer(allowed: Boolean) {
        if (location.value == LocationSearch.Searching) return
        if (!allowed) {
            location.value = LocationSearch.Refused
            return
        }
        location.value = LocationSearch.Searching
        viewModelScope.launch {
            location.value = if (places.locate()) LocationSearch.Idle else LocationSearch.NotFound
        }
    }

    private suspend fun readingPlace(verse: VerseKey): ReadingPlace? {
        val page = quran.verse(verse)?.page
        val surah = quran.surahs().find { it.number == verse.surah }
        return if (page == null || surah == null) null else ReadingPlace(surah, verse.ayah, page)
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        val OpeningVerse = VerseKey(surah = 1, ayah = 1)
    }
}

sealed interface HubUiState {
    data object Loading : HubUiState

    data class Ready(val prayerTimes: PrayerTimes, val reading: ReadingPlace?, val location: LocationSearch) :
        HubUiState
}

data class ReadingPlace(val surah: Surah, val ayah: Int, val page: Int)
