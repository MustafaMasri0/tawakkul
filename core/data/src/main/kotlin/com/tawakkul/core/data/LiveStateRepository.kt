package com.tawakkul.core.data

import com.tawakkul.core.navigation.LiveState
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf

interface LiveStateSource {
    val priority: Int

    val state: Flow<LiveState?>

    suspend fun dismiss(state: LiveState) = Unit
}

interface LiveStateRepository {
    val liveState: Flow<LiveState?>

    suspend fun dismiss(state: LiveState)
}

internal class PrioritisedLiveStateRepository @Inject constructor(
    private val sources: Set<@JvmSuppressWildcards LiveStateSource>,
) : LiveStateRepository {
    override val liveState: Flow<LiveState?> = sources
        .sortedByDescending(LiveStateSource::priority)
        .map(LiveStateSource::state)
        .let { flows ->
            if (flows.isEmpty()) flowOf(null) else combine(flows) { states -> states.firstNotNullOfOrNull { it } }
        }

    override suspend fun dismiss(state: LiveState) = sources.forEach { it.dismiss(state) }
}
