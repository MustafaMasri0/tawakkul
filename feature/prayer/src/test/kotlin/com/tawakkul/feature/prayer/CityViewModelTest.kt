package com.tawakkul.feature.prayer

import com.tawakkul.core.data.LocationSearch
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.testing.Cities
import com.tawakkul.core.testing.FakeCityRepository
import com.tawakkul.core.testing.FakePlaceRepository
import com.tawakkul.core.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CityViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val places = FakePlaceRepository()
    private val viewModel = CityViewModel(FakeCityRepository(), places)

    @Test
    fun searchesAsThePersonTypes() {
        viewModel.onQueryChange("dub")
        assertEquals(listOf(Cities.Dubai), viewModel.uiState.value.results)

        viewModel.onQueryChange("الر")
        assertEquals(listOf(Cities.Riyadh), viewModel.uiState.value.results)

        viewModel.onQueryChange("")
        assertNull(viewModel.uiState.value.results)
    }

    @Test
    fun choosingACityPinsItAndLeaves() {
        viewModel.onChoose(Cities.Riyadh)

        assertEquals(Place(Cities.Riyadh, Cities.Riyadh.coordinates, chosenByHand = true), places.place.value)
        assertTrue(viewModel.uiState.value.done)
    }

    @Test
    fun locationLeavesOnlyWhenItIsFound() {
        viewModel.onLocationAnswer(allowed = false)
        assertEquals(LocationSearch.Refused, viewModel.uiState.value.location)

        viewModel.onLocationAnswer(allowed = true)
        assertEquals(LocationSearch.NotFound, viewModel.uiState.value.location)
        assertFalse(viewModel.uiState.value.done)

        places.here = Place(Cities.Amman, Cities.Amman.coordinates, chosenByHand = false)
        viewModel.onLocationAnswer(allowed = true)
        assertTrue(viewModel.uiState.value.done)
    }
}
