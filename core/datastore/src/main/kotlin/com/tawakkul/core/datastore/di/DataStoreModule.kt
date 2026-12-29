package com.tawakkul.core.datastore.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class PlaceStore

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class PrayerSettingsStore

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AlertStore

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class HiddenProblemsStore

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AlertArrivalsStore

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AdhkarSettingsStore

@Module
@InstallIn(SingletonComponent::class)
internal object DataStoreModule {
    @Provides
    @Singleton
    fun readingSettingsDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        ) { context.preferencesDataStoreFile("reading_settings") }

    @Provides
    @Singleton
    @PlaceStore
    fun placeDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        ) { context.preferencesDataStoreFile("prayer_place") }

    @Provides
    @Singleton
    @PrayerSettingsStore
    fun prayerSettingsDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        ) { context.preferencesDataStoreFile("prayer_settings") }

    @Provides
    @Singleton
    @AlertStore
    fun alertDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        ) { context.preferencesDataStoreFile("prayer_alerts") }

    @Provides
    @Singleton
    @HiddenProblemsStore
    fun hiddenProblemsDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        ) { context.preferencesDataStoreFile("hidden_problems") }

    @Provides
    @Singleton
    @AlertArrivalsStore
    fun alertArrivalsDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        ) { context.preferencesDataStoreFile("alert_arrivals") }

    @Provides
    @Singleton
    @AdhkarSettingsStore
    fun adhkarSettingsDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        ) { context.preferencesDataStoreFile("adhkar_settings") }
}
