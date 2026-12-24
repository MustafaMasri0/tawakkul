package com.tawakkul.feature.player

import com.tawakkul.core.audio.PlaybackStatus
import com.tawakkul.core.audio.RecitationFollow
import com.tawakkul.core.model.Revelation
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.testing.FakeQuranRepository
import com.tawakkul.core.testing.FakeRecitationPlayer
import com.tawakkul.core.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule(UnconfinedTestDispatcher())

    private val player = FakeRecitationPlayer()
    private val follow = RecitationFollow()
    private val viewModel by lazy {
        val verses = (1..7).map { ayah ->
            Verse(VerseKey(1, ayah), page = 1, juz = 1, hizbQuarter = 1, textUthmani = "")
        }
        PlayerViewModel(
            FakeQuranRepository(
                surahs = listOf(Surah(1, "", "", "", 7, Revelation.Meccan, 1)),
                verses = verses,
            ),
            player,
            follow,
        )
    }

    @Test
    fun hasNothingToShowBeforeAnythingPlays() = runTest {
        collect()

        assertEquals(PlayerUiState.NothingPlaying, viewModel.uiState.value)
    }

    @Test
    fun pausesAndResumes() = runTest {
        player.play(VerseKey(1, 2))
        collect()

        viewModel.onTogglePlay()
        assertEquals(PlaybackStatus.Paused, ready.playback.status)

        viewModel.onTogglePlay()
        assertTrue(ready.playing)
    }

    @Test
    fun showsTheVerseBeingRecited() = runTest {
        player.play(VerseKey(1, 2))
        collect()

        viewModel.onNext()
        assertEquals(VerseKey(1, 3), ready.playback.verse)

        viewModel.onSeek(FakeRecitationPlayer.VERSE_MILLIS * 4 - 100)
        assertEquals(VerseKey(1, 6), ready.playback.verse)
    }

    @Test
    fun keepsAFinishedPassageReadyToPlayAgain() = runTest {
        player.play(VerseKey(1, 2), VerseKey(1, 4))
        player.reach(VerseKey(1, 4))
        collect()

        player.finish()
        assertFalse(ready.playing)
        assertEquals(VerseKey(1, 2), ready.playback.verse)
        assertEquals(0L, ready.progress.first().elapsed)

        viewModel.onTogglePlay()
        assertEquals(VerseKey(1, 2), player.playback.value?.verse)
        assertEquals(VerseKey(1, 4), player.playback.value?.passage?.parts?.last()?.verse)
    }

    @Test
    fun readingAlongFollowsAgain() {
        viewModel.onReadAlong()

        assertTrue(follow.following.value)
    }

    private val ready get() = viewModel.uiState.value as PlayerUiState.Ready

    private fun TestScope.collect() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }
}
