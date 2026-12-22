package com.tawakkul.core.database

import android.content.Context
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.tawakkul.core.database.di.userDatabaseBuilder
import com.tawakkul.core.database.model.BookmarkEntity
import com.tawakkul.core.database.model.RecentPlaceEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UserDatabaseMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), UserDatabase::class.java)

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val databasePath = context.getDatabasePath(UserDatabase.FILE_NAME).absolutePath

    @Test
    fun keepsTheReadingPositionWhenBookmarksArrive() = runTest {
        helper.createDatabase(databasePath, 1).use { db ->
            db.execSQL("INSERT INTO reading_position (edition, surah, ayah) VALUES (1, 2, 255)")
        }

        helper.runMigrationsAndValidate(databasePath, 2, true, AddBookmarks).close()

        val database = userDatabaseBuilder(context).build()
        val position = database.readingPositionDao().observe(1).first()
        database.bookmarkDao().insert(BookmarkEntity(1, 2, 255, "Verse", 10))
        val bookmarks = database.bookmarkDao().observe(1).first()
        database.close()

        assertEquals(255, position?.ayah)
        assertEquals(listOf(BookmarkEntity(1, 2, 255, "Verse", 10)), bookmarks)
    }

    @Test
    fun keepsBookmarksAndThePositionWhenRecentPlacesArrive() = runTest {
        helper.createDatabase(databasePath, 2).use { db ->
            db.execSQL("INSERT INTO reading_position (edition, surah, ayah) VALUES (1, 2, 255)")
            db.execSQL("INSERT INTO bookmark (edition, surah, ayah, kind, created_at) VALUES (1, 18, 10, 'Verse', 7)")
        }

        helper.runMigrationsAndValidate(databasePath, 3, true, *UserDatabase.MIGRATIONS).close()

        val database = userDatabaseBuilder(context).build()
        val position = database.readingPositionDao().observe(1).first()
        val bookmarks = database.bookmarkDao().observe(1).first()
        database.recentPlaceDao().add(RecentPlaceEntity(1, 2, 255, leftAt = 10), keep = 5)
        val places = database.recentPlaceDao().observe(1).first()
        database.close()

        assertEquals(255, position?.ayah)
        assertEquals(listOf(BookmarkEntity(1, 18, 10, "Verse", 7)), bookmarks)
        assertEquals(listOf(255), places.map(RecentPlaceEntity::ayah))
    }
}
