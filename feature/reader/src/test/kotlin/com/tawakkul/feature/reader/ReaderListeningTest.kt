package com.tawakkul.feature.reader

import androidx.lifecycle.SavedStateHandle
import com.tawakkul.core.audio.PlaybackStatus
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.audio.RecitationFollow
import com.tawakkul.core.audio.RecitationPlayer
import com.tawakkul.core.audio.SleepChoice
import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.model.ReadingView
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.WordRange
import com.tawakkul.core.navigation.ReaderRoute
import com.tawakkul.core.testing.FakeBookmarkRepository
import com.tawakkul.core.testing.FakeListeningSettingsRepository
import com.tawakkul.core.testing.FakeLiveStateRepository
import com.tawakkul.core.testing.FakeReadingPositionRepository
import com.tawakkul.core.testing.FakeReadingSettingsRepository
import com.tawakkul.core.testing.FakeRecentPlaceRepository
import com.tawakkul.core.testing.FakeRecitationPlayer
import com.tawakkul.core.testing.FakeTranslationRepository
import com.tawakkul.core.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReaderListeningTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule(UnconfinedTestDispatcher())

    private val positions = FakeReadingPositionRepository()
    private val settings = FakeReadingSettingsRepository()
    private val listeningSettings = FakeListeningSettingsRepository()
    private val player = FakeRecitationPlayer(surahLength = 8)
    private val follow = RecitationFollow()

    @Test
    fun playStartsAtTheFirstVerseOfThePage() = runTest {
        val viewModel = reading(VerseKey(2, 4))

        viewModel.onPlay(page = 3, top = null)

        val recitation = checkNotNull(ready(viewModel).recitation)
        assertEquals(VerseKey(2, 3), recitation.spot.verse.key)
        assertEquals(VerseKey(2, 8), player.playback.value?.passage?.parts?.last()?.verse)
        assertTrue(recitation.following)
        assertEquals(setOf(VerseKey(2, 3)), ready(viewModel).highlights)
    }

    @Test
    fun playInAScrollingViewStartsAtTheTopVerse() = runTest {
        settings.current.value = ReadingSettings(view = ReadingView.Flowing)
        val viewModel = reading(VerseKey(2, 3))

        viewModel.onPlay(page = 3, top = VerseKey(2, 4))

        assertEquals(VerseKey(2, 4), player.playback.value?.verse)
    }

    @Test
    fun aSelectionPlaysOnlyItself() = runTest {
        val viewModel = reading(VerseKey(2, 3))

        viewModel.onPlayVerses(VerseKey(2, 3), VerseKey(2, 5))

        assertEquals(VerseKey(2, 5), player.playback.value?.passage?.parts?.last()?.verse)
    }

    @Test
    fun thePageAndReadingPositionFollowTheRecitation() = runTest {
        val viewModel = reading(VerseKey(2, 3))
        viewModel.onPlay(page = 3, top = null)

        player.reach(VerseKey(2, 5))

        assertEquals(4, ready(viewModel).page)
        assertEquals(VerseKey(2, 5), positions.saved.value)
        assertFalse(ready(viewModel).canReturnToRecitation)
    }

    @Test
    fun turningThePageStopsTheFollowingButNotTheSound() = runTest {
        val viewModel = reading(VerseKey(2, 3))
        viewModel.onPlay(page = 3, top = null)

        viewModel.onPageSettled(10)
        player.reach(VerseKey(2, 6))

        val state = ready(viewModel)
        assertEquals(10, state.page)
        assertTrue(state.canReturnToRecitation)
        assertEquals(PlaybackStatus.Playing, state.recitation?.status)
        assertEquals(VerseKey(3, 5), positions.saved.value)
    }

    @Test
    fun scrollingAwayWithinThePageStopsTheFollowing() = runTest {
        val viewModel = reading(VerseKey(2, 3))
        viewModel.onPlay(page = 3, top = null)

        viewModel.onPageSettled(3)

        assertTrue(ready(viewModel).canReturnToRecitation)
    }

    @Test
    fun aRecitationThatStartsAfterLeavingKeepsTheReadingPosition() = runTest {
        val viewModel = reading(VerseKey(2, 3), playsAtOnce = false)
        viewModel.onPlay(page = 3, top = null)

        viewModel.onHidden()
        player.play(VerseKey(2, 3))
        player.reach(VerseKey(2, 7))
        viewModel.onShown(3..3)

        assertEquals(VerseKey(2, 3), positions.saved.value)
        assertEquals(3, ready(viewModel).page)
        assertTrue(ready(viewModel).canReturnToRecitation)
    }

    @Test
    fun theChipReturnsToTheVerseAndFollowsAgain() = runTest {
        val viewModel = reading(VerseKey(2, 3))
        viewModel.onPlay(page = 3, top = null)
        viewModel.onPageSettled(10)
        player.reach(VerseKey(2, 6))

        viewModel.onBackToRecitation()
        assertEquals(4, ready(viewModel).page)

        player.reach(VerseKey(2, 7))
        assertEquals(5, ready(viewModel).page)
        assertFalse(ready(viewModel).canReturnToRecitation)
    }

    @Test
    fun listeningInThePocketKeepsTheReadingPosition() = runTest {
        val viewModel = reading(VerseKey(2, 3))
        viewModel.onPlay(page = 3, top = null)

        viewModel.onHidden()
        player.reach(VerseKey(2, 7))
        assertEquals(VerseKey(2, 3), positions.saved.value)

        viewModel.onShown(3..3)
        assertEquals(3, ready(viewModel).page)
        assertTrue(ready(viewModel).canReturnToRecitation)
    }

    @Test
    fun aShortLookAwayKeepsFollowing() = runTest {
        val viewModel = reading(VerseKey(2, 3))
        viewModel.onPlay(page = 3, top = null)

        viewModel.onHidden()
        player.reach(VerseKey(2, 4))
        viewModel.onShown(3..3)

        assertFalse(ready(viewModel).canReturnToRecitation)
        assertEquals(VerseKey(2, 4), positions.saved.value)
    }

    @Test
    fun reopeningAfterLeavingWithBackKeepsFollowing() = runTest {
        val left = reading(VerseKey(2, 3))
        left.onPlay(page = 3, top = null)
        left.onHidden()

        val reopened = viewModel(ReaderRoute())
        reopened.onShown(3..3)

        assertFalse(ready(reopened).canReturnToRecitation)
    }

    @Test
    fun jumpingAwayDoesNotFollowOnReturn() = runTest {
        val left = reading(VerseKey(2, 3))
        left.onPlay(page = 3, top = null)
        left.onHidden()

        val jumped = viewModel(ReaderRoute(VerseKey(2, 3)))
        jumped.onShown(3..3)

        assertTrue(ready(jumped).canReturnToRecitation)
    }

    @Test
    fun askingToFollowFromElsewhereOpensTheRecitedPage() = runTest {
        val viewModel = reading(VerseKey(2, 3))
        viewModel.onPlay(page = 3, top = null)
        viewModel.onHidden()
        player.reach(VerseKey(2, 7))

        follow.start()
        viewModel.onShown(3..3)

        assertEquals(5, ready(viewModel).page)
    }

    @Test
    fun aJumpStopsTheFollowingAndKeepsThePlaceUntilThePageTurns() = runTest {
        val first = reading(VerseKey(2, 1))
        first.onPlay(page = 2, top = null)

        val jumped = viewModel(ReaderRoute(VerseKey(2, 5)))
        jumped.onShown(4..4)
        assertEquals(4, ready(jumped).page)
        assertTrue(ready(jumped).canReturnToRecitation)

        jumped.onPlay(page = 4, top = null)
        assertEquals(VerseKey(2, 1), ready(jumped).readingPosition)

        player.reach(VerseKey(2, 7))
        assertEquals(VerseKey(2, 7), ready(jumped).readingPosition)
    }

    @Test
    fun theBasmalaHighlightsItsOwnLine() = runTest {
        val viewModel = reading(VerseKey(2, 1))

        player.playback.value = FakeRecitationPlayer.playbackOf(VerseKey(2, 1), last = 8, basmala = true)
        assertEquals(2, ready(viewModel).highlightedBasmala)
        assertEquals(emptySet<VerseKey>(), ready(viewModel).highlights)

        player.next()
        assertNull(ready(viewModel).highlightedBasmala)
        assertEquals(setOf(VerseKey(2, 1)), ready(viewModel).highlights)
    }

    @Test
    fun aNewReciterAfterARefusedPlayLeavesTheReaderWhereItIs() = runTest {
        val viewModel = reading(VerseKey(2, 3), playsAtOnce = false)
        player.play(VerseKey(2, 3))
        viewModel.onPageSettled(10)
        player.pause()
        viewModel.onPlayVerses(VerseKey(3, 5), VerseKey(3, 5))

        player.playback.update { it?.run { copy(passage = passage.copy(recitation = Recitation.Husary)) } }

        assertEquals(10, ready(viewModel).page)
        assertTrue(ready(viewModel).canReturnToRecitation)
    }

    @Test
    fun theEndOfTheSurahClearsTheRecitation() = runTest {
        val viewModel = reading(VerseKey(2, 3))
        viewModel.onPlay(page = 3, top = null)

        player.finish()

        val state = ready(viewModel)
        assertNull(state.recitation)
        assertFalse(state.canReturnToRecitation)
        assertEquals(emptySet<VerseKey>(), state.highlights)
    }

    @Test
    fun theHighlightedWordFollowsTheSetting() = runTest {
        val viewModel = reading(VerseKey(2, 3))
        viewModel.onPlay(page = 3, top = null)
        val word = WordRange(VerseKey(2, 3), 2..2)
        player.words.value = word
        val recitation = checkNotNull(ready(viewModel).recitation)
        assertEquals(word, recitation.words.first())

        listeningSettings.setWordHighlight(false)

        assertNull(recitation.words.first())
        assertTrue(ready(viewModel).canTapWords)
    }

    @Test
    fun tappingAWordMovesTheRecitationAndFollowsAgain() = runTest {
        val viewModel = reading(VerseKey(2, 3))
        viewModel.onPlay(page = 3, top = null)
        viewModel.onPageSettled(5)
        assertTrue(ready(viewModel).canReturnToRecitation)

        viewModel.onTapWord(VerseKey(2, 7), 4)

        assertEquals(listOf(VerseKey(2, 7) to 4), player.movedTo)
        assertFalse(ready(viewModel).canReturnToRecitation)
        assertEquals(VerseKey(2, 7), positions.saved.value)
    }

    @Test
    fun turningThePageForgetsATappedWordThatWasNeverRecited() = runTest {
        val viewModel = reading(VerseKey(2, 3), playsAtOnce = false)
        player.play(VerseKey(2, 3))
        viewModel.onTapWord(VerseKey(2, 7), 2)
        viewModel.onPageSettled(10)

        player.reach(VerseKey(2, 7))

        assertEquals(10, ready(viewModel).page)
    }

    @Test
    fun wordsAreOnlyTappableWhileReciting() = runTest {
        val viewModel = reading(VerseKey(2, 3))
        assertFalse(ready(viewModel).canTapWords)

        viewModel.onPlay(page = 3, top = null)
        assertTrue(ready(viewModel).canTapWords)

        player.pause()
        assertFalse(ready(viewModel).canTapWords)
    }

    private class WaitingPlayer(player: RecitationPlayer) : RecitationPlayer by player {
        override fun play(from: VerseKey, to: VerseKey?, again: Boolean, sleep: SleepChoice?) = Unit

        override fun moveTo(verse: VerseKey, word: Int) = Unit
    }

    private fun TestScope.reading(position: VerseKey, playsAtOnce: Boolean = true): ReaderViewModel {
        positions.saved.value = position
        val viewModel = viewModel(ReaderRoute(), if (playsAtOnce) player else WaitingPlayer(player))
        viewModel.onShown(ready(viewModel).page.let { it..it })
        return viewModel
    }

    private fun viewModel(route: ReaderRoute, player: RecitationPlayer = this.player) = ReaderViewModel(
        route,
        "en",
        SavedStateHandle(),
        testQuran(),
        FakeTranslationRepository(),
        positions,
        settings,
        listeningSettings,
        FakeBookmarkRepository(),
        FakeRecentPlaceRepository(),
        FakeLiveStateRepository(),
        player,
        follow,
    )

    private fun TestScope.ready(viewModel: ReaderViewModel): ReaderUiState.Ready {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel.uiState.value as ReaderUiState.Ready
    }
}
