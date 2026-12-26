package com.tawakkul.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.tawakkul.core.datastore.HiddenProblemsDataSource
import com.tawakkul.core.model.AlertProblem
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class OfflineHiddenProblemsRepositoryTest {
    private val saved = MutableStateFlow(emptyPreferences())
    private val busy = CompletableDeferred<Unit>()
    private val slow = object : DataStore<Preferences> {
        override val data = saved

        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
            busy.await()
            return transform(saved.value).also { saved.value = it }
        }
    }

    @Test
    fun aWarningPutAsideStaysPutAsideWhenTheScreenClosesStraightAway() = runTest {
        val repository = OfflineHiddenProblemsRepository(HiddenProblemsDataSource(slow))

        val screen = launch { repository.update { it + AlertProblem.Battery } }
        runCurrent()
        screen.cancel()
        busy.complete(Unit)
        advanceUntilIdle()

        assertEquals(setOf(AlertProblem.Battery), repository.problems.first())
    }
}
