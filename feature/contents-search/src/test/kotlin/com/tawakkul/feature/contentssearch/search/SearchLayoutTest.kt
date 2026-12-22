package com.tawakkul.feature.contentssearch.search

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.feature.contentssearch.contents.ContentsSearchBar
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
                    SearchScreen(
                        uiState = SearchUiState(recentSearches = listOf("mercy")),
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
