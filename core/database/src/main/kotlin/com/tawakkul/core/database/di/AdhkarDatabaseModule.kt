package com.tawakkul.core.database.di

import android.content.Context
import com.tawakkul.core.database.AdhkarDatabase
import com.tawakkul.core.database.UserDatabase
import com.tawakkul.core.database.dao.AdhkarDao
import com.tawakkul.core.database.dao.AdhkarProgressDao
import com.tawakkul.core.database.dao.FavoriteDhikrDao
import com.tawakkul.core.database.dao.OwnDhikrDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object AdhkarDatabaseModule {
    @Provides
    @Singleton
    fun adhkarDatabase(@ApplicationContext context: Context): AdhkarDatabase = adhkarDatabaseBuilder(context).build()

    @Provides
    fun adhkarDao(database: AdhkarDatabase): AdhkarDao = database.adhkarDao()

    @Provides
    fun adhkarProgressDao(database: UserDatabase): AdhkarProgressDao = database.adhkarProgressDao()

    @Provides
    fun favoriteDhikrDao(database: UserDatabase): FavoriteDhikrDao = database.favoriteDhikrDao()

    @Provides
    fun ownDhikrDao(database: UserDatabase): OwnDhikrDao = database.ownDhikrDao()
}
