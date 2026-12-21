package com.tawakkul.core.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.database.model.BookmarkEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BookmarkDaoTest {
    private val database = Room
        .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), UserDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    private val dao = database.bookmarkDao()

    @After
    fun close() = database.close()

    @Test
    fun listsNewestFirst() = runTest {
        dao.insert(BookmarkEntity(1, 2, 255, "Verse", 1))
        dao.insert(BookmarkEntity(1, 2, 253, "Page", 3))
        dao.insert(BookmarkEntity(1, 18, 10, "Verse", 2))

        assertEquals(listOf(253, 10, 255), dao.observe(1).first().map(BookmarkEntity::ayah))
    }

    @Test
    fun aVerseCanBeSavedAsAPageAndAVerseButOnlyOnceEach() = runTest {
        dao.insert(BookmarkEntity(1, 2, 253, "Page", 1))
        dao.insert(BookmarkEntity(1, 2, 253, "Verse", 2))
        dao.insert(BookmarkEntity(1, 2, 253, "Verse", 3))

        assertEquals(listOf(2L, 1L), dao.observe(1).first().map(BookmarkEntity::createdAt))
    }

    @Test
    fun removesOnlyTheGivenKind() = runTest {
        dao.insert(BookmarkEntity(1, 2, 253, "Page", 1))
        dao.insert(BookmarkEntity(1, 2, 253, "Verse", 2))

        dao.delete(1, 2, 253, "Page")

        assertEquals(listOf("Verse"), dao.observe(1).first().map(BookmarkEntity::kind))
    }
}
