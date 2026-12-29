package com.tawakkul.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.tawakkul.core.database.dao.AdhkarDao
import com.tawakkul.core.database.model.AdhkarSetDhikrEntity
import com.tawakkul.core.database.model.ChapterEntity
import com.tawakkul.core.database.model.DhikrEntity
import com.tawakkul.core.database.model.DhikrPartEntity
import com.tawakkul.core.database.model.DhikrSearchEntity

@Database(
    entities = [
        ChapterEntity::class, DhikrEntity::class, DhikrPartEntity::class, AdhkarSetDhikrEntity::class,
        DhikrSearchEntity::class,
    ],
    version = AdhkarDatabase.VERSION,
)
abstract class AdhkarDatabase : RoomDatabase() {
    abstract fun adhkarDao(): AdhkarDao

    companion object {
        const val VERSION = 1
        const val ASSET_PATH = "databases/adhkar.db"
        const val FILE_NAME = "adhkar.db"
    }
}
