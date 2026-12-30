package com.tawakkul.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.tawakkul.core.database.dao.AdhkarProgressDao
import com.tawakkul.core.database.dao.BookmarkDao
import com.tawakkul.core.database.dao.FavoriteDhikrDao
import com.tawakkul.core.database.dao.OwnDhikrDao
import com.tawakkul.core.database.dao.ReadingPositionDao
import com.tawakkul.core.database.dao.RecentPlaceDao
import com.tawakkul.core.database.model.AdhkarPlaceEntity
import com.tawakkul.core.database.model.AdhkarSaidEntity
import com.tawakkul.core.database.model.BookmarkEntity
import com.tawakkul.core.database.model.FavoriteDhikrEntity
import com.tawakkul.core.database.model.OwnDhikrEntity
import com.tawakkul.core.database.model.ReadingPositionEntity
import com.tawakkul.core.database.model.RecentPlaceEntity

@Database(
    entities = [
        ReadingPositionEntity::class,
        BookmarkEntity::class,
        RecentPlaceEntity::class,
        AdhkarSaidEntity::class,
        AdhkarPlaceEntity::class,
        FavoriteDhikrEntity::class,
        OwnDhikrEntity::class,
    ],
    version = UserDatabase.VERSION,
)
abstract class UserDatabase : RoomDatabase() {
    abstract fun readingPositionDao(): ReadingPositionDao

    abstract fun bookmarkDao(): BookmarkDao

    abstract fun recentPlaceDao(): RecentPlaceDao

    abstract fun adhkarProgressDao(): AdhkarProgressDao

    abstract fun favoriteDhikrDao(): FavoriteDhikrDao

    abstract fun ownDhikrDao(): OwnDhikrDao

    companion object {
        const val VERSION = 5
        const val FILE_NAME = "user.db"

        val MIGRATIONS = arrayOf<Migration>(AddBookmarks, AddRecentPlaces, AddAdhkarProgress, AddKeptDhikr)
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

internal object AddAdhkarProgress : Migration(startVersion = 3, endVersion = 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `adhkar_said` (`adhkar_set` TEXT NOT NULL, `dhikr` INTEGER NOT NULL, " +
                "`times` INTEGER NOT NULL, `touched_at` INTEGER NOT NULL, PRIMARY KEY(`adhkar_set`, `dhikr`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `adhkar_place` (`adhkar_set` TEXT NOT NULL, `dhikr` INTEGER, " +
                "`is_done` INTEGER NOT NULL, `touched_at` INTEGER NOT NULL, PRIMARY KEY(`adhkar_set`))",
        )
    }
}

internal object AddKeptDhikr : Migration(startVersion = 4, endVersion = 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `favorite_dhikr` (`dhikr` INTEGER NOT NULL, `saved_at` INTEGER NOT NULL, " +
                "PRIMARY KEY(`dhikr`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `own_dhikr` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`text` TEXT NOT NULL, `target` INTEGER, `times` INTEGER NOT NULL)",
        )
    }
}
