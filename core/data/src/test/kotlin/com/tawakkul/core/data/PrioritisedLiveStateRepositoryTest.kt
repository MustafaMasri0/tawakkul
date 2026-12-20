package com.tawakkul.core.data

import com.tawakkul.core.navigation.HubRoute
import com.tawakkul.core.navigation.LiveState
import com.tawakkul.core.navigation.PrayerRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PrioritisedLiveStateRepositoryTest {
    @Test
    fun showsNothingWhileNothingIsLive() = runTest {
        assertNull(PrioritisedLiveStateRepository(emptySet()).liveState.first())
    }

    @Test
    fun showsTheMostImportantLiveState() = runTest {
        val prayer = Source(priority = 1, LiveState("Maghrib", PrayerRoute))
        val audio = Source(priority = 5, state = null)
        val repository = PrioritisedLiveStateRepository(setOf(prayer, audio))

        assertEquals("Maghrib", repository.liveState.first()?.label)

        audio.current.value = LiveState("Al-Baqarah 255", HubRoute)

        assertEquals("Al-Baqarah 255", repository.liveState.first()?.label)
    }

    private class Source(override val priority: Int, state: LiveState?) : LiveStateSource {
        val current = MutableStateFlow(state)
        override val state: Flow<LiveState?> = current
    }
}
