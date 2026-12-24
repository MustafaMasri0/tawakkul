package com.tawakkul.core.audio.di

import com.tawakkul.core.audio.NetworkMonitor
import com.tawakkul.core.audio.PlayerConnection
import com.tawakkul.core.audio.RecitationPlayer
import com.tawakkul.core.audio.SessionPlayerConnection
import com.tawakkul.core.audio.SessionRecitationPlayer
import com.tawakkul.core.audio.SystemNetworkMonitor
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AudioScope

@Module
@InstallIn(SingletonComponent::class)
internal interface AudioModule {
    @Binds
    fun recitationPlayer(player: SessionRecitationPlayer): RecitationPlayer

    @Binds
    fun networkMonitor(monitor: SystemNetworkMonitor): NetworkMonitor

    @Binds
    fun playerConnection(connection: SessionPlayerConnection): PlayerConnection

    companion object {
        @Provides
        @Singleton
        @AudioScope
        fun audioScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    }
}
