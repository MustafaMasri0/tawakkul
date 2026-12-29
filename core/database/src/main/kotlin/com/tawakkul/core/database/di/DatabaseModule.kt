package com.tawakkul.core.database.di

import android.content.Context
import androidx.room.Room
import com.tawakkul.core.database.AdhkarDatabase
import com.tawakkul.core.database.DeviceDatabase
import com.tawakkul.core.database.QuranDatabase
import com.tawakkul.core.database.UserDatabase
import com.tawakkul.core.database.dao.AdhkarDao
import com.tawakkul.core.database.dao.BookmarkDao
import com.tawakkul.core.database.dao.QuranDao
import com.tawakkul.core.database.dao.QuranSearchDao
import com.tawakkul.core.database.dao.ReadingPositionDao
import com.tawakkul.core.database.dao.RecentPlaceDao
import com.tawakkul.core.database.dao.RecentSearchDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object DatabaseModule {
    @Provides
    @Singleton
    fun quranDatabase(@ApplicationContext context: Context): QuranDatabase = quranDatabaseBuilder(context).build()

    @Provides
    fun quranDao(database: QuranDatabase): QuranDao = database.quranDao()

    @Provides
    fun quranSearchDao(database: QuranDatabase): QuranSearchDao = database.quranSearchDao()

    @Provides
    @Singleton
    fun adhkarDatabase(@ApplicationContext context: Context): AdhkarDatabase = adhkarDatabaseBuilder(context).build()

    @Provides
    fun adhkarDao(database: AdhkarDatabase): AdhkarDao = database.adhkarDao()

    @Provides
    @Singleton
    fun userDatabase(@ApplicationContext context: Context): UserDatabase = userDatabaseBuilder(context).build()

    @Provides
    fun readingPositionDao(database: UserDatabase): ReadingPositionDao = database.readingPositionDao()

    @Provides
    fun bookmarkDao(database: UserDatabase): BookmarkDao = database.bookmarkDao()

    @Provides
    fun recentPlaceDao(database: UserDatabase): RecentPlaceDao = database.recentPlaceDao()

    @Provides
    @Singleton
    fun deviceDatabase(@ApplicationContext context: Context): DeviceDatabase =
        Room.databaseBuilder(context, DeviceDatabase::class.java, DeviceDatabase.FILE_NAME).build()

    @Provides
    fun recentSearchDao(database: DeviceDatabase): RecentSearchDao = database.recentSearchDao()
}

fun userDatabaseBuilder(context: Context) = Room
    .databaseBuilder(context, UserDatabase::class.java, UserDatabase.FILE_NAME)
    .addMigrations(*UserDatabase.MIGRATIONS)

fun quranDatabaseBuilder(context: Context) = Room
    .databaseBuilder(context, QuranDatabase::class.java, QuranDatabase.FILE_NAME)
    .createFromAsset(QuranDatabase.ASSET_PATH)
    .fallbackToDestructiveMigration(dropAllTables = true)

fun adhkarDatabaseBuilder(context: Context) = Room
    .databaseBuilder(context, AdhkarDatabase::class.java, AdhkarDatabase.FILE_NAME)
    .createFromAsset(AdhkarDatabase.ASSET_PATH)
    .fallbackToDestructiveMigration(dropAllTables = true)
