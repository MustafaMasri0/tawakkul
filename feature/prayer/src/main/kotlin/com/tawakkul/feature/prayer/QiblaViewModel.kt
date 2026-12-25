package com.tawakkul.feature.prayer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.data.Compass
import com.tawakkul.core.data.CompassAccuracy
import com.tawakkul.core.data.CompassReading
import com.tawakkul.core.data.PlaceRepository
import com.tawakkul.core.prayertimes.City
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.prayertimes.Qibla
import com.tawakkul.core.prayertimes.shortestTurn
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class QiblaViewModel @Inject constructor(places: PlaceRepository, private val compass: Compass) : ViewModel() {
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<QiblaUiState> = places.place
        .filterNotNull()
        .distinctUntilChanged()
        .flatMapLatest(::guideFrom)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), QiblaUiState.Loading)

    private fun guideFrom(place: Place): Flow<QiblaUiState> {
        val qibla = Qibla.from(place.coordinates)
        val degrees = qibla.degrees.roundToInt().mod(FULL_TURN)
        val ready = QiblaUiState.Ready(place.city, degrees, qibla.kilometers.roundToInt(), QiblaGuide.NearTheKaaba)
        if (qibla.kilometers < TOO_NEAR_FOR_A_ROUGH_LOCATION) return flowOf(ready)
        return compass.readings(place.coordinates).map { ready.copy(guide = guide(it, degrees)) }
    }

    private fun guide(reading: CompassReading, qibla: Int): QiblaGuide = when (reading) {
        CompassReading.NoCompass -> QiblaGuide.NoCompass

        is CompassReading.Heading -> {
            val heading = reading.degreesFromTrueNorth.roundToInt().mod(FULL_TURN)
            QiblaGuide.Compass(heading, turnBetween(heading, qibla), reading.accuracy)
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val FULL_TURN = 360
        const val TOO_NEAR_FOR_A_ROUGH_LOCATION = 15
    }
}

sealed interface QiblaUiState {
    data object Loading : QiblaUiState

    data class Ready(val city: City, val degrees: Int, val kilometers: Int, val guide: QiblaGuide) : QiblaUiState {
        val degreesFromNorth: Int get() = turnBetween(0, degrees)
    }
}

sealed interface QiblaGuide {
    data object NearTheKaaba : QiblaGuide

    data object NoCompass : QiblaGuide

    data class Compass(val heading: Int, val turn: Int, val accuracy: CompassAccuracy) : QiblaGuide {
        val isFacing: Boolean get() = abs(turn) <= FACING_DEGREES
    }
}

private fun turnBetween(from: Int, to: Int): Int = shortestTurn(from.toFloat(), to.toFloat()).roundToInt()

private const val FACING_DEGREES = 3
