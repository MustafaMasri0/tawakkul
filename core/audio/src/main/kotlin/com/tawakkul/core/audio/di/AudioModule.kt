package com.tawakkul.core.audio.di

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultHttpDataSource
import com.tawakkul.core.audio.NetworkMonitor
import com.tawakkul.core.audio.PlayerConnection
import com.tawakkul.core.audio.RecitationPlayer
import com.tawakkul.core.audio.SessionPlayerConnection
import com.tawakkul.core.audio.SessionRecitationPlayer
import com.tawakkul.core.audio.SystemNetworkMonitor
import com.tawakkul.core.audio.download.DownloadScheduler
import com.tawakkul.core.audio.download.RecitationDownloads
import com.tawakkul.core.audio.download.RecitationSizes
import com.tawakkul.core.audio.download.ShippedRecitationSizes
import com.tawakkul.core.audio.download.StoredRecitationDownloads
import com.tawakkul.core.audio.download.WorkDownloadScheduler
import com.tawakkul.core.audio.sample.FatihahSampler
import com.tawakkul.core.audio.sample.RecitationSampler
import com.tawakkul.core.audio.savedOrRemoteAudio
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AudioScope

@Qualifier
@Retention(AnnotationRetention.BINARY)
internal annotation class RemoteAudio

@Qualifier
@Retention(AnnotationRetention.BINARY)
internal annotation class SavedOrRemoteAudio

@Module
@InstallIn(SingletonComponent::class)
internal interface AudioModule {
    @Binds
    fun recitationPlayer(player: SessionRecitationPlayer): RecitationPlayer

    @Binds
    fun networkMonitor(monitor: SystemNetworkMonitor): NetworkMonitor

    @Binds
    fun playerConnection(connection: SessionPlayerConnection): PlayerConnection

    @Binds
    fun recitationDownloads(downloads: StoredRecitationDownloads): RecitationDownloads

    @Binds
    fun recitationSizes(sizes: ShippedRecitationSizes): RecitationSizes

    @Binds
    fun downloadScheduler(scheduler: WorkDownloadScheduler): DownloadScheduler

    @Binds
    fun recitationSampler(sampler: FatihahSampler): RecitationSampler

    companion object {
        @Provides
        @RemoteAudio
        @OptIn(UnstableApi::class)
        fun remoteAudio(): DataSource.Factory = DefaultHttpDataSource.Factory()

        @Provides
        @SavedOrRemoteAudio
        @OptIn(UnstableApi::class)
        fun recitationAudio(@ApplicationContext context: Context): DataSource.Factory = savedOrRemoteAudio(context)

        @Provides
        @Singleton
        @AudioScope
        fun audioScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    }
}
