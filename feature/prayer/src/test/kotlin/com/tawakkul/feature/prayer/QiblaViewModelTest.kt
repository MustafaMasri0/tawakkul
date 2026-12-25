package com.tawakkul.feature.prayer

import com.tawakkul.core.data.CompassAccuracy
import com.tawakkul.core.data.CompassReading
import com.tawakkul.core.prayertimes.Coordinates
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.testing.Cities
import com.tawakkul.core.testing.FakeCompass
import com.tawakkul.core.testing.FakePlaceRepository
import com.tawakkul.core.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QiblaViewModelTest {
    @get:Rule
    val main = MainDispatcherRule(StandardTestDispatcher())

    private val compass = FakeCompass()
    private val places = FakePlaceRepository(Place(Cities.Amman, Cities.Amman.coordinates, chosenByHand = true))
    private val viewModel by lazy { QiblaViewModel(places, compass) }

    @Test
    fun saysWhichWayToTurn() = watching {
        assertEquals(12, facing(149f).turn)
        assertEquals(-9, facing(170f).turn)
        assertEquals(161, facing(359.8f).turn)
        assertEquals(-179, facing(340f).turn)
    }

    @Test
    fun knowsWhenThePhoneFacesTheQibla() = watching {
        assertTrue(facing(158f).isFacing)
        assertTrue(facing(164f).isFacing)
        assertFalse(facing(157f).isFacing)
    }

    @Test
    fun withoutACompassTheDegreesStay() = watching {
        compass.reading.value = CompassReading.NoCompass
        runCurrent()

        assertEquals(QiblaUiState.Ready(Cities.Amman, 161, 1233, QiblaGuide.NoCompass), viewModel.uiState.value)
    }

    @Test
    fun aRoughLocationNearTheKaabaGetsNoArrow() = watching {
        val makkah = Cities.Riyadh.copy(nameEnglish = "Makkah", coordinates = Coordinates(21.43, 39.83))
        places.choose(makkah)
        facingNowhere()

        assertEquals(QiblaGuide.NearTheKaaba, ready().guide)
    }

    private fun watching(test: suspend TestScope.() -> Unit) = runTest(main.dispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        test()
    }

    private fun TestScope.facing(degrees: Float): QiblaGuide.Compass {
        compass.reading.value = CompassReading.Heading(degrees, CompassAccuracy.Good)
        runCurrent()
        return ready().guide as QiblaGuide.Compass
    }

    private fun TestScope.facingNowhere() {
        compass.reading.value = CompassReading.NoCompass
        runCurrent()
    }

    private fun ready() = viewModel.uiState.value as QiblaUiState.Ready
}
