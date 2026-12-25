package com.tawakkul.feature.player

import com.tawakkul.core.audio.ListeningControls
import com.tawakkul.core.audio.ListeningOptions
import com.tawakkul.core.audio.PlaybackStatus
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.audio.RecitationFollow
import com.tawakkul.core.audio.ReciterChoice
import com.tawakkul.core.audio.Repeats
import com.tawakkul.core.audio.Sleep
import com.tawakkul.core.audio.SleepChoice
import com.tawakkul.core.audio.SleepTimer
import com.tawakkul.core.audio.download.DownloadStatus
import com.tawakkul.core.data.QuranRepository
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.Revelation
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VersePause
import com.tawakkul.core.testing.FakeListeningSettingsRepository
import com.tawakkul.core.testing.FakeQuranRepository
import com.tawakkul.core.testing.FakeRecitationDownloads
import com.tawakkul.core.testing.FakeRecitationPlayer
import com.tawakkul.core.testing.MainDispatcherRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule(UnconfinedTestDispatcher())

    private val settings = FakeListeningSettingsRepository()
    private val downloads = FakeRecitationDownloads()
    private val player = FakeRecitationPlayer(
        recitation = { settings.reciter.value?.let(Recitation::valueOf) ?: Recitation.Alafasy },
    )
    private val follow = RecitationFollow()
    private val scope = CoroutineScope(mainDispatcher.dispatcher)
    private val controls = ListeningControls(settings, scope)
    private val sleepTimer = SleepTimer(scope)
    private val viewModel by lazy {
        val verses = (1..7).map { ayah ->
            Verse(VerseKey(1, ayah), page = 1, juz = 1, hizbQuarter = 1, textUthmani = "")
        }
        PlayerViewModel(
            SlowQuranRepository(
                FakeQuranRepository(
                    surahs = listOf(Surah(1, "", "", "", 7, Revelation.Meccan, 1)),
                    verses = verses,
                ),
            ),
            player,
            follow,
            downloads,
            sizes = { List(114) { SURAH_SIZE } },
            ReciterChoice(settings),
            controls,
            sleepTimer,
        )
    }

    @Test
    fun hasNothingToShowBeforeAnythingPlays() = runTest(mainDispatcher.dispatcher) {
        collect()

        assertEquals(PlayerUiState.NothingPlaying, viewModel.uiState.value)
    }

    @Test
    fun opensOnTheRecitationWithoutClosingFirst() = runTest(mainDispatcher.dispatcher) {
        player.play(VerseKey(1, 2))
        val states = mutableListOf<PlayerUiState>()

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.toList(states) }
        advanceTimeBy(10)

        assertFalse(PlayerUiState.NothingPlaying in states)
        assertTrue(states.last() is PlayerUiState.Ready)
    }

    @Test
    fun aFinishedPassageStaysAfterLeavingTheAppForAWhile() = runTest(mainDispatcher.dispatcher) {
        player.play(VerseKey(1, 2), VerseKey(1, 4))
        val watching = launch { viewModel.uiState.collect {} }
        advanceTimeBy(10)
        player.finish()
        advanceTimeBy(10)
        watching.cancel()
        advanceTimeBy(10_000)

        val states = mutableListOf<PlayerUiState>()
        backgroundScope.launch { viewModel.uiState.toList(states) }
        advanceTimeBy(10)

        assertFalse(PlayerUiState.NothingPlaying in states)
        assertEquals(VerseKey(1, 2), ready.playback.verse)
    }

    @Test
    fun pausesAndResumes() = runTest(mainDispatcher.dispatcher) {
        player.play(VerseKey(1, 2))
        collect()

        viewModel.onTogglePlay()
        assertEquals(PlaybackStatus.Paused, ready.playback.status)

        viewModel.onTogglePlay()
        assertTrue(ready.playing)
    }

    @Test
    fun showsTheVerseBeingRecited() = runTest(mainDispatcher.dispatcher) {
        player.play(VerseKey(1, 2))
        collect()

        viewModel.onNext()
        assertEquals(VerseKey(1, 3), ready.playback.verse)

        viewModel.onSeek(FakeRecitationPlayer.VERSE_MILLIS * 4 - 100)
        assertEquals(VerseKey(1, 6), ready.playback.verse)
    }

    @Test
    fun keepsAFinishedPassageReadyToPlayAgain() = runTest(mainDispatcher.dispatcher) {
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
    fun showsTheChosenOptions() = runTest(mainDispatcher.dispatcher) {
        player.play(VerseKey(1, 2))
        collect()

        viewModel.listening.onRepeatVerse(3)
        viewModel.listening.onRepeatRange(Repeats.ENDLESS)
        viewModel.listening.onPauseChange(VersePause.FiveSeconds)
        viewModel.listening.onSpeedChange(1.5f)
        viewModel.listening.onSleepChange(SleepChoice.EndOfRange)
        viewModel.listening.onRangeChange(2..5)

        assertEquals(ListeningOptions(3, Repeats.ENDLESS, VersePause.FiveSeconds, 1.5f), ready.options)
        assertEquals(Sleep(SleepChoice.EndOfRange), ready.sleep)
        assertEquals(2..5, ready.range)
        assertFalse(ready.endsWithSurah)
    }

    @Test
    fun readingAlongFollowsAgain() {
        viewModel.onReadAlong()

        assertTrue(follow.following.value)
    }

    @Test
    fun downloadsTheSurahBeingRecited() = runTest(mainDispatcher.dispatcher) {
        player.play(VerseKey(1, 2))
        collect()
        assertNull(ready.download)
        assertEquals(SURAH_SIZE, ready.downloadSize)

        viewModel.onDownload()
        assertEquals(DownloadStatus.WaitingForWifi, ready.download?.status)

        viewModel.onDownloadNow()
        assertEquals(DownloadStatus.Downloading, ready.download?.status)
        assertEquals(DownloadStatus.Downloading, downloads.downloads.value[Recitation.Alafasy, 1]?.status)
    }

    @Test
    fun aFinishedPassageTakesTheNewReciter() = runTest(mainDispatcher.dispatcher) {
        player.play(VerseKey(1, 2), VerseKey(1, 4))
        collect()
        player.finish()

        settings.setReciter(Recitation.Husary.name)

        assertEquals(Recitation.Husary, ready.playback.passage.recitation)
        assertEquals(VerseKey(1, 2), ready.playback.verse)
        assertEquals(VerseKey(1, 4), ready.playback.passage.parts.last().verse)
    }

    private companion object {
        const val SURAH_SIZE = 5_000_000L
    }

    private class SlowQuranRepository(private val quran: QuranRepository) : QuranRepository by quran {
        override suspend fun verse(key: VerseKey, edition: MushafEdition): Verse? {
            delay(1)
            return quran.verse(key, edition)
        }
    }

    private val TestScope.ready: PlayerUiState.Ready
        get() {
            advanceTimeBy(10)
            return viewModel.uiState.value as PlayerUiState.Ready
        }

    private fun TestScope.collect() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        advanceTimeBy(10)
    }
}
