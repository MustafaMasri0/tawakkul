package com.tawakkul.core.data

import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.BookText
import com.tawakkul.core.model.DailyAdhkar
import com.tawakkul.core.model.Dhikr
import com.tawakkul.core.model.DhikrCount
import com.tawakkul.core.model.SetDhikr
import com.tawakkul.core.model.SetProgress
import com.tawakkul.core.navigation.LiveState
import com.tawakkul.core.testing.FakeAdhkarProgressRepository
import com.tawakkul.core.testing.FakeAdhkarSettingsRepository
import com.tawakkul.core.testing.SettableClock
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AdhkarLiveStateTest {
    private val asr = Instant.parse("2026-12-28T11:50:00Z")
    private val dhikr = listOf(1, 2).map {
        SetDhikr(Dhikr(it, chapter = 27, parts = emptyList(), count = DhikrCount(1), source = BookText("", "")))
    }
    private val progress = FakeAdhkarProgressRepository(AdhkarSet.entries.associateWith { dhikr })
    private val settings = FakeAdhkarSettingsRepository()
    private val clock = SettableClock(asr.plusSeconds(1_800))
    private val pill = AdhkarLiveState(progress, settings, clock)

    @Test
    fun theMomentsOffersFollowEachOtherOnceFinished() = runTest {
        offer(AdhkarSet.AfterPrayer, AdhkarSet.Evening)
        assertEquals(LiveState.Adhkar(AdhkarSet.AfterPrayer), shown())

        progress.markDone(AdhkarSet.AfterPrayer, true)
        assertEquals(LiveState.Adhkar(AdhkarSet.Evening), shown())

        progress.markDone(AdhkarSet.Evening, true)
        assertNull(shown())
    }

    @Test
    fun aStartedSetComesBeforeAnyOffer() = runTest {
        offer(AdhkarSet.AfterPrayer, AdhkarSet.Evening)

        start(AdhkarSet.Evening, at = clock.now)

        assertEquals(LiveState.Adhkar(AdhkarSet.Evening, said = 1, size = 2), shown())
    }

    @Test
    fun aStartedSetLeavesWhenAnotherSetsTimeBegins() = runTest {
        start(AdhkarSet.Morning, at = asr.minusSeconds(60))
        assertEquals(AdhkarSet.Morning, (shown() as LiveState.Adhkar).set)

        progress.daily.update { it.copy(dailyTimes = mapOf(AdhkarSet.Evening to asr)) }

        assertNull(shown())
    }

    @Test
    fun aClosedSetStaysAwayUntilItIsTouchedAgain() = runTest {
        start(AdhkarSet.Evening, at = clock.now)
        clock.now = clock.now.plusSeconds(60)

        pill.dismiss(checkNotNull(shown()))
        assertNull(shown())

        start(AdhkarSet.Evening, at = clock.now.plusSeconds(60))
        assertEquals(AdhkarSet.Evening, (shown() as LiveState.Adhkar).set)
    }

    @Test
    fun aDismissedOfferComesBackInItsNextRound() = runTest {
        offer(AdhkarSet.Evening)
        pill.dismiss(checkNotNull(shown()))
        assertNull(shown())

        progress.startNewRound(AdhkarSet.Evening, asr.plusSeconds(86_400))

        assertEquals(LiveState.Adhkar(AdhkarSet.Evening), shown())
    }

    private suspend fun shown() = pill.state.first { it != null || isEmpty() }

    private fun isEmpty(): Boolean {
        val daily: DailyAdhkar = progress.daily.value
        val closed = settings.settings.value.closed
        return daily.unfinished(closed) == null && daily.offer(closed) == null
    }

    private fun offer(vararg sets: AdhkarSet) = progress.daily.update { daily ->
        daily.copy(
            sets = daily.sets.map {
                it.copy(round = asr)
            },
            offers = sets.toList(),
            dailyTimes = mapOf(AdhkarSet.Evening to asr),
        )
    }

    private fun start(set: AdhkarSet, at: Instant) = progress.change(set) { started: SetProgress ->
        started.copy(said = mapOf(1 to 1), touchedAt = at)
    }
}
