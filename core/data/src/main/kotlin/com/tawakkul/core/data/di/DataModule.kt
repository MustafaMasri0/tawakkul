package com.tawakkul.core.data.di

import com.tawakkul.core.data.BookmarkRepository
import com.tawakkul.core.data.ListeningSettingsRepository
import com.tawakkul.core.data.LiveStateRepository
import com.tawakkul.core.data.LiveStateSource
import com.tawakkul.core.data.OfflineBookmarkRepository
import com.tawakkul.core.data.OfflineListeningSettingsRepository
import com.tawakkul.core.data.OfflineReadingPositionRepository
import com.tawakkul.core.data.OfflineReadingSettingsRepository
import com.tawakkul.core.data.OfflineRecentPlaceRepository
import com.tawakkul.core.data.OfflineRecentSearchRepository
import com.tawakkul.core.data.PrioritisedLiveStateRepository
import com.tawakkul.core.data.ReadingPositionRepository
import com.tawakkul.core.data.ReadingSettingsRepository
import com.tawakkul.core.data.RecentPlaceRepository
import com.tawakkul.core.data.RecentSearchRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import java.time.Clock

@Module
@InstallIn(SingletonComponent::class)
internal interface DataModule {
    @Binds
    fun readingPositionRepository(repository: OfflineReadingPositionRepository): ReadingPositionRepository

    @Binds
    fun bookmarkRepository(repository: OfflineBookmarkRepository): BookmarkRepository

    @Binds
    fun recentPlaceRepository(repository: OfflineRecentPlaceRepository): RecentPlaceRepository

    @Binds
    fun recentSearchRepository(repository: OfflineRecentSearchRepository): RecentSearchRepository

    @Binds
    fun readingSettingsRepository(repository: OfflineReadingSettingsRepository): ReadingSettingsRepository

    @Binds
    fun listeningSettingsRepository(repository: OfflineListeningSettingsRepository): ListeningSettingsRepository

    @Binds
    fun liveStateRepository(repository: PrioritisedLiveStateRepository): LiveStateRepository

    @Multibinds
    fun liveStateSources(): Set<LiveStateSource>

    companion object {
        @Provides
        fun clock(): Clock = Clock.systemDefaultZone()
    }
}
