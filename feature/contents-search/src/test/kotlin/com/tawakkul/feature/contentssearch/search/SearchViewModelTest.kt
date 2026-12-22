package com.tawakkul.feature.contentssearch.search

import com.tawakkul.core.data.QuranSearchRepository
import com.tawakkul.core.model.RecentPlace
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.navigation.ReaderRoute
import com.tawakkul.core.testing.FakeQuranSearchRepository
import com.tawakkul.core.testing.FakeReadingPositionRepository
import com.tawakkul.core.testing.FakeRecentPlaceRepository
import com.tawakkul.core.testing.FakeRecentSearchRepository
import com.tawakkul.core.testing.FakeTranslationSearchRepository
import com.tawakkul.core.testing.MainDispatcherRule
import com.tawakkul.feature.contentssearch.contents.ContentsFixtures
import java.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val search = FakeQuranSearchRepository(verses = SearchFixtures.verses)
    private val translations = FakeTranslationSearchRepository(
        mapOf(
            "en" to SearchFixtures.verses.zip(listOf("In the name of Allāh", "Praise to Allāh", "The Merciful")),
            "ar" to SearchFixtures.verses.zip(listOf("أبتدئ باسم الله", "الثناء على الله", "ذي الرحمة")),
        ),
    )
    private val recentSearches = FakeRecentSearchRepository()
    private val recentPlaces = FakeRecentPlaceRepository()
    private val positions = FakeReadingPositionRepository(VerseKey(2, 255))
    private val viewModel by lazy { viewModel(search) }

    private fun viewModel(search: QuranSearchRepository) = SearchViewModel(
        "en",
        SearchFixtures.repository(),
        search,
        translations,
        recentSearches,
        recentPlaces,
        positions,
    )

    @Test
    fun offersAVerseReference() = runTest(mainDispatcher.dispatcher) {
        viewModel.onQueryChange("2:255")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(listOf(GoToRow.OpenVerse(ContentsFixtures.surahs[1], 255, page = 42)), state.goTo)
        assertNull(state.results)
        assertEquals(ReaderRoute(verse = VerseKey(2, 255), highlight = true), state.firstJump)
    }

    @Test
    fun offersEveryReadingOfABareNumber() = runTest(mainDispatcher.dispatcher) {
        viewModel.onQueryChange("2")
        advanceUntilIdle()

        val goTo = viewModel.uiState.value.goTo
        assertEquals(
            listOf(
                GoToRow.OpenSurah(ContentsFixtures.surahs[1]),
                GoToRow.OpenPage(ContentsFixtures.pageSummaries[0]),
                GoToRow.OpenJuz(ContentsFixtures.juzs[1]),
            ),
            goTo,
        )
        assertEquals(
            listOf(
                ReaderRoute(verse = VerseKey(2, 1)),
                ReaderRoute(verse = VerseKey(2, 1)),
                ReaderRoute(verse = VerseKey(2, 142)),
            ),
            goTo.map(GoToRow::jump),
        )
    }

    @Test
    fun suggestsWhereAMissingVerseMightBe() = runTest(mainDispatcher.dispatcher) {
        search.verses = List(299) { SearchFixtures.verses.first() } + Verse(VerseKey(3, 14), 51, 1, 21, "")
        viewModel.onQueryChange("2:300")
        advanceUntilIdle()

        val missing = checkNotNull(viewModel.uiState.value.missingVerse)
        assertEquals(2, missing.surah.number)
        assertEquals(300, missing.ayah)
        assertEquals(
            listOf(
                GoToRow.OpenVerse(ContentsFixtures.surahs[1], 286, page = 49, note = VerseNote.LastOfSurah),
                GoToRow.OpenPage(SearchFixtures.page300),
                GoToRow.OpenVerse(ContentsFixtures.surahs[2], 14, page = 51, note = VerseNote.CountedFromStart),
            ),
            missing.suggestions,
        )
        assertTrue(viewModel.uiState.value.goTo.isEmpty())
    }

    @Test
    fun searchesTheTextFromTwoLetters() = runTest(mainDispatcher.dispatcher) {
        viewModel.onQueryChange("ر")
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.results)

        viewModel.onQueryChange("رحم")
        advanceUntilIdle()

        val results = checkNotNull(viewModel.uiState.value.results)
        assertEquals(2, results.arabic.count)
        assertEquals(listOf(VerseKey(1, 1), VerseKey(1, 3)), results.arabic.matches.map { it.verse.key })
        assertEquals(ReaderRoute(verse = VerseKey(1, 1), highlight = true), viewModel.uiState.value.firstJump)
    }

    @Test
    fun keepsOnlyTheLatestQuery() = runTest(mainDispatcher.dispatcher) {
        viewModel.onQueryChange("رح")
        advanceTimeBy(50)
        viewModel.onQueryChange("رحي")
        advanceTimeBy(50)
        viewModel.onQueryChange("الحمد")
        advanceUntilIdle()

        assertEquals(listOf("الحمد"), search.queries)
        assertEquals(listOf(VerseKey(1, 2)), viewModel.uiState.value.results?.arabic?.matches?.map { it.verse.key })
    }

    @Test
    fun saysWhenNothingMatches() = runTest(mainDispatcher.dispatcher) {
        viewModel.onQueryChange("زخرف")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.noMatches)
    }

    @Test
    fun searchesTheArabicAndTheTranslationTogether() = runTest(mainDispatcher.dispatcher) {
        viewModel.onLanguageChange("ar")
        viewModel.onQueryChange("رحمة")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Translation ar", state.translationName)
        assertEquals(1, state.results?.arabic?.count)
        assertEquals(1, state.results?.translation?.count)
    }

    @Test
    fun searchesOnlyTheChosenText() = runTest(mainDispatcher.dispatcher) {
        viewModel.onLanguageChange("ar")
        viewModel.onQueryChange("الله")
        viewModel.onScopeChange(SearchScope.Arabic)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.results?.arabic?.count)
        assertEquals(0, viewModel.uiState.value.results?.translation?.count)

        viewModel.onScopeChange(SearchScope.Translation)
        advanceUntilIdle()
        assertEquals(0, viewModel.uiState.value.results?.arabic?.count)
        assertEquals(2, viewModel.uiState.value.results?.translation?.count)
    }

    @Test
    fun findsATranslationWithoutItsAccents() = runTest(mainDispatcher.dispatcher) {
        viewModel.onQueryChange("PRAISE allah")
        advanceUntilIdle()

        assertEquals(ReaderRoute(verse = VerseKey(1, 2), highlight = true), viewModel.uiState.value.firstJump)
    }

    @Test
    fun offersTheTranslationWhenOnlyItMatches() = runTest(mainDispatcher.dispatcher) {
        viewModel.onScopeChange(SearchScope.Arabic)
        viewModel.onQueryChange("merciful")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.noMatches)
        assertEquals(true, viewModel.uiState.value.results?.offersTranslation)

        viewModel.onQueryChange("mercifully")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.noMatches)
        assertEquals(false, viewModel.uiState.value.results?.offersTranslation)
    }

    @Test
    fun offersTheTranslationBesideASurahName() = runTest(mainDispatcher.dispatcher) {
        viewModel.onScopeChange(SearchScope.Arabic)
        viewModel.onQueryChange("imran")
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.noMatches)

        translations.texts = mapOf("en" to listOf(SearchFixtures.verses.first() to "The family of ʿImrān"))
        viewModel.onQueryChange("imrān")
        advanceUntilIdle()

        assertEquals(listOf(GoToRow.OpenSurah(ContentsFixtures.surahs[2])), viewModel.uiState.value.goTo)
        assertTrue(viewModel.uiState.value.noMatches)
        assertEquals(true, viewModel.uiState.value.results?.offersTranslation)
    }

    @Test
    fun followsTheUiLanguage() = runTest(mainDispatcher.dispatcher) {
        viewModel.onQueryChange("merciful")
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.results?.translation?.count)

        viewModel.onLanguageChange("ar")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.noMatches)
    }

    @Test
    fun loadsMoreTranslationsAfterTheArabic() = runTest(mainDispatcher.dispatcher) {
        val many = (1..50).map { Verse(VerseKey(2, it), page = 2, juz = 1, hizbQuarter = 1, textUthmani = "قال") }
        search.verses = many
        translations.texts = mapOf("en" to many.map { it to "قال" })
        viewModel.onQueryChange("قال")
        advanceUntilIdle()

        viewModel.loadMore()
        advanceUntilIdle()
        val arabicDone = checkNotNull(viewModel.uiState.value.results)
        assertEquals(listOf(50, 40), listOf(arabicDone.arabic, arabicDone.translation).map { it.matches.size })

        viewModel.loadMore()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.results!!.complete)
    }

    @Test
    fun loadsMoreResultsAsTheListEnds() = runTest(mainDispatcher.dispatcher) {
        val many = (1..100).map { Verse(VerseKey(2, it), page = 2, juz = 1, hizbQuarter = 1, textUthmani = "قال") }
        search.verses = many
        viewModel.onQueryChange("قال")
        advanceUntilIdle()
        assertEquals(40, viewModel.uiState.value.results?.arabic?.matches?.size)
        assertFalse(viewModel.uiState.value.results!!.complete)

        viewModel.loadMore()
        viewModel.loadMore()
        advanceUntilIdle()
        viewModel.loadMore()
        advanceUntilIdle()

        val results = checkNotNull(viewModel.uiState.value.results)
        assertEquals(many.map(Verse::key), results.arabic.matches.map { it.verse.key })
        assertTrue(results.complete)
    }

    @Test
    fun searchKeyOpensTheTypedReferenceBeforeTheTypingPause() = runTest(mainDispatcher.dispatcher) {
        viewModel.onQueryChange("2")
        advanceUntilIdle()
        viewModel.onQueryChange("2:255")
        viewModel.onSearch()
        advanceUntilIdle()

        val expected = ReaderRoute(verse = VerseKey(2, 255), highlight = true)
        assertEquals(expected, viewModel.uiState.value.resultToOpen)

        viewModel.onResultOpened()

        assertNull(viewModel.uiState.value.resultToOpen)
    }

    @Test
    fun openingARowForgetsThePendingSearchKey() = runTest(mainDispatcher.dispatcher) {
        val slow = object : QuranSearchRepository by search {
            override suspend fun countMatches(query: String) = search.countMatches(query).also { delay(1_000) }
        }
        val viewModel = viewModel(slow)
        viewModel.onQueryChange("رحم")
        advanceUntilIdle()
        viewModel.onQueryChange("الحمد")
        viewModel.onSearch()
        viewModel.onResultOpened()
        advanceUntilIdle()

        assertEquals("الحمد", viewModel.uiState.value.searchedFor)
        assertNull(viewModel.uiState.value.resultToOpen)
        assertEquals(listOf("رحم"), recentSearches.searches.value)
    }

    @Test
    fun loadingMoreWhileTheQueryChangesKeepsOneQuerysResults() = runTest(mainDispatcher.dispatcher) {
        search.verses = List(50) { Verse(VerseKey(3, it + 1), 50, 3, 1, "رحمة") } +
            List(50) { Verse(VerseKey(4, it + 1), 77, 4, 1, "قال") }
        viewModel.onQueryChange("رحم")
        advanceUntilIdle()
        viewModel.onQueryChange("قال")
        runCurrent()
        viewModel.loadMore()
        runCurrent()

        val surahs = checkNotNull(viewModel.uiState.value.results).arabic.matches.map { it.verse.key.surah }.toSet()
        assertEquals(1, surahs.size)
    }

    @Test
    fun clearsEverythingForAnEmptyBox() = runTest(mainDispatcher.dispatcher) {
        viewModel.onQueryChange("رحم")
        advanceUntilIdle()
        viewModel.onQueryChange("")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.goTo.isEmpty())
        assertNull(state.results)
        assertFalse(state.noMatches)
    }

    @Test
    fun keepsASearchOnlyWhenAResultIsOpened() = runTest(mainDispatcher.dispatcher) {
        viewModel.onQueryChange("رحم")
        advanceUntilIdle()
        assertTrue(recentSearches.searches.value.isEmpty())

        viewModel.onResultOpened()
        advanceUntilIdle()

        assertEquals(listOf("رحم"), recentSearches.searches.value)
    }

    @Test
    fun searchKeyOpensNothingWithoutAMatch() = runTest(mainDispatcher.dispatcher) {
        viewModel.onQueryChange("زخرف")
        viewModel.onSearch()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.resultToOpen)
    }

    @Test
    fun showsRecentsOnlyOnAnEmptyBox() = runTest(mainDispatcher.dispatcher) {
        recentSearches.searches.value = listOf("رحم", "2:255")
        recentPlaces.saved.value = listOf(RecentPlace(VerseKey(2, 255), Instant.EPOCH))
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.showsRecents)
        assertEquals(listOf("رحم", "2:255"), viewModel.uiState.value.recentSearches)
        assertEquals(listOf(42), viewModel.uiState.value.recentPlaces.map { it.page })
        assertTrue(viewModel.uiState.value.recentPlaces.single().isReadingPosition)

        positions.saved.value = VerseKey(2, 286)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.recentPlaces.single().isReadingPosition)

        viewModel.onQueryChange("رحم")
        assertFalse(viewModel.uiState.value.showsRecents)
        advanceUntilIdle()
        viewModel.onQueryChange("")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.showsRecents)
    }

    @Test
    fun removesOneRecentSearchOrAll() = runTest(mainDispatcher.dispatcher) {
        recentSearches.searches.value = listOf("رحم", "2:255", "kahf")

        viewModel.removeRecentSearch("2:255")
        advanceUntilIdle()
        assertEquals(listOf("رحم", "kahf"), viewModel.uiState.value.recentSearches)

        viewModel.clearRecentSearches()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.recentSearches.isEmpty())
    }
}
