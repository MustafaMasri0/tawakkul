package com.tawakkul.feature.adhkar

import com.tawakkul.core.model.Dhikr
import com.tawakkul.core.testing.FakeFavoriteDhikrRepository
import com.tawakkul.core.testing.FakeQuranRepository
import com.tawakkul.core.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FindingViewModelsTest {
    @get:Rule
    val main = MainDispatcherRule()

    @Test
    fun allOccasionsAreListedUntilSomethingIsTyped() = runTest(main.dispatcher) {
        val viewModel = occasions()

        assertEquals(listOf(1, 27, 129), viewModel.uiState.value.chapters.map { it.number })
        assertNull(viewModel.uiState.value.matches)
    }

    @Test
    fun searchFindsOccasionsAndDhikr() = runTest(main.dispatcher) {
        val viewModel = occasions()

        viewModel.onQueryChange("forgiveness")
        advanceTimeBy(PAUSE)

        val matches = checkNotNull(viewModel.uiState.value.matches)
        assertEquals(listOf(129), matches.chapters.map { it.number })
        assertEquals(listOf(661, 10), matches.dhikr.map { it.dhikr.id })
    }

    @Test
    fun clearingTheSearchBringsTheOccasionsBack() = runTest(main.dispatcher) {
        val viewModel = occasions()
        viewModel.onQueryChange("nothing like this")
        advanceTimeBy(PAUSE)
        assertTrue(checkNotNull(viewModel.uiState.value.matches).isEmpty)

        viewModel.onQueryChange(" ")

        assertNull(viewModel.uiState.value.matches)
    }

    @Test
    fun favoritesFollowTheHeart() = runTest(main.dispatcher) {
        val kept = FakeFavoriteDhikrRepository(1290)
        val viewModel = FavoritesViewModel(kept, AdhkarFixtures.book, FakeQuranRepository())
        collect(viewModel.uiState)

        kept.add(AdhkarFixtures.waking.id)

        val favorites = (viewModel.uiState.value as FavoritesUiState.Ready).favorites
        assertEquals(listOf(AdhkarFixtures.waking, AdhkarFixtures.reading), favorites.map(Favorite::dhikr))
        assertEquals("Remembrance upon waking", favorites.first().chapter.english)
        assertEquals(listOf(10, 1290), favorites.map(Favorite::dhikr).map(Dhikr::id))
    }

    private fun TestScope.occasions() =
        OccasionsViewModel(AdhkarFixtures.book, FakeQuranRepository()).also { collect(it.uiState) }

    private fun TestScope.collect(flow: Flow<*>) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { flow.collect {} }
    }

    private companion object {
        const val PAUSE = 200L
    }
}
