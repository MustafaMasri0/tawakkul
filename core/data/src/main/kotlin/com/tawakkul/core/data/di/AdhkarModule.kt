package com.tawakkul.core.data.di

import com.tawakkul.core.data.AdhkarRepository
import com.tawakkul.core.data.OfflineAdhkarRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal interface AdhkarModule {
    @Binds
    fun adhkarRepository(repository: OfflineAdhkarRepository): AdhkarRepository
}
