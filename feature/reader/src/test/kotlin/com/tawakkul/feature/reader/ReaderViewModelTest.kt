package com.tawakkul.feature.reader

import androidx.lifecycle.SavedStateHandle
import com.tawakkul.core.data.QuranRepository
import com.tawakkul.core.data.TranslationRepository
import com.tawakkul.core.model.Bookmark
import com.tawakkul.core.model.BookmarkKind
import com.tawakkul.core.model.LineSpacing
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.PageColour
import com.tawakkul.core.model.PageLine
import com.tawakkul.core.model.QuranPage
import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.model.ReadingView
import com.tawakkul.core.model.RecentPlace
import com.tawakkul.core.model.Revelation
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.Word
import com.tawakkul.core.navigation.LiveState
import com.tawakkul.core.navigation.PrayerRoute
import com.tawakkul.core.navigation.ReaderRoute
import com.tawakkul.core.testing.FakeBookmarkRepository
import com.tawakkul.core.testing.FakeLiveStateRepository
import com.tawakkul.core.testing.FakeQuranRepository
import com.tawakkul.core.testing.FakeReadingPositionRepository
import com.tawakkul.core.testing.FakeReadingSettingsRepository
import com.tawakkul.core.testing.FakeRecentPlaceRepository
import com.tawakkul.core.testing.FakeTranslationRepository
import com.tawakkul.core.testing.MainDispatcherRule
import java.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReaderViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule(UnconfinedTestDispatcher())

    private val positions = FakeReadingPositionRepository()
    private val settings = FakeReadingSettingsRepository()
    private val liveStates = FakeLiveStateRepository()
    private val bookmarks = FakeBookmarkRepository()
    private val recentPlaces = FakeRecentPlaceRepository()

    @Test
    fun opensOnTheFirstPageBeforeAnythingWasRead() = runTest {
        val state = ready(viewModel())

        assertEquals(1, state.page)
        assertEquals(VerseKey(1, 1), state.readingPosition)
    }

    @Test
    fun reopensOnTheSavedReadingPosition() = runTest {
        positions.saved.value = VerseKey(2, 5)

        val state = ready(viewModel())

        assertEquals(4, state.page)
        assertEquals(VerseKey(2, 5), state.readingPosition)
        assertNull(state.backTo?.page)
    }

    @Test
    fun savesTheFirstVerseOfEachPageTurnedTo() = runTest {
        val viewModel = viewModel()
        collect(viewModel)

        viewModel.onPageSettled(3)

        assertEquals(VerseKey(2, 3), positions.saved.value)
        assertEquals(3, ready(viewModel).page)
    }

    @Test
    fun keepsTheSavedVerseWhileItsPageIsShown() = runTest {
        positions.saved.value = VerseKey(2, 6)
        val viewModel = viewModel()
        collect(viewModel)

        viewModel.onPageSettled(4)

        assertEquals(VerseKey(2, 6), positions.saved.value)
        assertEquals(VerseKey(2, 6), ready(viewModel).readingPosition)
    }

    @Test
    fun aJumpLeavesTheSavedPositionUntilAPageIsTurned() = runTest {
        positions.saved.value = VerseKey(2, 1)
        val viewModel = viewModel(ReaderRoute(VerseKey(2, 7), highlight = true))

        val jumped = ready(viewModel)
        assertEquals(5, jumped.page)
        assertEquals(VerseKey(2, 7), jumped.highlight)
        assertEquals(2, jumped.backTo?.page)
        assertEquals(VerseKey(2, 1), positions.saved.value)

        viewModel.onPageSettled(4)

        assertEquals(VerseKey(2, 5), positions.saved.value)
        assertNull(ready(viewModel).highlight)
        assertEquals(2, ready(viewModel).backTo?.page)
    }

    @Test
    fun showingTheFacingPageIsNotAPageTurn() = runTest {
        positions.save(VerseKey(2, 1))
        val viewModel = viewModel(ReaderRoute(verse = VerseKey(2, 7)))
        collect(viewModel)

        viewModel.onPageShown(6)

        assertEquals(6, ready(viewModel).page)
        assertEquals(VerseKey(2, 1), positions.saved.value)

        viewModel.onPageSettled(7)

        assertEquals(VerseKey(3, 2), positions.saved.value)
    }

    @Test
    fun aJumpWithoutHighlightOnlyOffersTheWayBack() = runTest {
        positions.saved.value = VerseKey(2, 1)

        val state = ready(viewModel(ReaderRoute(VerseKey(2, 3))))

        assertEquals(3, state.page)
        assertNull(state.highlight)
        assertEquals(2, state.backTo?.page)
    }

    @Test
    fun aJumpBeforeAnythingWasReadOffersTheWayBackToTheFirstPage() = runTest {
        val state = ready(viewModel(ReaderRoute(VerseKey(2, 7))))

        assertEquals(1, state.backTo?.page)
        assertEquals(VerseKey(1, 1), state.readingPosition)
        assertTrue(recentPlaces.saved.value.isEmpty())
    }

    @Test
    fun aJumpElsewhereKeepsThePlaceItLeft() = runTest {
        positions.saved.value = VerseKey(2, 1)

        ready(viewModel(ReaderRoute(VerseKey(2, 7))))

        assertEquals(listOf(VerseKey(2, 1)), recentPlaces.saved.value.map(RecentPlace::verse))
    }

    @Test
    fun jumpsBesideThePanelKeepTheReadingPosition() = runTest {
        positions.saved.value = VerseKey(2, 1)
        val viewModel = viewModel()
        collect(viewModel)

        viewModel.onRouteChange(ReaderRoute(VerseKey(2, 7), highlight = true, move = "a"))
        viewModel.onJumpShown()
        viewModel.onRouteChange(ReaderRoute(VerseKey(3, 4), highlight = true, move = "b"))

        val state = ready(viewModel)
        assertEquals(9, state.page)
        assertEquals(PendingJump(verse(3, 4, page = 9), "b"), state.jump)
        assertEquals(VerseKey(3, 4), state.highlight)
        assertEquals(2, state.backTo?.page)
        assertEquals(VerseKey(2, 1), positions.saved.value)
        assertEquals(listOf(VerseKey(2, 1)), recentPlaces.saved.value.map(RecentPlace::verse))
    }

    @Test
    fun aJumpAfterReadingOnLeadsBackToTheNewPosition() = runTest {
        positions.saved.value = VerseKey(2, 1)
        val viewModel = viewModel()
        collect(viewModel)
        viewModel.onRouteChange(ReaderRoute(VerseKey(2, 7), move = "a"))
        viewModel.onJumpShown()
        viewModel.onPageSettled(6)

        viewModel.onRouteChange(ReaderRoute(VerseKey(3, 5), move = "b"))

        assertEquals(6, ready(viewModel).backTo?.page)
        assertEquals(VerseKey(3, 1), positions.saved.value)
    }

    @Test
    fun aPageSettlingBeforeTheJumpIsShownDoesNotUndoIt() = runTest {
        positions.saved.value = VerseKey(2, 1)
        val viewModel = viewModel()
        collect(viewModel)
        viewModel.onRouteChange(ReaderRoute(VerseKey(3, 4), move = "a"))

        viewModel.onPageSettled(3)

        assertEquals(9, ready(viewModel).page)
        assertEquals(VerseKey(2, 1), positions.saved.value)
    }

    @Test
    fun aPageTurnFinishingWhileTheJumpLoadsNeverBlanksTheReader() = (0L..160L step 5).forEach { gap ->
        runTest {
            positions.saved.value = VerseKey(2, 1)
            val fake = quran()
            val slow = object : QuranRepository by fake {
                override suspend fun page(number: Int, edition: MushafEdition) =
                    fake.page(number, edition).also { delay(10) }

                override suspend fun verse(key: VerseKey, edition: MushafEdition) =
                    fake.verse(key, edition).also { delay(10) }

                override suspend fun surahs() = fake.surahs().also { delay(10) }
            }
            val viewModel = viewModel(quran = slow)
            collect(viewModel)
            advanceUntilIdle()

            viewModel.onRouteChange(ReaderRoute(VerseKey(3, 37), move = "a"))
            advanceTimeBy(gap)
            viewModel.onPageSettled(3)
            advanceUntilIdle()

            assertEquals("$gap", 42, (viewModel.uiState.value as? ReaderUiState.Ready)?.page)
            assertEquals("$gap", VerseKey(2, 1), positions.saved.value)
        }
    }

    @Test
    fun aPageTurnJustBeforeTheJumpIsKeptAsTheReadingPosition() = runTest {
        positions.saved.value = VerseKey(2, 1)
        val fake = quran()
        val slow = object : QuranRepository by fake {
            override suspend fun verse(key: VerseKey, edition: MushafEdition) =
                fake.verse(key, edition).also { delay(10) }
        }
        val viewModel = viewModel(quran = slow)
        collect(viewModel)
        advanceUntilIdle()

        viewModel.onPageSettled(3)
        viewModel.onRouteChange(ReaderRoute(VerseKey(3, 37), move = "a"))
        advanceUntilIdle()

        assertEquals(3, ready(viewModel).backTo?.page)
        assertEquals(VerseKey(2, 3), positions.saved.value)
    }

    @Test
    fun aJumpToTheMiddleOfAPageShowsThatVersesPlaceUntilThePageIsTurned() = runTest {
        val viewModel = viewModel(ReaderRoute(VerseKey(2, 4)))
        assertEquals(VerseKey(2, 4), ready(viewModel).shown)

        viewModel.onPageSettled(4)
        viewModel.onPageSettled(3)

        assertEquals(VerseKey(2, 3), ready(viewModel).shown)
    }

    @Test
    fun aJumpIsMadeOnce() = runTest {
        val route = ReaderRoute(VerseKey(2, 7), move = "a")
        val viewModel = viewModel(route)
        collect(viewModel)
        viewModel.onPageSettled(3)

        viewModel.onRouteChange(route)

        assertEquals(3, ready(viewModel).page)
        assertNull(ready(viewModel).jump)
    }

    @Test
    fun theNextJumpsHighlightLastsItsFullTime() = runTest {
        val viewModel = viewModel(ReaderRoute(VerseKey(2, 7), highlight = true))
        collect(viewModel)
        advanceTimeBy(HIGHLIGHT_MILLIS - 1_000)
        viewModel.onRouteChange(ReaderRoute(VerseKey(3, 4), highlight = true, move = "a"))

        advanceTimeBy(HIGHLIGHT_MILLIS - 1_000)
        assertEquals(VerseKey(3, 4), ready(viewModel).highlight)

        advanceTimeBy(1_000)
        assertNull(ready(viewModel).highlight)
    }

    @Test
    fun readingOnAndJumpsWithinThePageKeepNoRecentPlace() = runTest {
        ready(viewModel(ReaderRoute(VerseKey(2, 7))))
        positions.saved.value = VerseKey(2, 1)
        val viewModel = viewModel(ReaderRoute(VerseKey(2, 2)))
        collect(viewModel)
        viewModel.onPageSettled(3)

        assertTrue(recentPlaces.saved.value.isEmpty())
    }

    @Test
    fun aRestoredReaderDoesNotRepeatItsJump() = runTest {
        positions.saved.value = VerseKey(2, 1)
        val savedState = SavedStateHandle()
        val route = ReaderRoute(VerseKey(2, 7))
        val first = viewModel(route, savedState)
        collect(first)
        first.onPageSettled(50)
        recentPlaces.saved.value = emptyList()

        ready(viewModel(route, savedState))

        assertTrue(recentPlaces.saved.value.isEmpty())
    }

    @Test
    fun goingBackDismissesTheChip() = runTest {
        positions.saved.value = VerseKey(2, 1)
        val viewModel = viewModel(ReaderRoute(VerseKey(2, 7), highlight = true))
        collect(viewModel)

        viewModel.onBackShown()

        assertNull(ready(viewModel).backTo?.page)
        assertNull(ready(viewModel).highlight)
    }

    @Test
    fun theJumpHighlightFades() = runTest {
        val viewModel = viewModel(ReaderRoute(VerseKey(2, 7), highlight = true))
        collect(viewModel)

        advanceTimeBy(HIGHLIGHT_MILLIS)

        assertNull(ready(viewModel).highlight)
    }

    @Test
    fun aRestoredReaderOpensWhereItWasNotOnTheOldJump() = runTest {
        positions.saved.value = VerseKey(2, 1)
        val savedState = SavedStateHandle()
        val route = ReaderRoute(VerseKey(2, 7), highlight = true)
        val first = viewModel(route, savedState)
        collect(first)
        first.onPageSettled(50)

        val restored = ready(viewModel(route, savedState))

        assertEquals(50, restored.page)
        assertNull(restored.highlight)
        assertEquals(2, restored.backTo?.page)
    }

    @Test
    fun aLongJumpKeepsThePageOnScreen() = runTest {
        val viewModel = viewModel()
        collect(viewModel)

        viewModel.onPageSettled(50)

        val state = ready(viewModel)
        assertEquals(50, state.page)
        assertTrue(state.pages.keys.all { it in 46..54 })
    }

    @Test
    fun countsThePagesLeftInTheSurah() = runTest {
        val viewModel = viewModel()
        collect(viewModel)

        viewModel.onPageSettled(3)
        assertEquals(2, ready(viewModel).progress.pagesLeft)
        assertEquals(0.5f, ready(viewModel).progress.fraction)

        viewModel.onPageSettled(5)
        assertEquals(0, ready(viewModel).progress.pagesLeft)
        assertEquals(1f, ready(viewModel).progress.fraction)
    }

    @Test
    fun savesThePageColour() = runTest {
        val viewModel = viewModel()
        collect(viewModel)

        viewModel.onPageColourChange(PageColour.Sepia)

        assertEquals(PageColour.Sepia, ready(viewModel).settings.pageColour)
    }

    @Test
    fun showsWhatIsLiveNow() = runTest {
        val viewModel = viewModel()
        collect(viewModel)
        assertNull(ready(viewModel).liveState)

        liveStates.current.value = LiveState("Maghrib 17:35", PrayerRoute)

        assertEquals("Maghrib 17:35", ready(viewModel).liveState?.label)
    }

    @Test
    fun theToolbarBookmarkSavesTheShownPageByItsFirstVerse() = runTest {
        val viewModel = viewModel()
        collect(viewModel)
        viewModel.onPageSettled(3)

        viewModel.onTogglePageBookmark(3)

        assertEquals(listOf(VerseKey(2, 3) to BookmarkKind.Page), bookmarks.saved.value.map { it.verse to it.kind })
        assertTrue(ready(viewModel).pageBookmarked)
        viewModel.onPageSettled(4)
        assertFalse(ready(viewModel).pageBookmarked)
    }

    @Test
    fun tappingTheFilledToolbarBookmarkRemovesIt() = runTest {
        bookmarks.saved.value = listOf(Bookmark(VerseKey(1, 1), BookmarkKind.Page, Instant.EPOCH))
        val viewModel = viewModel()
        collect(viewModel)
        assertTrue(ready(viewModel).pageBookmarked)

        viewModel.onTogglePageBookmark(1)

        assertTrue(bookmarks.saved.value.isEmpty())
        assertFalse(ready(viewModel).pageBookmarked)
    }

    @Test
    fun theToolbarBookmarkSavesThePageOnScreenBeforeItSettles() = runTest {
        val viewModel = viewModel()
        collect(viewModel)

        viewModel.onTogglePageBookmark(2)

        assertEquals(listOf(VerseKey(2, 1) to BookmarkKind.Page), bookmarks.saved.value.map { it.verse to it.kind })
    }

    @Test
    fun aVerseBookmarkIsSeparateFromThePageBookmark() = runTest {
        val viewModel = viewModel()
        collect(viewModel)

        viewModel.onToggleVerseBookmark(VerseKey(1, 1))

        assertEquals(setOf(VerseKey(1, 1)), ready(viewModel).bookmarkedVerses)
        assertFalse(ready(viewModel).pageBookmarked)

        viewModel.onToggleVerseBookmark(VerseKey(1, 1))

        assertTrue(ready(viewModel).bookmarkedVerses.isEmpty())
    }

    @Test
    fun selectingAVerseHighlightsItAndOpensItsActions() = runTest {
        val viewModel = viewModel()
        collect(viewModel)

        viewModel.onSelectVerse(VerseKey(2, 4))

        val selection = ready(viewModel).selection
        assertEquals(listOf(VerseKey(2, 4)), selection?.verses?.map(Verse::key))
        assertFalse(selection?.extending ?: true)
        assertEquals(setOf(VerseKey(2, 4)), ready(viewModel).highlights)
    }

    @Test
    fun selectingMoreExtendsTheRangeInEitherDirection() = runTest {
        val viewModel = viewModel()
        collect(viewModel)
        viewModel.onSelectVerse(VerseKey(2, 4))
        viewModel.onExtendSelection()

        viewModel.onSelectVerse(VerseKey(2, 7))
        assertEquals((4..7).map { VerseKey(2, it) }, ready(viewModel).selection?.verses?.map(Verse::key))

        viewModel.onSelectVerse(VerseKey(2, 2))
        assertEquals((2..4).map { VerseKey(2, it) }, ready(viewModel).selection?.verses?.map(Verse::key))
        assertTrue(ready(viewModel).selection?.extending ?: false)
    }

    @Test
    fun aSelectionStaysInsideOneSurah() = runTest {
        val viewModel = viewModel()
        collect(viewModel)
        viewModel.onSelectVerse(VerseKey(2, 7))
        viewModel.onExtendSelection()

        viewModel.onSelectVerse(VerseKey(3, 1))

        assertEquals(listOf(VerseKey(3, 1)), ready(viewModel).selection?.verses?.map(Verse::key))
    }

    @Test
    fun clearingTheSelectionBringsBackTheJumpHighlight() = runTest {
        val viewModel = viewModel(ReaderRoute(VerseKey(2, 7), highlight = true))
        collect(viewModel)
        viewModel.onSelectVerse(VerseKey(2, 8))

        viewModel.onClearSelection()

        assertNull(ready(viewModel).selection)
        assertEquals(setOf(VerseKey(2, 7)), ready(viewModel).highlights)
    }

    @Test
    fun endingTheSelectionWhileAVerseLoadsKeepsItEnded() = runTest {
        val loaded = CompletableDeferred<Unit>()
        val fake = quran()
        val slow = object : QuranRepository by fake {
            override suspend fun verse(key: VerseKey, edition: MushafEdition): Verse? {
                loaded.await()
                return fake.verse(key, edition)
            }
        }
        val viewModel = viewModel(quran = slow)
        collect(viewModel)

        viewModel.onSelectVerse(VerseKey(2, 4))
        viewModel.onClearSelection()
        loaded.complete(Unit)

        assertNull(ready(viewModel).selection)
    }

    @Test
    fun switchingTheViewKeepsTheVerse() = runTest {
        settings.current.value = ReadingSettings(view = ReadingView.Flowing)
        val viewModel = viewModel()
        collect(viewModel)
        viewModel.onVerseSettled(VerseKey(2, 6))

        viewModel.onViewChange(ReadingView.Mushaf)
        assertEquals(4, ready(viewModel).page)
        assertEquals(VerseKey(2, 5), ready(viewModel).shown)
        viewModel.onPageSettled(4)

        viewModel.onViewChange(ReadingView.VerseByVerse)
        assertEquals(VerseKey(2, 6), ready(viewModel).anchor)
        assertEquals(VerseKey(2, 6), ready(viewModel).shown)
        assertEquals(VerseKey(2, 6), positions.saved.value)
    }

    @Test
    fun scrollingViewsSaveTheTopVerse() = runTest {
        settings.current.value = ReadingSettings(view = ReadingView.VerseByVerse)
        positions.saved.value = VerseKey(2, 5)
        val viewModel = viewModel()
        collect(viewModel)

        viewModel.onVerseSettled(VerseKey(2, 6))

        assertEquals(VerseKey(2, 6), positions.saved.value)
        assertEquals(4, ready(viewModel).page)
    }

    @Test
    fun aJumpInAScrollingViewLeavesTheSavedPositionOnItsPage() = runTest {
        settings.current.value = ReadingSettings(view = ReadingView.Flowing)
        positions.saved.value = VerseKey(2, 1)
        val viewModel = viewModel(ReaderRoute(VerseKey(2, 7), highlight = true))
        collect(viewModel)

        viewModel.onVerseSettled(VerseKey(2, 8))
        assertEquals(VerseKey(2, 1), positions.saved.value)

        viewModel.onVerseSettled(VerseKey(2, 6))
        assertEquals(VerseKey(2, 6), positions.saved.value)
        assertEquals(VerseKey(2, 1), ready(viewModel).backTo?.key)
    }

    @Test
    fun aRestoredReaderKeepsTheTopVerse() = runTest {
        settings.current.value = ReadingSettings(view = ReadingView.Flowing)
        val savedState = SavedStateHandle()
        val first = viewModel(savedState = savedState)
        collect(first)
        first.onVerseSettled(VerseKey(2, 6))

        assertEquals(VerseKey(2, 6), ready(viewModel(savedState = savedState)).anchor)
    }

    @Test
    fun countsMushafPagesLeftInEveryView() = runTest {
        ReadingView.entries.forEach { view ->
            settings.current.value = ReadingSettings(view = view)
            positions.saved.value = VerseKey(2, 4)

            assertEquals(2, ready(viewModel()).progress.pagesLeft)
        }
    }

    @Test
    fun verseByVerseBringsTheTranslationInTheUiLanguage() = runTest {
        val viewModel = viewModel()
        collect(viewModel)
        assertTrue(ready(viewModel).translations.isEmpty())

        viewModel.onViewChange(ReadingView.VerseByVerse)
        assertEquals("en 1:2", ready(viewModel).translations[1]?.get(VerseKey(1, 2))?.text)

        viewModel.onLanguageChange("ar")
        assertEquals("ar 1:2", ready(viewModel).translations[1]?.get(VerseKey(1, 2))?.text)

        viewModel.onVerseSettled(VerseKey(2, 7))
        assertEquals("ar 2:7", ready(viewModel).translations[5]?.get(VerseKey(2, 7))?.text)
    }

    @Test
    fun onlyVerseByVerseSelectsTheTranslationToo() = runTest {
        val viewModel = viewModel()
        collect(viewModel)
        viewModel.onSelectVerse(VerseKey(2, 4))
        assertTrue(ready(viewModel).selection?.translations.orEmpty().isEmpty())

        viewModel.onViewChange(ReadingView.VerseByVerse)
        viewModel.onSelectVerse(VerseKey(2, 4))

        assertEquals("en 2:4", ready(viewModel).selection?.translations?.get(VerseKey(2, 4))?.text)
    }

    @Test
    fun leavingVerseByVerseLeavesItsTranslationsBehind() = runTest {
        val viewModel = viewModel()
        collect(viewModel)
        viewModel.onViewChange(ReadingView.VerseByVerse)
        assertFalse(ready(viewModel).translations.isEmpty())

        viewModel.onViewChange(ReadingView.Flowing)

        assertTrue(ready(viewModel).translations.isEmpty())
    }

    @Test
    fun theLastViewTappedWins() = runTest {
        val slow = object : TranslationRepository {
            override suspend fun translations(first: VerseKey, last: VerseKey, language: String) =
                FakeTranslationRepository().translations(first, last, language).also { delay(1_000) }
        }
        val viewModel = viewModel(translations = slow)
        collect(viewModel)

        viewModel.onViewChange(ReadingView.VerseByVerse)
        viewModel.onViewChange(ReadingView.Mushaf)
        advanceUntilIdle()

        assertEquals(ReadingView.Mushaf, ready(viewModel).settings.view)
    }

    @Test
    fun comingBackBeforeAPageLoadsKeepsThePosition() = runTest {
        ReadingView.entries.forEach { view ->
            settings.current.value = ReadingSettings(view = view)
            positions.saved.value = VerseKey(2, 5)
            val fake = quran()
            val slow = object : QuranRepository by fake {
                override suspend fun page(number: Int, edition: MushafEdition) =
                    fake.page(number, edition).also { delay(1_000) }
            }
            val viewModel = viewModel(quran = slow)
            collect(viewModel)
            advanceUntilIdle()

            if (view == ReadingView.Mushaf) {
                viewModel.onPageSettled(20)
                viewModel.onPageSettled(4)
            } else {
                viewModel.onVerseSettled(VerseKey(3, 15))
                viewModel.onVerseSettled(VerseKey(2, 5))
            }
            advanceUntilIdle()

            assertEquals(VerseKey(2, 5), positions.saved.value)
            assertEquals(4, ready(viewModel).page)
        }
    }

    @Test
    fun savesTheTextSettings() = runTest {
        val viewModel = viewModel()
        collect(viewModel)

        viewModel.onTextSizeChange(44)
        viewModel.onLineSpacingChange(LineSpacing.Relaxed)
        viewModel.onPageNumbersChange(false)

        val saved = ready(viewModel).settings
        assertEquals(44, saved.textSize)
        assertEquals(LineSpacing.Relaxed, saved.lineSpacing)
        assertFalse(saved.pageNumbers)
    }

    private fun viewModel(
        route: ReaderRoute = ReaderRoute(),
        savedState: SavedStateHandle = SavedStateHandle(),
        quran: QuranRepository = quran(),
        translations: TranslationRepository = FakeTranslationRepository(),
    ) = ReaderViewModel(
        route,
        "en",
        savedState,
        quran,
        translations,
        positions,
        settings,
        bookmarks,
        recentPlaces,
        liveStates,
    )

    private fun TestScope.collect(viewModel: ReaderViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun TestScope.ready(viewModel: ReaderViewModel): ReaderUiState.Ready {
        collect(viewModel)
        return viewModel.uiState.value as ReaderUiState.Ready
    }

    private fun quran(): FakeQuranRepository {
        val verses = listOf(verse(1, 1, page = 1), verse(1, 2, page = 1)) +
            (1..8).map { ayah -> verse(2, ayah, page = 2 + (ayah - 1) / 2) } +
            (6..MushafEdition.MadaniV1.pageCount).map { page -> verse(3, page - 5, page = page) }
        val pages = verses.groupBy(Verse::page).map { (page, onPage) ->
            QuranPage(
                edition = MushafEdition.MadaniV1,
                number = page,
                lines = listOf(
                    PageLine.Verses(
                        number = 1,
                        surah = onPage.first().key.surah,
                        centered = false,
                        words = onPage.mapIndexed { index, verse ->
                            Word(
                                id = verse.key.ayah * 10 + index,
                                verse = verse.key,
                                position = 1,
                                glyph = "x",
                                isVerseEnd = true,
                            )
                        },
                    ),
                ),
            )
        }
        return FakeQuranRepository(
            surahs = listOf(surah(1, firstPage = 1), surah(2, firstPage = 2), surah(3, firstPage = 6)),
            verses = verses,
            pages = pages,
        )
    }

    private fun verse(surah: Int, ayah: Int, page: Int) =
        Verse(key = VerseKey(surah, ayah), page = page, juz = 1, hizbQuarter = 1, textUthmani = "")

    private fun surah(number: Int, firstPage: Int) = Surah(
        number = number,
        nameArabic = "",
        nameEnglish = "",
        meaning = "",
        verseCount = 0,
        revelation = Revelation.Meccan,
        firstPage = firstPage,
    )

    private companion object {
        const val HIGHLIGHT_MILLIS = 4_001L
    }
}
