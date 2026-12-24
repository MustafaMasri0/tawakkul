package com.tawakkul.core.audio

import com.tawakkul.core.audio.di.AudioScope
import com.tawakkul.core.data.ListeningSettingsRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Singleton
class MobileDataGate @Inject constructor(
    network: NetworkMonitor,
    private val headphones: HeadphoneMonitor,
    private val settings: ListeningSettingsRepository,
    @AudioScope private val scope: CoroutineScope,
) {
    private val listenAnyway = MutableStateFlow(false)
    private val refusals = MutableSharedFlow<Boolean>(extraBufferCapacity = 1)
    private val waiting = MutableStateFlow(0)

    val asking: Flow<Boolean> = waiting.map { it > 0 }.distinctUntilChanged()

    internal val blocked: Flow<Boolean> =
        combine(network.connection, settings.mobileDataAllowed, listenAnyway) { connection, allowed, answered ->
            connection == Connection.MobileData && !allowed && !answered
        }.distinctUntilChanged()

    fun listen() {
        listenAnyway.value = true
        scope.launch { settings.allowMobileData() }
    }

    fun waitForWifi() {
        refusals.tryEmit(false)
    }

    internal suspend fun pass(): Boolean {
        if (!blocked.first()) return true
        waiting.update { it + 1 }
        try {
            return merge(refusals, headphones.unplugged.map { false }, blocked.filterNot { it }.map { true }).first()
        } finally {
            waiting.update { it - 1 }
        }
    }
}
