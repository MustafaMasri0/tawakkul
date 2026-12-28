package com.tawakkul.core.alarms.di

import android.os.SystemClock
import com.tawakkul.core.alarms.AlarmSink
import com.tawakkul.core.alarms.Announcer
import com.tawakkul.core.alarms.PhoneStart
import com.tawakkul.core.alarms.PhoneZone
import com.tawakkul.core.alarms.Ringer
import com.tawakkul.core.alarms.SystemAlarmSink
import com.tawakkul.core.alarms.SystemRinger
import com.tawakkul.core.alarms.adhan.AdhanDownloadScheduler
import com.tawakkul.core.alarms.adhan.AdhanDownloads
import com.tawakkul.core.alarms.adhan.AdhanFetcher
import com.tawakkul.core.alarms.adhan.AdhanSampler
import com.tawakkul.core.alarms.adhan.RemoteAdhanFetcher
import com.tawakkul.core.alarms.adhan.StoredAdhanDownloads
import com.tawakkul.core.alarms.adhan.TakbirSampler
import com.tawakkul.core.alarms.adhan.WorkAdhanDownloadScheduler
import com.tawakkul.core.alarms.notify.SystemAnnouncer
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import java.time.ZoneId
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AlarmScope

@Module
@InstallIn(SingletonComponent::class)
internal interface AlarmModule {
    @Binds
    fun alarmSink(sink: SystemAlarmSink): AlarmSink

    @Binds
    fun ringer(ringer: SystemRinger): Ringer

    @Binds
    fun announcer(announcer: SystemAnnouncer): Announcer

    @Binds
    fun adhanDownloads(downloads: StoredAdhanDownloads): AdhanDownloads

    @Binds
    fun adhanDownloadScheduler(scheduler: WorkAdhanDownloadScheduler): AdhanDownloadScheduler

    @Binds
    fun adhanFetcher(fetcher: RemoteAdhanFetcher): AdhanFetcher

    @Binds
    fun adhanSampler(sampler: TakbirSampler): AdhanSampler

    companion object {
        @Provides
        fun phoneZone(): PhoneZone = PhoneZone(ZoneId::systemDefault)

        @Provides
        fun phoneStart(clock: Clock): PhoneStart =
            PhoneStart { clock.instant().minusMillis(SystemClock.elapsedRealtime()) }

        @Provides
        @Singleton
        @AlarmScope
        fun alarmScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}
