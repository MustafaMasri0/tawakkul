package com.tawakkul.core.database.di

import android.content.Context
import androidx.room.Room
import com.tawakkul.core.database.QuranDatabase
import com.tawakkul.core.database.dao.QuranDao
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
}

fun quranDatabaseBuilder(context: Context) = Room
    .databaseBuilder(context, QuranDatabase::class.java, QuranDatabase.FILE_NAME)
    .createFromAsset(QuranDatabase.ASSET_PATH)
    .fallbackToDestructiveMigration(dropAllTables = true)
