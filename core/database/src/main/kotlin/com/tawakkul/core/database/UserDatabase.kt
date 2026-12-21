package com.tawakkul.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.tawakkul.core.database.dao.BookmarkDao
import com.tawakkul.core.database.dao.ReadingPositionDao
import com.tawakkul.core.database.dao.RecentPlaceDao
import com.tawakkul.core.database.model.BookmarkEntity
import com.tawakkul.core.database.model.ReadingPositionEntity
import com.tawakkul.core.database.model.RecentPlaceEntity

@Database(
    entities = [ReadingPositionEntity::class, BookmarkEntity::class, RecentPlaceEntity::class],
    version = UserDatabase.VERSION,
)
abstract class UserDatabase : RoomDatabase() {
    abstract fun readingPositionDao(): ReadingPositionDao

    abstract fun bookmarkDao(): BookmarkDao

    abstract fun recentPlaceDao(): RecentPlaceDao

    companion object {
        const val VERSION = 3
        const val FILE_NAME = "user.db"

        val MIGRATIONS = arrayOf<Migration>(AddBookmarks, AddRecentPlaces)
    }
}

internal object AddBookmarks : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `bookmark` (`edition` INTEGER NOT NULL, `surah` INTEGER NOT NULL, " +
                "`ayah` INTEGER NOT NULL, `kind` TEXT NOT NULL, `created_at` INTEGER NOT NULL, " +
                "PRIMARY KEY(`edition`, `surah`, `ayah`, `kind`))",
        )
    }
}

internal object AddRecentPlaces : Migration(startVersion = 2, endVersion = 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `recent_place` (`edition` INTEGER NOT NULL, `surah` INTEGER NOT NULL, " +
                "`ayah` INTEGER NOT NULL, `left_at` INTEGER NOT NULL, `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL)",
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_recent_place_edition_surah_ayah` " +
                "ON `recent_place` (`edition`, `surah`, `ayah`)",
        )
    }
}
