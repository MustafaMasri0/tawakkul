package com.tawakkul.core.database.di

import android.content.Context
import androidx.room.Room
import com.tawakkul.core.database.QuranDatabase
import com.tawakkul.core.database.UserDatabase
import com.tawakkul.core.database.dao.BookmarkDao
import com.tawakkul.core.database.dao.QuranDao
import com.tawakkul.core.database.dao.QuranSearchDao
import com.tawakkul.core.database.dao.ReadingPositionDao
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
    fun userDatabase(@ApplicationContext context: Context): UserDatabase = userDatabaseBuilder(context).build()

    @Provides
    fun readingPositionDao(database: UserDatabase): ReadingPositionDao = database.readingPositionDao()

    @Provides
    fun bookmarkDao(database: UserDatabase): BookmarkDao = database.bookmarkDao()
}

fun userDatabaseBuilder(context: Context) = Room
    .databaseBuilder(context, UserDatabase::class.java, UserDatabase.FILE_NAME)
    .addMigrations(*UserDatabase.MIGRATIONS)

fun quranDatabaseBuilder(context: Context) = Room
    .databaseBuilder(context, QuranDatabase::class.java, QuranDatabase.FILE_NAME)
    .createFromAsset(QuranDatabase.ASSET_PATH)
    .fallbackToDestructiveMigration(dropAllTables = true)
