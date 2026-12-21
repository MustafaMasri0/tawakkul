package com.tawakkul.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.tawakkul.core.database.dao.BookmarkDao
import com.tawakkul.core.database.dao.ReadingPositionDao
import com.tawakkul.core.database.model.BookmarkEntity
import com.tawakkul.core.database.model.ReadingPositionEntity

@Database(entities = [ReadingPositionEntity::class, BookmarkEntity::class], version = UserDatabase.VERSION)
abstract class UserDatabase : RoomDatabase() {
    abstract fun readingPositionDao(): ReadingPositionDao

    abstract fun bookmarkDao(): BookmarkDao

    companion object {
        const val VERSION = 2
        const val FILE_NAME = "user.db"

        val MIGRATIONS = arrayOf<Migration>(AddBookmarks)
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
