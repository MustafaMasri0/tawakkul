package com.tawakkul.core.data.di

import com.tawakkul.core.data.AlertArrivalsRepository
import com.tawakkul.core.data.AlertSettingsRepository
import com.tawakkul.core.data.CityRepository
import com.tawakkul.core.data.Compass
import com.tawakkul.core.data.GitHubIqamaSource
import com.tawakkul.core.data.HiddenProblemsRepository
import com.tawakkul.core.data.IqamaSource
import com.tawakkul.core.data.LiveStateSource
import com.tawakkul.core.data.Locator
import com.tawakkul.core.data.NetworkLocator
import com.tawakkul.core.data.OfflineAlertArrivalsRepository
import com.tawakkul.core.data.OfflineAlertSettingsRepository
import com.tawakkul.core.data.OfflineCityRepository
import com.tawakkul.core.data.OfflineHiddenProblemsRepository
import com.tawakkul.core.data.OfflinePlaceRepository
import com.tawakkul.core.data.OfflinePrayerSettingsRepository
import com.tawakkul.core.data.OfflinePrayerTimesRepository
import com.tawakkul.core.data.OfflineTimetableRepository
import com.tawakkul.core.data.PlaceRepository
import com.tawakkul.core.data.PrayerLiveState
import com.tawakkul.core.data.PrayerSettingsRepository
import com.tawakkul.core.data.PrayerTimesRepository
import com.tawakkul.core.data.SensorCompass
import com.tawakkul.core.data.TimetableRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
@Suppress("TooManyFunctions")
internal interface PrayerModule {
    @Binds
    fun cityRepository(repository: OfflineCityRepository): CityRepository

    @Binds
    fun locator(locator: NetworkLocator): Locator

    @Binds
    fun compass(compass: SensorCompass): Compass

    @Binds
    fun placeRepository(repository: OfflinePlaceRepository): PlaceRepository

    @Binds
    fun prayerTimesRepository(repository: OfflinePrayerTimesRepository): PrayerTimesRepository

    @Binds
    fun prayerSettingsRepository(repository: OfflinePrayerSettingsRepository): PrayerSettingsRepository

    @Binds
    fun timetableRepository(repository: OfflineTimetableRepository): TimetableRepository

    @Binds
    fun iqamaSource(source: GitHubIqamaSource): IqamaSource

    @Binds
    fun alertSettingsRepository(repository: OfflineAlertSettingsRepository): AlertSettingsRepository

    @Binds
    fun hiddenProblemsRepository(repository: OfflineHiddenProblemsRepository): HiddenProblemsRepository

    @Binds
    fun alertArrivalsRepository(repository: OfflineAlertArrivalsRepository): AlertArrivalsRepository

    @Binds
    @IntoSet
    fun prayerLiveState(source: PrayerLiveState): LiveStateSource
}
