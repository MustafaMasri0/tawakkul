package com.tawakkul.feature.prayer

import com.tawakkul.core.model.Prayer
import com.tawakkul.core.prayertimes.AsrRule
import com.tawakkul.core.prayertimes.Calculation
import com.tawakkul.core.prayertimes.CalculationMethod
import com.tawakkul.core.prayertimes.City
import com.tawakkul.core.prayertimes.FarNorthRule
import com.tawakkul.core.testing.Cities
import com.tawakkul.core.testing.FakePlaceRepository
import com.tawakkul.core.testing.FakePrayerSettingsRepository
import com.tawakkul.core.testing.FakeTimetableRepository
import com.tawakkul.core.testing.MainDispatcherRule
import com.tawakkul.core.testing.SettableClock
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CalculationViewModelTest {
    @get:Rule
    val main = MainDispatcherRule(StandardTestDispatcher())

    private val places = FakePlaceRepository()
    private val settings = FakePrayerSettingsRepository()
    private val viewModel by lazy {
        CalculationViewModel(
            FakeTimetableRepository(places, settings),
            settings,
            SettableClock(Instant.parse("2026-12-26T08:00:00Z")),
        )
    }

    @Test
    fun asksForACityFirst() = watching {
        assertEquals(CalculationUiState.NoCity, viewModel.uiState.first { it != CalculationUiState.Loading })
    }

    @Test
    fun aChoiceStaysInAnotherCountryAndAutomaticFollowsIt() = watching {
        places.choose(Cities.Riyadh)
        viewModel.onChooseMethod(CalculationMethod.Turkey)
        places.choose(Cities.Dubai)
        assertEquals(CalculationMethod.Turkey, readyIn(Cities.Dubai).calculation.method)

        viewModel.onChooseMethod(null)
        assertEquals(CalculationMethod.Gulf, readyIn(Cities.Dubai).calculation.method)
    }

    @Test
    fun everyChoiceReachesTheTimes() = watching {
        places.choose(Cities.Riyadh)
        val before = readyIn(Cities.Riyadh)

        viewModel.onChooseAsr(AsrRule.Hanafi)
        viewModel.onChooseFarNorth(FarNorthRule.TwilightAngle)
        viewModel.onMoveAdhan(Prayer.Fajr, by = -1)
        viewModel.onMoveHijri(by = 1)

        val after = readyIn(Cities.Riyadh)
        assertEquals(
            Calculation(
                method = CalculationMethod.UmmAlQura,
                asr = AsrRule.Hanafi,
                farNorth = FarNorthRule.TwilightAngle,
                minutes = mapOf(Prayer.Fajr to -1),
                hijriDays = 1,
            ),
            after.calculation,
        )
        assertEquals(before.adhan.getValue(Prayer.Fajr).minusMinutes(1), after.adhan[Prayer.Fajr])
        assertEquals(LocalDate.parse("2026-12-27"), after.hijriDate)
    }

    private fun watching(test: suspend TestScope.() -> Unit) = runTest(main.dispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        test()
    }

    private fun TestScope.readyIn(city: City): CalculationUiState.Ready {
        runCurrent()
        return (viewModel.uiState.value as CalculationUiState.Ready).also { assertEquals(city, it.place.city) }
    }
}
