package com.tawakkul.feature.contentssearch.search

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.tawakkul.core.data.RecentSearchRepository
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.navigation.Navigator
import com.tawakkul.core.navigation.ReaderRoute
import com.tawakkul.core.navigation.SearchRoute
import com.tawakkul.core.navigation.open
import com.tawakkul.core.testing.FakeQuranSearchRepository
import com.tawakkul.core.testing.FakeReadingPositionRepository
import com.tawakkul.core.testing.FakeRecentPlaceRepository
import com.tawakkul.core.testing.FakeRecentSearchRepository
import com.tawakkul.core.testing.FakeTranslationSearchRepository
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SearchNavigationTest {
    @get:Rule
    val compose = createComposeRule()

    private val saved = FakeRecentSearchRepository()
    private val saving = CompletableDeferred<Unit>()
    private val slowToSave = object : RecentSearchRepository by saved {
        override suspend fun add(query: String) {
            saving.await()
            saved.add(query)
        }
    }
    private val opened = mutableListOf<NavKey>()
    private lateinit var backStack: MutableList<NavKey>
    private var viewModels = 0

    private val field get() = compose.onNodeWithContentDescription("Search the Quran", substring = true)
    private val result get() = compose.onNodeWithText("Al-Baqarah", substring = true)

    @Before
    fun searchForAVerse() {
        compose.setContent {
            backStack = rememberNavBackStack(ReaderRoute(), SearchRoute("a"))
            val navigator = Navigator { route ->
                opened += route
                backStack.open(route)
            }
            TawakkulTheme {
                NavDisplay(
                    backStack = backStack,
                    entryDecorators = listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberViewModelStoreNavEntryDecorator(),
                    ),
                    entryProvider = entryProvider {
                        entry<ReaderRoute> { Text(READER) }
                        entry<SearchRoute> {
                            SearchDestination(viewModel { searchViewModel() }, navigator, onBack = {})
                        }
                    },
                )
            }
        }
        field.performTextInput("2:255")
    }

    @Test
    fun comingBackAfterTheSearchKeyDoesNotOpenTheResultAgain() {
        field.performImeAction()
        compose.waitUntil { opened.isNotEmpty() }
        compose.onNodeWithText(READER).assertExists()

        goBack()

        result.assertExists()
        field.assertIsNotFocused()
        assertEquals(listOf(AYAT_AL_KURSI), opened)
        assertEquals(SearchRoute("a"), backStack.last())
    }

    @Test
    fun aSearchIsStillSavedAfterItsResultOpens() {
        compose.waitUntil {
            compose.onAllNodesWithText("Al-Baqarah", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        result.performClick()
        compose.onNodeWithText(READER).assertExists()
        field.assertDoesNotExist()
        assertTrue(saved.searches.value.isEmpty())

        saving.complete(Unit)
        compose.waitForIdle()
        assertEquals(listOf("2:255"), saved.searches.value)

        goBack()

        result.assertExists()
        assertEquals(1, viewModels)
        assertEquals(listOf(AYAT_AL_KURSI), opened)
    }

    private fun goBack() {
        compose.runOnIdle { backStack.removeAt(backStack.lastIndex) }
        compose.waitForIdle()
    }

    private fun searchViewModel(): SearchViewModel {
        viewModels++
        return SearchViewModel(
            "en",
            SearchFixtures.repository(),
            FakeQuranSearchRepository(),
            FakeTranslationSearchRepository(),
            slowToSave,
            FakeRecentPlaceRepository(),
            FakeReadingPositionRepository(),
        )
    }

    private companion object {
        const val READER = "Reader"
        val AYAT_AL_KURSI = ReaderRoute(verse = VerseKey(2, 255), highlight = true)
    }
}
