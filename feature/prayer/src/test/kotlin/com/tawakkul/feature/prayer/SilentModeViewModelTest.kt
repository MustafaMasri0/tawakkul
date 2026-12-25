package com.tawakkul.feature.prayer

import com.tawakkul.core.model.AlertSettings
import com.tawakkul.core.model.SilentMode
import com.tawakkul.core.testing.Cities
import com.tawakkul.core.testing.FakeAlarmSink
import com.tawakkul.core.testing.FakeAlertSettingsRepository
import com.tawakkul.core.testing.FakePhoneSilencer
import com.tawakkul.core.testing.FakePlaceRepository
import com.tawakkul.core.testing.MainDispatcherRule
import java.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SilentModeViewModelTest {
    @get:Rule
    val main = MainDispatcherRule(StandardTestDispatcher())

    private val settings = FakeAlertSettingsRepository(
        AlertSettings(silentMode = SilentMode(lastStart = Instant.EPOCH)),
    )
    private val silencer = FakePhoneSilencer(allowed = false)
    private val alarms = FakeAlarmSink()
    private val places = FakePlaceRepository()
    private val viewModel by lazy { SilentModeViewModel(settings, silencer, places, alarms) }

    @Test
    fun itNeedsACityAndPermission() = runTest(main.dispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        assertEquals(SilentModeUiState.NoCity, viewModel.uiState.value)

        places.choose(Cities.Riyadh)
        viewModel.onTurn(true)
        runCurrent()
        assertTrue(viewModel.needsPermission())
        assertEquals(SilentModeUiState.Ready(isOn = true, minutes = 20, isAllowed = false), viewModel.uiState.value)

        silencer.allowed.value = true
        viewModel.onMinutesChange(25)
        runCurrent()
        assertEquals(SilentModeUiState.Ready(isOn = true, minutes = 25, isAllowed = true), viewModel.uiState.value)

        alarms.exactAllowed.value = false
        runCurrent()
        assertEquals(
            SilentModeUiState.Ready(isOn = true, minutes = 25, isAllowed = true, mayBeLate = true),
            viewModel.uiState.value,
        )
    }

    @Test
    fun turningItOnForgetsTheLastSilence() = runTest(main.dispatcher) {
        viewModel.onTurn(true)
        runCurrent()

        assertEquals(SilentMode(isOn = true), settings.settings.value.silentMode)
    }
}
