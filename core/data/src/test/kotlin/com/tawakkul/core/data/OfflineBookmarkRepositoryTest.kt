package com.tawakkul.core.data

import android.database.sqlite.SQLiteFullException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.database.UserDatabase
import com.tawakkul.core.database.dao.BookmarkDao
import com.tawakkul.core.database.model.BookmarkEntity
import com.tawakkul.core.model.Bookmark
import com.tawakkul.core.model.BookmarkKind
import com.tawakkul.core.model.VerseKey
import java.time.Clock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OfflineBookmarkRepositoryTest {
    private val database = Room
        .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), UserDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    private val repository = OfflineBookmarkRepository(database.bookmarkDao(), Clock.systemUTC())

    @After
    fun close() = database.close()

    @Test
    fun aFullPhoneKeepsTheBookmarksItHadAndDoesNotFail() = runTest {
        repository.add(VerseKey(2, 255), BookmarkKind.Verse)
        val full = object : BookmarkDao by database.bookmarkDao() {
            override suspend fun insert(bookmark: BookmarkEntity) = throw SQLiteFullException()

            override suspend fun delete(edition: Int, surah: Int, ayah: Int, kind: String) = throw SQLiteFullException()
        }

        OfflineBookmarkRepository(full, Clock.systemUTC()).add(VerseKey(18, 10), BookmarkKind.Verse)
        OfflineBookmarkRepository(full, Clock.systemUTC()).remove(VerseKey(2, 255), BookmarkKind.Verse)

        assertEquals(listOf(VerseKey(2, 255)), repository.bookmarks().first().map(Bookmark::verse))
    }
}
