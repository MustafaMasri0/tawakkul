package com.tawakkul.core.quran.di

import com.tawakkul.core.quran.OfflineQuranRepository
import com.tawakkul.core.quran.OfflineQuranSearchRepository
import com.tawakkul.core.quran.OfflineTranslationRepository
import com.tawakkul.core.quran.OfflineTranslationSearchRepository
import com.tawakkul.core.quran.QuranRepository
import com.tawakkul.core.quran.QuranSearchRepository
import com.tawakkul.core.quran.TranslationRepository
import com.tawakkul.core.quran.TranslationSearchRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal interface QuranModule {
    @Binds
    fun quranRepository(repository: OfflineQuranRepository): QuranRepository

    @Binds
    fun translationRepository(repository: OfflineTranslationRepository): TranslationRepository

    @Binds
    fun quranSearchRepository(repository: OfflineQuranSearchRepository): QuranSearchRepository

    @Binds
    fun translationSearchRepository(repository: OfflineTranslationSearchRepository): TranslationSearchRepository
}
