package com.tawakkul.feature.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.VerseKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi", sdk = [35])
class ReaderLayoutTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xhdpi")
    fun staysClearOfANavigationBarOnTheSide() {
        val bar = WindowInsetsCompat.Type.navigationBars()
        val insets = WindowInsetsCompat.Builder()
            .setInsets(bar, Insets.of(0, 0, SIDE_BAR, 0))
            .setInsetsIgnoringVisibility(bar, Insets.of(0, 0, SIDE_BAR, 0))
            .build()
        val state = realReaderState(42)
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets)) {
                ReaderScreen(state = state, actions = ReaderActions())
            }
        }

        val edge = compose.onAllNodes(isRoot()).onFirst().fetchSemanticsNode().size.width - SIDE_BAR
        val search = compose.onNodeWithContentDescription("Search").fetchSemanticsNode()
        assertTrue(search.right <= edge)
        assertTrue(verses().isNotEmpty() && verses().all { it.right <= edge })
    }

    @Test
    fun theTitleFitsItsBarAtEveryTextSize() = titleFits()

    @Test
    @Config(qualifiers = "ar-w360dp-h800dp-xhdpi")
    fun theArabicTitleFitsItsBarAtEveryTextSize() = titleFits()

    @Test
    fun thePageStartsBelowTheBarInTheLargestText() {
        val state = realReaderState(42)
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(LARGEST_TEXT)) {
                ReaderScreen(state = state, actions = ReaderActions())
            }
        }

        val title = compose.onNodeWithContentDescription("Open contents", substring = true).fetchSemanticsNode()
        assertTrue(verses().all { it.positionInRoot.y >= title.positionInRoot.y + title.size.height })
    }

    @Test
    fun verseActionLabelsStayOnOneLineInTheLargestText() {
        RuntimeEnvironment.setFontScale(LARGEST_TEXT)
        val state = realReaderState(42).copy(selection = realSelection(VerseKey(2, 255)))
        compose.setContent { ReaderScreen(state = state, actions = ReaderActions()) }

        listOf("Bookmark", "Copy", "Share", "Select more").forEach { assertEquals(it, 1, linesOf(it)) }
    }

    private fun titleFits() {
        var scale by mutableFloatStateOf(1f)
        var available = 0
        var needed = 0
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(scale)) {
                TawakkulTheme {
                    available = with(LocalDensity.current) { readerTitleHeight().roundToPx() }
                    Box(Modifier.width(232.dp).onSizeChanged { needed = it.height }) {
                        SurahTitle("Al-Baqarah", "Juz 3 · Page 42", "7 pages left in the surah", 0.5f)
                    }
                }
            }
        }

        listOf(1f, 1.15f, 1.3f, 1.5f, 1.8f, LARGEST_TEXT).forEach {
            scale = it
            compose.waitForIdle()
            assertTrue("$it: needs $needed, has $available", needed in 1..available)
        }
    }

    private fun verses() = compose.onAllNodesWithContentDescription(", verse ", substring = true).fetchSemanticsNodes()

    private fun linesOf(text: String): Int {
        val results = mutableListOf<TextLayoutResult>()
        val node = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        return results.single().lineCount
    }

    private val SemanticsNode.right get() = positionInRoot.x + size.width

    private companion object {
        const val SIDE_BAR = 96
        const val LARGEST_TEXT = 2f
    }
}
