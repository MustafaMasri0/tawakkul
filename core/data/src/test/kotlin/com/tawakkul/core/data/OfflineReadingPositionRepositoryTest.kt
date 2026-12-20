package com.tawakkul.core.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.database.UserDatabase
import com.tawakkul.core.model.VerseKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OfflineReadingPositionRepositoryTest {
    private val database = Room
        .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), UserDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    private val repository = OfflineReadingPositionRepository(database.readingPositionDao())

    @After
    fun close() = database.close()

    @Test
    fun hasNoPositionBeforeTheFirstRead() = runTest {
        assertNull(repository.position().first())
    }

    @Test
    fun keepsOnlyTheLatestPosition() = runTest {
        repository.save(VerseKey(2, 253))
        repository.save(VerseKey(3, 10))

        assertEquals(VerseKey(3, 10), repository.position().first())
    }
}
