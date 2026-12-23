package com.tawakkul.core.data

import android.database.sqlite.SQLiteFullException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.database.DeviceDatabase
import com.tawakkul.core.database.dao.RecentSearchDao
import com.tawakkul.core.database.model.RecentSearchEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OfflineRecentSearchRepositoryTest {
    private val database = Room
        .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), DeviceDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    private val repository = OfflineRecentSearchRepository(database.recentSearchDao())

    @After
    fun close() = database.close()

    @Test
    fun keepsTheLastTenSearchesNewestFirst() = runTest {
        (1..12).forEach { repository.add("page $it") }

        assertEquals((12 downTo 3).map { "page $it" }, repository.searches.first())
    }

    @Test
    fun aRepeatedSearchMovesToTheTopWhateverItsSpaces() = runTest {
        repository.add("رحمة")
        repository.add("2:255")
        repository.add(" رحمة ")

        assertEquals(listOf("رحمة", "2:255"), repository.searches.first())
    }

    @Test
    fun ignoresABlankSearch() = runTest {
        repository.add("  ")

        assertTrue(repository.searches.first().isEmpty())
    }

    @Test
    fun removesOneOrAll() = runTest {
        listOf("رحمة", "2:255", "kahf").forEach { repository.add(it) }

        repository.remove("2:255")
        assertEquals(listOf("kahf", "رحمة"), repository.searches.first())

        repository.clear()
        assertTrue(repository.searches.first().isEmpty())
    }

    @Test
    fun aFullPhoneKeepsNothingButDoesNotFail() = runTest {
        val full = object : RecentSearchDao by database.recentSearchDao() {
            override suspend fun add(search: RecentSearchEntity, keep: Int) = throw SQLiteFullException()
        }

        OfflineRecentSearchRepository(full).add("رحمة")

        assertTrue(repository.searches.first().isEmpty())
    }

    @Test
    fun aFullPhoneRemovesNothingButDoesNotFail() = runTest {
        repository.add("رحمة")
        val full = object : RecentSearchDao by database.recentSearchDao() {
            override suspend fun delete(query: String) = throw SQLiteFullException()

            override suspend fun clear() = throw SQLiteFullException()
        }

        OfflineRecentSearchRepository(full).remove("رحمة")
        OfflineRecentSearchRepository(full).clear()

        assertEquals(listOf("رحمة"), repository.searches.first())
    }
}
