package com.tawakkul.core.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.database.UserDatabase
import com.tawakkul.core.model.OwnDhikr
import com.tawakkul.core.testing.SettableClock
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OfflineOwnDhikrRepositoryTest {
    private val database = Room
        .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), UserDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    private val repository = OfflineOwnDhikrRepository(database.ownDhikrDao())

    @After
    fun close() = database.close()

    private suspend fun only() = repository.dhikr.first().single()

    @Test
    fun theCountIsKeptUntilTheTargetThenStartsFresh() = runTest {
        repository.add("سبحان الله", target = 3)
        val id = only().id

        repeat(2) { repository.say(id) }
        assertEquals(2, only().times)

        repository.say(id)
        assertEquals(0, only().times)
    }

    @Test
    fun withoutATargetTheCountNeverEnds() = runTest {
        repository.add("سبحان الله", target = null)
        val id = only().id

        repeat(150) { repository.say(id) }
        assertEquals(150, only().times)

        repository.setTimes(id, 0)
        assertEquals(0, only().times)
    }

    @Test
    fun editingKeepsACountThatStillFitsTheTarget() = runTest {
        repository.add("سبحان الله", target = null)
        val id = only().id
        repeat(40) { repository.say(id) }

        repository.edit(id, "الحمد لله", target = 100)
        assertEquals(OwnDhikr(id, "الحمد لله", target = 100, times = 40), only())

        repository.edit(id, "الحمد لله", target = 33)
        assertEquals(0, only().times)
    }

    @Test
    fun theNewestComesFirstAndADeletedOneIsGone() = runTest {
        repository.add("first", target = null)
        repository.add("second", target = 10)
        assertEquals(listOf("second", "first"), repository.dhikr.first().map(OwnDhikr::text))

        repository.delete(repository.dhikr.first().first().id)
        assertEquals("first", only().text)
    }

    @Test
    fun favoritesComeNewestFirstAndAreSavedOnce() = runTest {
        val clock = SettableClock(Instant.ofEpochMilli(1))
        val favorites = OfflineFavoriteDhikrRepository(database.favoriteDhikrDao(), clock)
        favorites.add(2070)
        clock.now = Instant.ofEpochMilli(2)
        favorites.add(750)
        favorites.add(2070)
        assertEquals(listOf(750, 2070), favorites.favorites.first())

        favorites.remove(750)
        assertEquals(listOf(2070), favorites.favorites.first())
    }
}
