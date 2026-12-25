package com.tawakkul.core.alarms.di

import com.tawakkul.core.alarms.countdown.CountdownDisplay
import com.tawakkul.core.alarms.countdown.CountdownWatcher
import com.tawakkul.core.alarms.health.PhoneChecks
import com.tawakkul.core.alarms.health.SystemPhoneChecks
import com.tawakkul.core.alarms.notify.CountdownNotification
import com.tawakkul.core.alarms.silence.PhoneSilencer
import com.tawakkul.core.alarms.silence.SilenceAlarm
import com.tawakkul.core.alarms.silence.SystemPhoneSilencer
import com.tawakkul.core.alarms.silence.SystemSilenceAlarm
import com.tawakkul.core.alarms.ticks.MinuteWatcher
import com.tawakkul.core.alarms.ticks.SystemTickAlarm
import com.tawakkul.core.alarms.ticks.TickAlarm
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import dagger.multibindings.Multibinds

@Module
@InstallIn(SingletonComponent::class)
internal interface ReliabilityModule {
    @Binds
    fun tickAlarm(alarm: SystemTickAlarm): TickAlarm

    @Multibinds
    fun minuteWatchers(): Set<MinuteWatcher>

    @Binds
    @IntoSet
    fun countdownWatcher(watcher: CountdownWatcher): MinuteWatcher

    @Binds
    fun countdownDisplay(notification: CountdownNotification): CountdownDisplay

    @Binds
    fun phoneSilencer(silencer: SystemPhoneSilencer): PhoneSilencer

    @Binds
    fun silenceAlarm(alarm: SystemSilenceAlarm): SilenceAlarm

    @Binds
    fun phoneChecks(checks: SystemPhoneChecks): PhoneChecks
}
