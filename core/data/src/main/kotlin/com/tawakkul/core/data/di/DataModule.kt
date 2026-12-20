package com.tawakkul.core.data.di

import com.tawakkul.core.data.LiveStateRepository
import com.tawakkul.core.data.LiveStateSource
import com.tawakkul.core.data.OfflineReadingPositionRepository
import com.tawakkul.core.data.OfflineReadingSettingsRepository
import com.tawakkul.core.data.PrioritisedLiveStateRepository
import com.tawakkul.core.data.ReadingPositionRepository
import com.tawakkul.core.data.ReadingSettingsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds

@Module
@InstallIn(SingletonComponent::class)
internal interface DataModule {
    @Binds
    fun readingPositionRepository(repository: OfflineReadingPositionRepository): ReadingPositionRepository

    @Binds
    fun readingSettingsRepository(repository: OfflineReadingSettingsRepository): ReadingSettingsRepository

    @Binds
    fun liveStateRepository(repository: PrioritisedLiveStateRepository): LiveStateRepository

    @Multibinds
    fun liveStateSources(): Set<LiveStateSource>
}
