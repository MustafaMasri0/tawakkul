package com.tawakkul.core.data.di

import com.tawakkul.core.data.AdhkarLiveState
import com.tawakkul.core.data.AdhkarProgressRepository
import com.tawakkul.core.data.AdhkarRepository
import com.tawakkul.core.data.AdhkarSettingsRepository
import com.tawakkul.core.data.FavoriteDhikrRepository
import com.tawakkul.core.data.LiveStateSource
import com.tawakkul.core.data.OfflineAdhkarProgressRepository
import com.tawakkul.core.data.OfflineAdhkarRepository
import com.tawakkul.core.data.OfflineAdhkarSettingsRepository
import com.tawakkul.core.data.OfflineFavoriteDhikrRepository
import com.tawakkul.core.data.OfflineOwnDhikrRepository
import com.tawakkul.core.data.OwnDhikrRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
internal interface AdhkarModule {
    @Binds
    fun adhkarRepository(repository: OfflineAdhkarRepository): AdhkarRepository

    @Binds
    fun adhkarProgressRepository(repository: OfflineAdhkarProgressRepository): AdhkarProgressRepository

    @Binds
    fun adhkarSettingsRepository(repository: OfflineAdhkarSettingsRepository): AdhkarSettingsRepository

    @Binds
    @IntoSet
    fun adhkarLiveState(source: AdhkarLiveState): LiveStateSource

    @Binds
    fun favoriteDhikrRepository(repository: OfflineFavoriteDhikrRepository): FavoriteDhikrRepository

    @Binds
    fun ownDhikrRepository(repository: OfflineOwnDhikrRepository): OwnDhikrRepository
}
