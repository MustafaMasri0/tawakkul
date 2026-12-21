package com.tawakkul.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.tawakkul.core.database.di.userDatabaseBuilder
import com.tawakkul.core.database.model.BookmarkEntity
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

    @Test
    fun keepsTheReadingPositionWhenBookmarksArrive() = runTest {
        helper.createDatabase(UserDatabase.FILE_NAME, 1).use { db ->
            db.execSQL("INSERT INTO reading_position (edition, surah, ayah) VALUES (1, 2, 255)")
        }

        helper.runMigrationsAndValidate(UserDatabase.FILE_NAME, 2, true, *UserDatabase.MIGRATIONS).close()

        val database = userDatabaseBuilder(ApplicationProvider.getApplicationContext()).build()
        val position = database.readingPositionDao().observe(1).first()
        database.bookmarkDao().insert(BookmarkEntity(1, 2, 255, "Verse", 10))
        val bookmarks = database.bookmarkDao().observe(1).first()
        database.close()

        assertEquals(255, position?.ayah)
        assertEquals(listOf(BookmarkEntity(1, 2, 255, "Verse", 10)), bookmarks)
    }
}
