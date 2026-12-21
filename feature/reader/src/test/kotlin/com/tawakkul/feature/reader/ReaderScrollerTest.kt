package com.tawakkul.feature.reader

import android.content.res.Configuration
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import com.tawakkul.core.designsystem.theme.ReadingMode
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.ReadingSettings
import com.tawakkul.core.model.ReadingView
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.quran.PageInteraction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xxhdpi", sdk = [35])
class ReaderScrollerTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var scope: CoroutineScope
    private val settled = mutableListOf<VerseKey>()
    private var flowing by mutableStateOf<ReaderUiState.Ready?>(null)

    @Test
    fun aFlowingPlaceIsRestoredBeforeItWasLaidOut() {
        val place = FlowPlace(FlowAnchor(page = 42, verse = VerseKey(2, 255)))

        val saved = with(FlowPlace.Saver) { SaverScope { true }.save(place) }

        assertEquals(place.anchor, FlowPlace.Saver.restore(checkNotNull(saved))?.anchor)
    }

    @Test
    fun aSecondTurnAddsToTheFirst() {
        val listState = LazyListState()
        compose.setContent {
            scope = rememberCoroutineScope()
            LazyColumn(state = listState) { items(100) { Box(Modifier.fillMaxWidth().height(100.dp)) } }
        }
        val screens = ScreenScroller(listState, scope)
        val screen = compose.runOnIdle { listState.layoutInfo.viewportEndOffset }
        compose.mainClock.autoAdvance = false

        compose.runOnUiThread { screens.turn(1) }
        compose.mainClock.advanceTimeBy(100)
        compose.runOnUiThread { screens.turn(1) }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()

        val scrolled = listState.firstVisibleItemIndex * 300 + listState.firstVisibleItemScrollOffset
        assertEquals(2 * 0.9f * screen, scrolled.toFloat(), 5f)
    }

    @Test
    fun stoppingOnTheSurahNameThatEndsAPageSettlesOnItsFirstVerse() {
        val place = FlowPlace(FlowAnchor(page = 76, verse = VerseKey(3, 195)))
        showFlowing(76, place)

        compose.runOnIdle {
            scope.launch {
                place.listState.scrollToItem(FlowPlace.textIndex(77) - 1)
                place.listState.animateScrollBy(-20f)
            }
        }
        compose.waitForIdle()

        assertEquals(FlowPlace.textIndex(76), place.listState.firstVisibleItemIndex)
        assertEquals(listOf(VerseKey(4, 1)), settled)
    }

    @Test
    fun goingBackDuringAFlingReportsNoOtherVerse() {
        val place = FlowPlace(FlowAnchor(page = 42, verse = VerseKey(2, 253)))
        showFlowing(42, place)
        val loaded = checkNotNull(flowing)
        flowing = loaded.copy(pages = loaded.pages - 43)
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.onRoot().performTouchInput { swipeUp(durationMillis = 100) }
        compose.mainClock.advanceTimeBy(100)
        assertTrue(place.listState.isScrollInProgress)

        compose.runOnUiThread { place.goTo(43, VerseKey(2, 259)) }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        flowing = loaded
        compose.waitForIdle()

        assertFalse("$settled", settled.any { it != VerseKey(2, 259) })
        assertEquals(VerseKey(2, 259), place.anchor.verse)
        assertTrue(place.listState.firstVisibleItemScrollOffset > 0)
    }

    @Test
    fun rotatingBackOpensThePageReadInLandscape() {
        var state by mutableStateOf(realReaderState(42))
        var orientation = Configuration.ORIENTATION_PORTRAIT
        var scroller: ReaderScroller? = null
        val tester = StateRestorationTester(compose)
        tester.setContent {
            val configuration = Configuration(LocalConfiguration.current).also { it.orientation = orientation }
            CompositionLocalProvider(LocalConfiguration provides configuration) {
                scroller = rememberReaderScroller(state, orientation == Configuration.ORIENTATION_LANDSCAPE)
            }
        }

        ReadingView.entries.forEach { view ->
            state = realReaderState(42, ReadingSettings(view = view))
            compose.waitForIdle()
            orientation = Configuration.ORIENTATION_LANDSCAPE
            tester.emulateSavedInstanceStateRestore()
            state = realReaderState(50, ReadingSettings(view = view))
            orientation = Configuration.ORIENTATION_PORTRAIT
            tester.emulateSavedInstanceStateRestore()

            when (val shown = scroller) {
                is VerseScroller -> assertEquals(
                    state.anchor,
                    shown.verses.verseAt(shown.listState.firstVisibleItemIndex),
                )

                else -> assertEquals("$view", 50, shown?.shownPage)
            }
        }
    }

    private fun showFlowing(page: Int, place: FlowPlace) {
        flowing = realReaderState(page, ReadingSettings(view = ReadingView.Flowing))
        compose.setContent {
            scope = rememberCoroutineScope()
            TawakkulTheme(readingMode = ReadingMode.Light) {
                FlowingView(
                    state = checkNotNull(flowing),
                    place = place,
                    interaction = PageInteraction(selecting = false, onTap = {}, onSelectVerse = {}),
                    actions = ReaderActions(onVerseSettled = settled::add),
                    contentPadding = PaddingValues(),
                )
            }
        }
        compose.waitForIdle()
    }
}
