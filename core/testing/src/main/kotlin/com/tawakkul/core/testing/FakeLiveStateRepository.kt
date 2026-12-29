package com.tawakkul.core.testing

import com.tawakkul.core.data.LiveStateRepository
import com.tawakkul.core.navigation.LiveState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeLiveStateRepository(state: LiveState? = null) : LiveStateRepository {
    val current = MutableStateFlow(state)

    override val liveState: Flow<LiveState?> = current

    override suspend fun dismiss(state: LiveState) {
        current.compareAndSet(state, null)
    }
}
