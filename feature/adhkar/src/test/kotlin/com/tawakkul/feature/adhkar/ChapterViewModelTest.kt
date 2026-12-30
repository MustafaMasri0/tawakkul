package com.tawakkul.feature.adhkar

import com.tawakkul.core.audio.RecitationFollow
import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.model.Dhikr
import com.tawakkul.core.model.VerseRange
import com.tawakkul.core.testing.FakeAdhkarSettingsRepository
import com.tawakkul.core.testing.FakeFavoriteDhikrRepository
import com.tawakkul.core.testing.FakeListeningSettingsRepository
import com.tawakkul.core.testing.FakeQuranRepository
import com.tawakkul.core.testing.FakeRecitationPlayer
import com.tawakkul.core.testing.FakeTranslationRepository
import com.tawakkul.core.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class ChapterViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val settings = FakeAdhkarSettingsRepository()
    private val player = FakeRecitationPlayer()
    private val favorites = FakeFavoriteDhikrRepository(20)

    @Test
    fun aChapterIsCountedUpToEachTarget() = runTest {
        val viewModel = open(chapter = 1)

        repeat(5) { viewModel.onCount(0) }

        assertEquals(listOf(3, 0), viewModel.ready.dhikr.map { it.times })
        assertEquals("Remembrance upon waking", viewModel.ready.title.english)
        assertEquals(1, viewModel.ready.after(0))
        assertEquals(1, viewModel.ready.after(1))
    }

    @Test
    fun aDhikrFromSearchOrFavoritesOpensAtItsPlace() = runTest {
        assertEquals(1, open(chapter = 1, dhikr = 20).ready.place)
    }

    @Test
    fun aChapterWithoutACounterIsPlain() = runTest {
        val state = open(chapter = 129).ready

        assertFalse(state.canCount)
        assertTrue(state.isPlain)
    }

    @Test
    fun aDailyChapterIsPlainUntilOneOfItsDhikrIsOpened() = runTest {
        assertTrue(open(chapter = 27).ready.isPlain)
        assertFalse(open(chapter = 27, dhikr = AdhkarFixtures.peace.id).ready.isPlain)
    }

    @Test
    fun readingOnOnePageHoldsForChaptersToo() = runTest {
        settings.settings.value = AdhkarSettings(plainReading = true)

        assertTrue(open(chapter = 1).ready.isPlain)
    }

    @Test
    fun theHeartShowsWhatIsKept() = runTest {
        val viewModel = open(chapter = 1)

        viewModel.onFavorite(AdhkarFixtures.waking.id, true)

        assertEquals(listOf(true, true), viewModel.ready.dhikr.map { it.isFavorite })
        assertEquals(listOf(AdhkarFixtures.waking, AdhkarFixtures.sneezing).map(Dhikr::id), favorites.favorites.value)
    }

    @Test
    fun aVersePlaysAndPauses() = runTest {
        val viewModel = open(chapter = 1)
        val verse = VerseRange(3, 190, 200)

        viewModel.onPlay(verse)
        assertEquals(verse, viewModel.ready.recited?.range)

        viewModel.onPlay(verse)
        assertEquals(false, viewModel.ready.recited?.isPlaying)
    }

    private val ChapterViewModel.ready get() = uiState.value as ChapterUiState.Ready

    private fun TestScope.open(chapter: Int, dhikr: Int? = null): ChapterViewModel {
        val viewModel = ChapterViewModel(
            chapter,
            dhikr,
            "en",
            AdhkarFixtures.book,
            settings,
            favorites,
            PassageLoader(FakeQuranRepository(), FakeTranslationRepository()),
            PassageRecital(player, RecitationFollow(), FakeListeningSettingsRepository()),
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }
}
