package com.tawakkul.core.database

import android.content.Context
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.tawakkul.core.database.di.userDatabaseBuilder
import com.tawakkul.core.database.model.AdhkarPlaceEntity
import com.tawakkul.core.database.model.AdhkarSaidEntity
import com.tawakkul.core.database.model.BookmarkEntity
import com.tawakkul.core.database.model.FavoriteDhikrEntity
import com.tawakkul.core.database.model.OwnDhikrEntity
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

    @Test
    fun keepsEverythingWhenAdhkarProgressArrives() = runTest {
        helper.createDatabase(databasePath, 3).use { db ->
            db.execSQL("INSERT INTO reading_position (edition, surah, ayah) VALUES (1, 2, 255)")
            db.execSQL("INSERT INTO bookmark (edition, surah, ayah, kind, created_at) VALUES (1, 18, 10, 'Verse', 7)")
            db.execSQL("INSERT INTO recent_place (edition, surah, ayah, left_at) VALUES (1, 36, 1, 9)")
        }

        helper.runMigrationsAndValidate(databasePath, 4, true, *UserDatabase.MIGRATIONS).close()

        val database = userDatabaseBuilder(context).build()
        val position = database.readingPositionDao().observe(1).first()
        val bookmarks = database.bookmarkDao().observe(1).first()
        val places = database.recentPlaceDao().observe(1).first()
        val adhkar = database.adhkarProgressDao()
        adhkar.changePlace("Morning", now = 10, round = 0L..20L) { it.copy(dhikr = 750) }
        adhkar.say("Morning", 750, now = 11, round = 0L..20L)
        val said = adhkar.observeSaid().first()
        val place = adhkar.observePlaces().first()
        database.close()

        assertEquals(255, position?.ayah)
        assertEquals(listOf(BookmarkEntity(1, 18, 10, "Verse", 7)), bookmarks)
        assertEquals(listOf(36), places.map(RecentPlaceEntity::surah))
        assertEquals(listOf(AdhkarSaidEntity("Morning", 750, 1, 11)), said)
        assertEquals(listOf(AdhkarPlaceEntity("Morning", 750, isDone = false, 11)), place)
    }

    @Test
    fun keepsEverythingWhenFavoritesAndOwnDhikrArrive() = runTest {
        helper.createDatabase(databasePath, 4).use { db ->
            db.execSQL("INSERT INTO reading_position (edition, surah, ayah) VALUES (1, 2, 255)")
            db.execSQL("INSERT INTO bookmark (edition, surah, ayah, kind, created_at) VALUES (1, 18, 10, 'Verse', 7)")
            db.execSQL("INSERT INTO recent_place (edition, surah, ayah, left_at) VALUES (1, 36, 1, 9)")
            db.execSQL("INSERT INTO adhkar_said (adhkar_set, dhikr, times, touched_at) VALUES ('Sleep', 990, 2, 8)")
            db.execSQL("INSERT INTO adhkar_place (adhkar_set, dhikr, is_done, touched_at) VALUES ('Sleep', 990, 0, 8)")
        }

        helper.runMigrationsAndValidate(databasePath, 5, true, *UserDatabase.MIGRATIONS).close()

        val database = userDatabaseBuilder(context).build()
        val position = database.readingPositionDao().observe(1).first()
        val bookmarks = database.bookmarkDao().observe(1).first()
        val places = database.recentPlaceDao().observe(1).first()
        val said = database.adhkarProgressDao().observeSaid().first()
        val place = database.adhkarProgressDao().observePlaces().first()
        database.favoriteDhikrDao().insert(FavoriteDhikrEntity(2070, savedAt = 10))
        val favorites = database.favoriteDhikrDao().observe().first()
        database.ownDhikrDao().insert(OwnDhikrEntity(text = "سبحان الله", target = null, times = 0))
        val own = database.ownDhikrDao().observe().first()
        database.close()

        assertEquals(255, position?.ayah)
        assertEquals(listOf(BookmarkEntity(1, 18, 10, "Verse", 7)), bookmarks)
        assertEquals(listOf(36), places.map(RecentPlaceEntity::surah))
        assertEquals(listOf(AdhkarSaidEntity("Sleep", 990, 2, 8)), said)
        assertEquals(listOf(AdhkarPlaceEntity("Sleep", 990, isDone = false, 8)), place)
        assertEquals(listOf(2070), favorites)
        assertEquals(listOf(OwnDhikrEntity(1, "سبحان الله", target = null, times = 0)), own)
    }
}
