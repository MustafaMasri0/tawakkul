package com.tawakkul.feature.adhkar

import com.tawakkul.core.data.OwnDhikrRepository
import com.tawakkul.core.model.OwnDhikr
import com.tawakkul.core.testing.FakeAdhkarSettingsRepository
import com.tawakkul.core.testing.FakeOwnDhikrRepository
import com.tawakkul.core.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OwnDhikrViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val own = FakeOwnDhikrRepository(OwnDhikr(1, "سبحان الله", 3), OwnDhikr(2, "Alhamdulillah", null, 40))

    @Test
    fun reachingTheTargetFinishesAndTheNextTapStartsAgain() = runTest {
        val viewModel = open(1)

        repeat(3) { viewModel.onCount() }
        assertTrue(viewModel.state.isFinished)
        assertEquals(0, times(1))

        viewModel.onCount()
        assertEquals(1, viewModel.state.dhikr.times)
        assertFalse(viewModel.state.isFinished)
        assertEquals(1, times(1))
    }

    @Test
    fun aFreeCounterKeepsGoing() = runTest {
        val viewModel = open(2)

        repeat(2) { viewModel.onCount() }

        assertEquals(42, viewModel.state.dhikr.times)
        assertFalse(viewModel.state.isFinished)
        assertEquals(42, times(2))
    }

    @Test
    fun aResetCanBeUndone() = runTest {
        val viewModel = open(2)

        viewModel.onSetTimes(0)
        assertEquals(0, viewModel.state.dhikr.times)
        assertEquals(0, times(2))

        viewModel.onSetTimes(40)
        assertEquals(40, times(2))
    }

    @Test
    fun theCountMovesBeforeItIsSaved() = runTest {
        val slow = object : OwnDhikrRepository by own {
            override suspend fun say(id: Int) = Unit
        }
        val viewModel = open(2, slow)

        viewModel.onCount()

        assertEquals(41, viewModel.state.dhikr.times)
    }

    @Test
    fun aLowerTargetStartsTheCountAgain() = runTest {
        val viewModel = open(2)

        own.edit(2, "Alhamdulillah", 33)

        assertEquals(OwnDhikr(2, "Alhamdulillah", 33), viewModel.state.dhikr)
    }

    @Test
    fun theFormAddsAndEdits() = runTest {
        val adding = OwnDhikrFormViewModel(null, own).also { collect(it.uiState) }
        assertEquals(OwnDhikrFormUiState.Ready(null), adding.uiState.value)
        adding.onSave("Allahu akbar", 34)
        assertEquals(OwnDhikr(3, "Allahu akbar", 34), own.dhikr.value.first())

        val editing = OwnDhikrFormViewModel(1, own).also { collect(it.uiState) }
        editing.onSave("سبحان الله", null)
        assertEquals(OwnDhikr(1, "سبحان الله", null), own.dhikr.value.find { it.id == 1 })
    }

    @Test
    fun aFailedSaveKeepsTheFormOpenAndCanBeTriedAgain() = runTest {
        val form = OwnDhikrFormViewModel(null, own).also { collect(it.uiState) }
        own.canSave = false
        form.onSave("Allahu akbar", 34)
        assertEquals(OwnDhikrFormUiState.Ready(null, Saving(failures = 1)), form.uiState.value)

        own.canSave = true
        form.onSave("Allahu akbar", 34)
        form.onSave("Allahu akbar", 34)

        assertTrue((form.uiState.value as OwnDhikrFormUiState.Ready).saving.isDone)
        assertEquals(3, own.dhikr.value.size)
    }

    @Test
    fun deletingRemovesIt() = runTest {
        open(1).onDelete()

        assertEquals(listOf(2), own.dhikr.value.map { it.id })
    }

    private val OwnDhikrViewModel.state get() = checkNotNull(uiState.value)

    private fun times(id: Int) = own.dhikr.value.first { it.id == id }.times

    private fun TestScope.open(id: Int, repository: OwnDhikrRepository = own) =
        OwnDhikrViewModel(id, repository, FakeAdhkarSettingsRepository()).also { collect(it.uiState) }

    private fun TestScope.collect(flow: Flow<*>) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { flow.collect {} }
    }
}
