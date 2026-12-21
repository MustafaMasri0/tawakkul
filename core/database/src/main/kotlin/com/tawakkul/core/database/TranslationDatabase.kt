package com.tawakkul.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.tawakkul.core.database.dao.TranslationDao
import com.tawakkul.core.database.model.TranslationEntryEntity
import com.tawakkul.core.database.model.TranslationInfoEntity

@Database(entities = [TranslationInfoEntity::class, TranslationEntryEntity::class], version = 1)
abstract class TranslationDatabase : RoomDatabase() {
    abstract fun translationDao(): TranslationDao
}
