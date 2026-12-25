package com.tawakkul.widgets

import com.tawakkul.core.alarms.ticks.MinuteWatcher
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
internal interface WidgetModule {
    @Binds
    @IntoSet
    fun prayerWidgets(widgets: PrayerWidgets): MinuteWatcher
}
