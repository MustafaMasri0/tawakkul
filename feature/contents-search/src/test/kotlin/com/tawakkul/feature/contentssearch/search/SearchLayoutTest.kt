package com.tawakkul.feature.contentssearch.search

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.MatchWord
import com.tawakkul.core.model.Verse
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VerseMatch
import com.tawakkul.feature.contentssearch.contents.ContentsFixtures
import com.tawakkul.feature.contentssearch.contents.ContentsSearchBar
import com.tawakkul.feature.contentssearch.recents.RecentPlaceCard
import com.tawakkul.feature.contentssearch.recents.RecentPlaceRow
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi", sdk = [35])
class SearchLayoutTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun theFieldStaysClearOfTheSystemBars() {
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, BAR, 0, 0))
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, BAR, 0))
            .build()
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets)) {
                TawakkulTheme {
                    Search(SearchUiState(recentSearches = listOf("mercy")))
                }
            }
        }

        val edge = compose.onAllNodes(isRoot()).onFirst().fetchSemanticsNode().size.width - BAR
        val field = compose.onNodeWithContentDescription("Search the Quran", substring = true).fetchSemanticsNode()
        val clearAll = compose.onNodeWithText("Clear all").fetchSemanticsNode()
        assertTrue(field.positionInRoot.y >= BAR)
        assertTrue(field.right <= edge)
        assertTrue(clearAll.positionInRoot.y >= field.positionInRoot.y + field.size.height)
        assertTrue(clearAll.right <= edge)
    }

    @Test
    fun comingBackFromAResultLeavesTheKeyboardClosed() {
        val restoration = StateRestorationTester(compose)
        val state = SearchUiState(
            query = "kahf",
            surahs = ContentsFixtures.surahs,
            goTo = listOf(GoToRow.OpenSurah(ContentsFixtures.surahs[1])),
        )
        restoration.setContent { TawakkulTheme { Search(state) } }
        val field = compose.onNodeWithContentDescription("Search the Quran", substring = true)
        field.assertIsFocused()
        restoration.emulateSavedInstanceStateRestore()
        field.assertIsFocused()

        compose.onNodeWithText("Al-Baqarah", substring = true).performClick()
        restoration.emulateSavedInstanceStateRestore()

        field.assertIsNotFocused()
    }

    @Test
    fun aPlaceLeftMomentsAgoSaysJustNow() {
        val now = Instant.parse("2026-12-22T12:00:00Z")
        val place = RecentPlaceCard(ContentsFixtures.surahs[1], VerseKey(2, 255), page = 42, juz = 3, left = now)
        var minutes by mutableLongStateOf(0)
        compose.setContent {
            TawakkulTheme {
                RecentPlaceRow(
                    places = listOf(place),
                    onOpen = {},
                    now = now.toEpochMilli() + minutes * DateUtils.MINUTE_IN_MILLIS,
                )
            }
        }
        compose.onNodeWithText("Just now", substring = true).assertExists()

        minutes = 5

        compose.onNodeWithText("5 min. ago", substring = true).assertExists()
    }

    @Test
    fun aVerseFromTheOpeningPagesTakesTheSameHeight() {
        val heights = mutableMapOf<Int, Int>()
        compose.setContent {
            TawakkulTheme {
                Column {
                    listOf(1, 20).forEach { page ->
                        val verse = Verse(VerseKey(2, 1), page, juz = 1, hizbQuarter = 1, textUthmani = "")
                        MatchedVerse(
                            match = VerseMatch(verse, listOf(MatchWord(glyph = "\uFB51", matched = true))),
                            modifier = Modifier.onSizeChanged { heights[page] = it.height },
                        )
                    }
                }
            }
        }
        compose.waitForIdle()

        assertEquals(heights[20], heights[1])
    }

    @Test
    fun theContentsHintFitsItsBarInTheLargestText() {
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(2f)) {
                TawakkulTheme { ContentsSearchBar(onClick = {}) }
            }
        }

        val hint = compose.onNodeWithText("Search, or", substring = true, useUnmergedTree = true).fetchSemanticsNode()
        val bar = compose.onNodeWithText("Search, or", substring = true).fetchSemanticsNode()
        assertTrue(hint.textHeight <= bar.size.height)
    }

    @Composable
    private fun Search(state: SearchUiState) = SearchScreen(
        uiState = state,
        onQueryChange = {},
        onScopeChange = {},
        onLoadMore = {},
        onSearch = {},
        onBack = {},
        onJump = {},
        onOpenPlace = {},
        onRemoveRecent = {},
        onClearRecents = {},
    )

    private val SemanticsNode.right get() = positionInRoot.x + size.width

    private val SemanticsNode.textHeight: Float
        get() {
            val results = mutableListOf<TextLayoutResult>()
            config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
            return results.single().multiParagraph.height
        }

    private companion object {
        const val BAR = 96
    }
}
