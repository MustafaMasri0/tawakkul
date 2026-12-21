package com.tawakkul.core.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.database.UserDatabase
import com.tawakkul.core.model.RecentPlace
import com.tawakkul.core.model.VerseKey
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OfflineRecentPlaceRepositoryTest {
    private val database = Room
        .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), UserDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    private val now = Instant.ofEpochSecond(100)
    private val repository =
        OfflineRecentPlaceRepository(database.recentPlaceDao(), Clock.fixed(now, ZoneOffset.UTC))

    @After
    fun close() = database.close()

    @Test
    fun keepsTheLastFivePlacesNewestFirst() = runTest {
        (1..7).forEach { repository.add(VerseKey(it, 1)) }

        assertEquals((7 downTo 3).map { RecentPlace(VerseKey(it, 1), now) }, repository.places().first())
    }

    @Test
    fun aPlaceLeftAgainMovesToTheTop() = runTest {
        repository.add(VerseKey(2, 255))
        repository.add(VerseKey(18, 10))
        repository.add(VerseKey(2, 255))

        assertEquals(listOf(VerseKey(2, 255), VerseKey(18, 10)), repository.places().first().map(RecentPlace::verse))
    }
}
