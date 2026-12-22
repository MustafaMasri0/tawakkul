package com.tawakkul.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.tawakkul.core.database.dao.TranslationDao
import com.tawakkul.core.database.model.TranslationEntryEntity
import com.tawakkul.core.database.model.TranslationInfoEntity
import com.tawakkul.core.database.model.TranslationSearchEntity

@Database(
    entities = [TranslationInfoEntity::class, TranslationEntryEntity::class, TranslationSearchEntity::class],
    version = 2,
)
abstract class TranslationDatabase : RoomDatabase() {
    abstract fun translationDao(): TranslationDao
}
