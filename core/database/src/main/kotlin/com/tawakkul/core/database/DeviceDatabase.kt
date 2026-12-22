package com.tawakkul.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.tawakkul.core.database.dao.RecentSearchDao
import com.tawakkul.core.database.model.RecentSearchEntity

@Database(entities = [RecentSearchEntity::class], version = DeviceDatabase.VERSION)
abstract class DeviceDatabase : RoomDatabase() {
    abstract fun recentSearchDao(): RecentSearchDao

    companion object {
        const val VERSION = 1
        const val FILE_NAME = "device.db"
    }
}
