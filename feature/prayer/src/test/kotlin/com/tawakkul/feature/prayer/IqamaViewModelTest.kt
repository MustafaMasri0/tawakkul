package com.tawakkul.feature.prayer

import com.tawakkul.core.model.Prayer
import com.tawakkul.core.prayertimes.City
import com.tawakkul.core.prayertimes.IqamaTimes
import com.tawakkul.core.prayertimes.PrayerSettings
import com.tawakkul.core.testing.Cities
import com.tawakkul.core.testing.FakePlaceRepository
import com.tawakkul.core.testing.FakePrayerSettingsRepository
import com.tawakkul.core.testing.FakeTimetableRepository
import com.tawakkul.core.testing.MainDispatcherRule
import com.tawakkul.core.testing.SettableClock
import java.time.Instant
import java.time.LocalTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class IqamaViewModelTest {
    @get:Rule
    val main = MainDispatcherRule(StandardTestDispatcher())

    private val places = FakePlaceRepository()
    private val settings = FakePrayerSettingsRepository()
    private val viewModel by lazy {
        IqamaViewModel(
            FakeTimetableRepository(places, settings, published),
            settings,
            SettableClock(Instant.parse("2026-12-26T08:00:00Z")),
        )
    }

    @Test
    fun aMosqueStartsFromTheCountrysTime() = watching {
        val before = readyIn(Cities.Riyadh)
        assertEquals(20, before.prayers.getValue(Prayer.Isha).published)
        assertNull(before.prayers.getValue(Prayer.Isha).mosque)

        viewModel.onUseMosque(Prayer.Isha, use = true)
        assertEquals(mapOf(Prayer.Isha to 20), saved().mosqueIqama)

        viewModel.onMinutesChange(Prayer.Isha, 12)
        assertEquals(mapOf(Prayer.Isha to 12), saved().mosqueIqama)

        viewModel.onUseMosque(Prayer.Isha, use = false)
        assertEquals(emptyMap<Prayer, Int>(), saved().mosqueIqama)
    }

    @Test
    fun aMosqueStartsAtTenMinutesWhereNothingIsPublished() = watching {
        assertNull(readyIn(Cities.Amman).prayers.getValue(Prayer.Fajr).published)

        viewModel.onUseMosque(Prayer.Fajr, use = true)

        assertEquals(mapOf(Prayer.Fajr to 10), saved().mosqueIqama)
    }

    @Test
    fun theMosquesKhutbahCanBeSetAndCleared() = watching {
        assertEquals(LocalTime.of(12, 45), readyIn(Cities.Dubai).publishedKhutbah)

        viewModel.onKhutbahChange(LocalTime.of(13, 0))
        assertEquals(LocalTime.of(13, 0), saved().mosqueKhutbah)

        viewModel.onKhutbahChange(null)
        assertNull(saved().mosqueKhutbah)
    }

    private fun watching(test: suspend TestScope.() -> Unit) = runTest(main.dispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        test()
    }

    private fun TestScope.saved(): PrayerSettings {
        runCurrent()
        return settings.settings.value
    }

    private suspend fun TestScope.readyIn(city: City): IqamaUiState.Ready {
        places.choose(city)
        runCurrent()
        return viewModel.uiState.value as IqamaUiState.Ready
    }

    private companion object {
        val published = IqamaTimes.parse(
            """{"updated": "2026-12-25", "countries": [
                {"country": "AE", "khutbah": "12:45", "source": "https://example.com"},
                {"country": "SA", "source": "https://example.com",
                    "iqama": {"fajr": 25, "dhuhr": 20, "asr": 20, "maghrib": 10, "isha": 20}}]}""",
        )
    }
}
