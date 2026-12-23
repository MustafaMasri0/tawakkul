package com.tawakkul.feature.contentssearch.contents

import com.tawakkul.core.data.RecentPlaceRepository
import com.tawakkul.core.model.Bookmark
import com.tawakkul.core.model.BookmarkKind
import com.tawakkul.core.model.MushafEdition
import com.tawakkul.core.model.RecentPlace
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.navigation.ContentsRoute
import com.tawakkul.core.testing.FakeBookmarkRepository
import com.tawakkul.core.testing.FakeRecentPlaceRepository
import com.tawakkul.core.testing.MainDispatcherRule
import com.tawakkul.feature.contentssearch.recents.RecentPlaceCard
import java.time.Instant
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ContentsViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val bookmarks = FakeBookmarkRepository()
    private val recentPlaces = FakeRecentPlaceRepository()

    private fun viewModel(shown: VerseKey, readingPosition: VerseKey = shown) =
        ContentsViewModel(ContentsRoute(shown, readingPosition), ContentsFixtures.repository(), bookmarks, recentPlaces)

    @Test
    fun listsSavedPlacesNewestFirstWithTheirPage() {
        bookmarks.saved.value = listOf(
            Bookmark(VerseKey(2, 255), BookmarkKind.Verse, Instant.ofEpochSecond(2)),
            Bookmark(VerseKey(2, 1), BookmarkKind.Page, Instant.ofEpochSecond(1)),
        )

        val saved = viewModel(VerseKey(2, 255)).uiState.value.saved

        assertEquals(
            listOf(
                SavedPlace(VerseKey(2, 255), BookmarkKind.Verse, Instant.ofEpochSecond(2), page = 42, juz = 3),
                SavedPlace(VerseKey(2, 1), BookmarkKind.Page, Instant.ofEpochSecond(1), page = 2, juz = 1),
            ),
            saved,
        )
    }

    @Test
    fun followsBookmarksAddedAndRemovedElsewhere() = runTest {
        val viewModel = viewModel(VerseKey(2, 255))
        assertTrue(viewModel.uiState.value.saved.isEmpty())

        bookmarks.add(VerseKey(2, 256), BookmarkKind.Verse)
        assertEquals(listOf(VerseKey(2, 256)), viewModel.uiState.value.saved.map(SavedPlace::verse))

        bookmarks.remove(VerseKey(2, 256), BookmarkKind.Verse)
        assertTrue(viewModel.uiState.value.saved.isEmpty())
    }

    @Test
    fun opensOnTheSurahsTabAtTheSurahBeingRead() {
        val state = viewModel(VerseKey(2, 255)).uiState.value

        assertEquals(ContentsTab.Surahs, state.tab)
        assertEquals(ReadingPlace(surah = 2, page = 42, juz = 3, pagesLeft = 7, progress = 41f / 48), state.reading)
        assertEquals(9, state.surahs.size)
    }

    @Test
    fun fallsBackToTheReadingPositionForAnUnknownVerse() {
        assertEquals(42, viewModel(VerseKey(1, 8), readingPosition = VerseKey(2, 255)).uiState.value.reading?.page)
        assertEquals(1, viewModel(VerseKey(1, 8), readingPosition = VerseKey(2, 300)).uiState.value.reading?.surah)
    }

    @Test
    fun countsTheLastPageOfTheSurahAsNoneLeft() {
        val state = viewModel(VerseKey(2, 286)).uiState.value

        assertEquals(0, state.reading?.pagesLeft)
        assertEquals(1f, state.reading?.progress)
    }

    @Test
    fun leavesOutRecentPlacesOnTheShownPage() {
        recentPlaces.saved.value = listOf(RecentPlace(VerseKey(2, 256), Instant.EPOCH))

        assertTrue(viewModel(VerseKey(2, 255)).uiState.value.recentPlaces.isEmpty())
    }

    @Test
    fun offersTheRecentPlacesOncePerPage() {
        val left = Instant.ofEpochSecond(5)
        recentPlaces.saved.value =
            listOf(VerseKey(2, 256), VerseKey(2, 255), VerseKey(2, 286), VerseKey(1, 1)).map { RecentPlace(it, left) }

        val state = viewModel(VerseKey(2, 1)).uiState.value

        assertEquals(
            listOf(
                RecentPlaceCard(ContentsFixtures.surahs[1], VerseKey(2, 256), page = 42, juz = 3, left),
                RecentPlaceCard(ContentsFixtures.surahs[1], VerseKey(2, 286), page = 49, juz = 3, left),
                RecentPlaceCard(ContentsFixtures.surahs[0], VerseKey(1, 1), page = 1, juz = 1, left),
            ),
            state.recentPlaces,
        )
    }

    @Test
    fun marksOnlyTheReadingPositionToContinue() {
        recentPlaces.saved.value = listOf(VerseKey(2, 255), VerseKey(2, 286)).map { RecentPlace(it, Instant.EPOCH) }

        val jumped = viewModel(VerseKey(2, 1), readingPosition = VerseKey(2, 255)).uiState.value.recentPlaces
        val readOn = viewModel(VerseKey(2, 1)).uiState.value.recentPlaces

        assertEquals(listOf(true, false), jumped.map(RecentPlaceCard::isReadingPosition))
        assertEquals(listOf(false, false), readOn.map(RecentPlaceCard::isReadingPosition))
    }

    @Test
    fun followsTheReaderWithoutLosingItsOwnPlace() {
        recentPlaces.saved.value = listOf(RecentPlace(VerseKey(2, 255), Instant.EPOCH))
        val viewModel = viewModel(VerseKey(2, 255))
        viewModel.selectTab(ContentsTab.Page)
        viewModel.pickPage(49)

        viewModel.onRouteChange(ContentsRoute(shown = VerseKey(1, 1), readingPosition = VerseKey(2, 255)))

        val state = viewModel.uiState.value
        assertEquals(1, state.reading?.surah)
        assertEquals(listOf(true), state.recentPlaces.map(RecentPlaceCard::isReadingPosition))
        assertEquals(ContentsTab.Page, state.tab)
        assertEquals(49, state.pickedPage)
    }

    @Test
    fun loadsWithItsRecentPlacesAlreadyThere() = runTest {
        val saved = MutableSharedFlow<List<RecentPlace>>(replay = 1)
        val slow = object : RecentPlaceRepository by recentPlaces {
            override fun places(edition: MushafEdition) = saved
        }
        val route = ContentsRoute(VerseKey(2, 1), VerseKey(2, 255))
        val viewModel = ContentsViewModel(route, ContentsFixtures.repository(), bookmarks, slow)
        assertFalse(viewModel.uiState.value.loaded)

        saved.emit(listOf(RecentPlace(VerseKey(2, 255), Instant.EPOCH)))

        assertTrue(viewModel.uiState.value.loaded)
        assertEquals(listOf(42), viewModel.uiState.value.recentPlaces.map(RecentPlaceCard::page))
    }

    @Test
    fun startsThePageTabOnTheShownPageWithWhatIsOnIt() {
        val state = viewModel(VerseKey(2, 255)).uiState.value

        assertEquals(42, state.pickedPage)
        assertEquals(604, state.pageCount)
        assertEquals(ContentsFixtures.pageSummaries[1], state.pickedPageSummary)
    }

    @Test
    fun keepsPickedPagesInsideTheMushafAndDescribesThem() {
        val viewModel = viewModel(VerseKey(2, 255))

        viewModel.pickPage(43)
        assertEquals(43, viewModel.uiState.value.pickedPageSummary?.page)

        viewModel.pickPage(700)
        assertEquals(604, viewModel.uiState.value.pickedPage)
        assertEquals(3, viewModel.uiState.value.pickedPageSummary?.ranges?.size)

        viewModel.pickPage(0)
        assertEquals(1, viewModel.uiState.value.pickedPage)
    }

    @Test
    fun expandsAndCollapsesJuz() {
        val viewModel = viewModel(VerseKey(2, 255))

        viewModel.toggleJuz(3)
        viewModel.toggleJuz(4)
        viewModel.toggleJuz(3)

        assertEquals(setOf(4), viewModel.uiState.value.expandedJuz)
    }

    @Test
    fun switchesTabs() {
        val viewModel = viewModel(VerseKey(2, 255))

        viewModel.selectTab(ContentsTab.Page)

        assertEquals(ContentsTab.Page, viewModel.uiState.value.tab)
    }
}
