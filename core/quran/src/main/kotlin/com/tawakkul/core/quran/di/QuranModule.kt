package com.tawakkul.core.quran.di

import com.tawakkul.core.quran.OfflineQuranRepository
import com.tawakkul.core.quran.QuranRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal interface QuranModule {
    @Binds
    fun quranRepository(repository: OfflineQuranRepository): QuranRepository
}
