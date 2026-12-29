package com.tawakkul.core.data

import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.model.DailyAdhkar
import com.tawakkul.core.navigation.LiveState
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onStart

internal class AdhkarLiveState @Inject constructor(
    progress: AdhkarProgressRepository,
    private val settings: AdhkarSettingsRepository,
    private val clock: Clock,
) : LiveStateSource {
    override val priority = 1

    override val state: Flow<LiveState?> = combine(progress.daily, settings.settings, ::liveState)
        .onStart { emit(null) }
        .distinctUntilChanged()

    override suspend fun dismiss(state: LiveState) {
        if (state is LiveState.Adhkar) settings.update { it.copy(closed = it.closed + (state.set to clock.instant())) }
    }

    private fun liveState(daily: DailyAdhkar, settings: AdhkarSettings): LiveState? {
        daily.unfinished(settings.closed)?.let {
            return LiveState.Adhkar(it.set, it.saidCount, it.dhikr.size)
        }
        return daily.offer(settings.closed)?.let { LiveState.Adhkar(it.set) }
    }
}
