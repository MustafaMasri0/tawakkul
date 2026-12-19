package com.tawakkul.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.tawakkul.core.database.dao.QuranDao
import com.tawakkul.core.database.model.EditionEntity
import com.tawakkul.core.database.model.PageLineEntity
import com.tawakkul.core.database.model.SurahEntity
import com.tawakkul.core.database.model.VerseEntity
import com.tawakkul.core.database.model.WordEntity

@Database(
    entities = [EditionEntity::class, SurahEntity::class, VerseEntity::class, WordEntity::class, PageLineEntity::class],
    version = QuranDatabase.VERSION,
)
abstract class QuranDatabase : RoomDatabase() {
    abstract fun quranDao(): QuranDao

    companion object {
        const val VERSION = 1
        const val ASSET_PATH = "databases/quran.db"
        const val FILE_NAME = "quran.db"
    }
}
