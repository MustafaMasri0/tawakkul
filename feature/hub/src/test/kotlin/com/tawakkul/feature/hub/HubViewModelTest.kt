package com.tawakkul.feature.hub

import com.tawakkul.core.data.LocationSearch
import com.tawakkul.core.data.PrayerTimes
import com.tawakkul.core.model.Revelation
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.testing.Cities
import com.tawakkul.core.testing.FakePlaceRepository
import com.tawakkul.core.testing.FakePrayerTimesRepository
import com.tawakkul.core.testing.FakeQuranRepository
import com.tawakkul.core.testing.FakeReadingPositionRepository
import com.tawakkul.core.testing.MainDispatcherRule
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HubViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val prayerTimes = FakePrayerTimesRepository()
    private val positions = FakeReadingPositionRepository()
    private val places = FakePlaceRepository()
    private val fatihah = Surah(1, "الفاتحة", "Al-Fatihah", "", 7, Revelation.Meccan, 1)
    private val baqarah = Surah(2, "البقرة", "Al-Baqarah", "", 286, Revelation.Medinan, 2)
    private val quran = FakeQuranRepository(
        surahs = listOf(fatihah, baqarah),
        verses = listOf(verse(VerseKey(1, 1), page = 1), verse(VerseKey(2, 255), page = 42)),
    )

    @Test
    fun showsThePrayerTimesAndWhereReadingStopped() = runTest(main.dispatcher) {
        val viewModel = viewModel()
        assertEquals(ReadingPlace(fatihah, ayah = 1, page = 1), viewModel.ready.reading)
        assertEquals(PrayerTimes.NoPlace, viewModel.ready.prayerTimes)

        positions.save(VerseKey(2, 255))

        assertEquals(ReadingPlace(baqarah, ayah = 255, page = 42), viewModel.ready.reading)
    }

    @Test
    fun allowingLocationSetsTheCity() = runTest(main.dispatcher) {
        val viewModel = viewModel()
        places.here = Place(Cities.Amman, Cities.Amman.coordinates, chosenByHand = false)

        viewModel.onLocationAnswer(allowed = true)

        assertEquals(Cities.Amman, places.place.value?.city)
        assertEquals(LocationSearch.Idle, viewModel.ready.location)
    }

    @Test
    fun saysWhyLocationDidNotWork() = runTest(main.dispatcher) {
        val viewModel = viewModel()

        viewModel.onLocationAnswer(allowed = false)
        assertEquals(LocationSearch.Refused, viewModel.ready.location)

        viewModel.onLocationAnswer(allowed = true)
        assertEquals(LocationSearch.NotFound, viewModel.ready.location)
    }

    private val HubViewModel.ready get() = uiState.value as HubUiState.Ready

    private fun TestScope.viewModel() = HubViewModel(prayerTimes, positions, places, quran).also {
        backgroundScope.launch { it.uiState.collect {} }
    }

    private fun verse(key: VerseKey, page: Int) = Verse(key, page, juz = 1, hizbQuarter = 1, textUthmani = "")
}
