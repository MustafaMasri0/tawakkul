package com.tawakkul.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.tawakkul.core.database.dao.ReadingPositionDao
import com.tawakkul.core.database.model.ReadingPositionEntity

@Database(entities = [ReadingPositionEntity::class], version = UserDatabase.VERSION)
abstract class UserDatabase : RoomDatabase() {
    abstract fun readingPositionDao(): ReadingPositionDao

    companion object {
        const val VERSION = 1
        const val FILE_NAME = "user.db"
    }
}
