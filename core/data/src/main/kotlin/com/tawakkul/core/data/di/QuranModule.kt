package com.tawakkul.core.data.di

import com.tawakkul.core.data.OfflineQuranRepository
import com.tawakkul.core.data.OfflineQuranSearchRepository
import com.tawakkul.core.data.OfflineTranslationRepository
import com.tawakkul.core.data.OfflineTranslationSearchRepository
import com.tawakkul.core.data.QuranRepository
import com.tawakkul.core.data.QuranSearchRepository
import com.tawakkul.core.data.TranslationRepository
import com.tawakkul.core.data.TranslationSearchRepository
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
