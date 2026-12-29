package com.tawakkul.feature.hub

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.alarms.health.AlertHealth
import com.tawakkul.core.alarms.health.HealthReport
import com.tawakkul.core.data.AlertSettingsRepository
import com.tawakkul.core.data.HiddenProblemsRepository
import com.tawakkul.core.data.LocationSearch
import com.tawakkul.core.data.PlaceRepository
import com.tawakkul.core.data.PrayerTimes
import com.tawakkul.core.data.PrayerTimesRepository
import com.tawakkul.core.data.QuranRepository
import com.tawakkul.core.data.ReadingPositionRepository
import com.tawakkul.core.model.AlertProblem
import com.tawakkul.core.model.AlertSettings
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.model.PrayerSound
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.VerseKey
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class HubViewModel @Inject constructor(
    prayerTimes: PrayerTimesRepository,
    positions: ReadingPositionRepository,
    private val places: PlaceRepository,
    private val quran: QuranRepository,
    private val alerts: AlertSettingsRepository,
    private val hiddenProblems: HiddenProblemsRepository,
    private val health: AlertHealth,
) : ViewModel() {
    private val location = MutableStateFlow(LocationSearch.Idle)

    val uiState: StateFlow<HubUiState> = combine(
        prayerTimes.prayerTimes,
        positions.position().map { readingPlace(it ?: OpeningVerse) },
        location,
        combine(alerts.settings, hiddenProblems.problems, health.report, ::alertsState),
        HubUiState::Ready,
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), HubUiState.Loading)

    init {
        viewModelScope.launch { health.report.collect(::forgetSolvedProblems) }
    }

    fun onShown() = health.lookAgain()

    fun onHideProblem(problem: AlertProblem) {
        viewModelScope.launch { hiddenProblems.update { it + problem } }
    }

    fun onAdhanAnswer(yes: Boolean) {
        viewModelScope.launch {
            alerts.update { settings ->
                val prayers = Prayer.entries.associateWith { settings.alerts(it).copy(sound = PrayerSound.Adhan) }
                settings.copy(adhanAnswered = true, prayers = if (yes) prayers else settings.prayers)
            }
        }
    }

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

    private suspend fun forgetSolvedProblems(report: HealthReport) {
        val hidden = hiddenProblems.problems.first()
        if (!report.problems.containsAll(hidden)) {
            hiddenProblems.update { it intersect report.problems.toSet() }
        }
    }

    private fun alertsState(settings: AlertSettings, hidden: Set<AlertProblem>, report: HealthReport) = AlertsState(
        asksAboutTheAdhan = !settings.adhanAnswered,
        on = Prayer.entries.filterTo(mutableSetOf()) {
            settings.alerts(it).isOn && it !in report.phone.hiddenPrayers
        },
        problem = report.problems.firstOrNull { it !in hidden && it !in Unshown && (settings.isOn || it in ForAdhkar) }
            .takeIf { report.expectsAnything },
    )

    private suspend fun readingPlace(verse: VerseKey): ReadingPlace? {
        val page = quran.verse(verse)?.page
        val surah = quran.surahs().find { it.number == verse.surah }
        return if (page == null || surah == null) null else ReadingPlace(surah, verse.ayah, page)
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        val Unshown = setOf(AlertProblem.NoneOn, AlertProblem.City)
        val ForAdhkar = AlertProblem.entries - AlertProblem.ExactAlarms
        val OpeningVerse = VerseKey(surah = 1, ayah = 1)
    }
}

sealed interface HubUiState {
    data object Loading : HubUiState

    data class Ready(
        val prayerTimes: PrayerTimes,
        val reading: ReadingPlace?,
        val location: LocationSearch,
        val alerts: AlertsState = AlertsState(),
    ) : HubUiState
}

data class AlertsState(
    val asksAboutTheAdhan: Boolean = false,
    val on: Set<Prayer> = emptySet(),
    val problem: AlertProblem? = null,
)

data class ReadingPlace(val surah: Surah, val ayah: Int, val page: Int)
