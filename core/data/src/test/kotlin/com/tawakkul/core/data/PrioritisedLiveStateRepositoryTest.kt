package com.tawakkul.core.data

import com.tawakkul.core.model.Prayer
import com.tawakkul.core.navigation.LiveState
import java.time.LocalTime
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
        val prayer = Source(priority = 1, LiveState.SetPrayerTimes)
        val audio = Source(priority = 5, state = null)
        val repository = PrioritisedLiveStateRepository(setOf(prayer, audio))

        assertEquals(LiveState.SetPrayerTimes, repository.liveState.first())

        val maghrib = LiveState.NextPrayer(Prayer.Maghrib, isJumuah = false, LocalTime.of(17, 35), countdown = null)
        audio.current.value = maghrib

        assertEquals(maghrib, repository.liveState.first())
    }

    private class Source(override val priority: Int, state: LiveState?) : LiveStateSource {
        val current = MutableStateFlow(state)
        override val state: Flow<LiveState?> = current
    }
}
