package com.tawakkul.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.tawakkul.core.prayertimes.City
import com.tawakkul.core.prayertimes.Coordinates
import com.tawakkul.core.prayertimes.Place
import java.io.IOException
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SteadyPreferencesTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun aFailureBetweenTwoValuesLosesNeither() = runTest {
        val store = ScriptedStore(
            {
                emit(numbered(1))
                throw IOException("busy")
            },
            { emit(numbered(2)) },
        )

        assertEquals(listOf(1, 2), read(SteadyPreferences(store, "test")))
    }

    @Test
    fun onlyFailuresInARowMakeTheWaitLonger() = runTest {
        val failsOnce: Read = {
            emit(numbered(1))
            throw IOException("busy")
        }
        val store = ScriptedStore(*Array(20) { failsOnce })

        read(SteadyPreferences(store, "test"), forMillis = 20 * 250L)

        assertEquals(21, store.reads)
    }

    @Test
    fun theLastGoodValueStandsInAfterAFewQuickTries() = runTest {
        val busy: Read = { throw IOException("busy") }
        val store = ScriptedStore({ emit(numbered(7)) }, busy, busy, busy, busy)
        val steady = SteadyPreferences(store, "test")
        assertEquals(7, steady.data.first()[Number])

        assertEquals(7, steady.data.first()[Number])

        assertTrue("It took $currentTime ms", currentTime < 1_000)
    }

    @Test
    fun withoutAnyGoodValueItNeverMakesOneUp() = runTest {
        val busy: Read = { throw IOException("busy") }
        val store = ScriptedStore(busy, busy, busy, busy, busy, { emit(numbered(3)) })

        assertEquals(listOf(3), read(SteadyPreferences(store, "test"), forMillis = 60_000))
    }

    @Test
    fun aHarmlessDefaultStandsInUntilTheValueIsRead() = runTest {
        val busy: Read = { throw IOException("busy") }
        val store = ScriptedStore(busy, busy, busy, busy, { emit(numbered(3)) })

        assertEquals(
            listOf(null, 3),
            read(SteadyPreferences(store, "test", fallback = emptyPreferences()), forMillis = 60_000),
        )
    }

    @Test
    fun oneFailedReadKeepsThePlace() = runTest {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            folder.newFile("place.preferences_pb").also { it.delete() }
        }
        val coordinates = Coordinates(24.7, 46.7)
        val riyadh = City("Riyadh", "الرياض", "SA", "", ZoneId.of("Asia/Riyadh"), coordinates)
        val place = Place(riyadh, coordinates, chosenByHand = true)
        PlaceDataSource(store).save(place)
        val saved = store.data.first()

        val flaky = ScriptedStore({ throw IOException("busy") }, { emit(saved) })

        assertEquals(place, PlaceDataSource(flaky).place.first())
    }

    @Test
    fun theOldListOfHiddenProblemsIsForgotten() = runTest {
        val file = folder.newFile("alerts.preferences_pb").also { it.delete() }
        val hidden = stringSetPreferencesKey("hidden_problems")
        val store = PreferenceDataStoreFactory.create(
            migrations = listOf(ForgetHiddenProblems),
            scope = backgroundScope,
        ) { file }
        store.edit { it[Number] = 1 }
        val old = preferencesOf(hidden to setOf("Battery"), Number to 1)

        assertTrue(ForgetHiddenProblems.shouldMigrate(old))
        assertEquals(store.data.first(), ForgetHiddenProblems.migrate(old))
    }

    private fun TestScope.read(steady: SteadyPreferences, forMillis: Long = 1_000): List<Int?> {
        val values = mutableListOf<Int?>()
        backgroundScope.launch { steady.data.collect { values += it[Number] } }
        advanceTimeBy(forMillis)
        runCurrent()
        return values
    }

    private class ScriptedStore(private vararg val script: Read) : DataStore<Preferences> {
        var reads = 0
            private set

        override val data: Flow<Preferences> = flow {
            script.getOrNull(reads++)?.invoke(this)
        }

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences) = error("Only read")
    }

    private companion object {
        val Number = intPreferencesKey("number")

        fun numbered(value: Int) = preferencesOf(Number to value)
    }
}

private typealias Read = suspend FlowCollector<Preferences>.() -> Unit
