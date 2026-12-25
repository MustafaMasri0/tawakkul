package com.tawakkul.feature.prayer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tawakkul.core.data.CityRepository
import com.tawakkul.core.data.LocationSearch
import com.tawakkul.core.data.PlaceRepository
import com.tawakkul.core.prayertimes.City
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class CityViewModel @Inject constructor(private val cities: CityRepository, private val places: PlaceRepository) :
    ViewModel() {
    private val state = MutableStateFlow(CityUiState())
    val uiState: StateFlow<CityUiState> = state.asStateFlow()

    private var searchJob: Job? = null
    private var locationJob: Job? = null

    fun onQueryChange(query: String) {
        state.update { it.copy(query = query) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            val found = if (query.isBlank()) null else cities.search(query)
            state.update { it.copy(results = found) }
        }
    }

    fun onChoose(city: City) {
        if (state.value.done) return
        locationJob?.cancel()
        viewModelScope.launch {
            places.choose(city)
            state.update { it.copy(done = true) }
        }
    }

    fun onLocationAnswer(allowed: Boolean) {
        if (state.value.location == LocationSearch.Searching) return
        if (!allowed) {
            state.update { it.copy(location = LocationSearch.Refused) }
            return
        }
        state.update { it.copy(location = LocationSearch.Searching) }
        locationJob = viewModelScope.launch {
            val found = places.locate()
            state.update {
                it.copy(location = if (found) LocationSearch.Idle else LocationSearch.NotFound, done = found)
            }
        }
    }
}

data class CityUiState(
    val query: String = "",
    val results: List<City>? = null,
    val location: LocationSearch = LocationSearch.Idle,
    val done: Boolean = false,
)
