package com.tawakkul.feature.adhkar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import com.tawakkul.core.designsystem.theme.TawakkulTheme
import com.tawakkul.core.model.AdhkarSet
import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.model.SetProgress
import com.tawakkul.core.model.VerseRange
import java.time.Instant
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
@Config(qualifiers = "w390dp-h844dp-xhdpi", sdk = [35])
class AdhkarSetScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var progress by mutableStateOf(AdhkarFixtures.progress())
    private var settings by mutableStateOf(AdhkarSettings())
    private var closed = 0
    private var recited by mutableStateOf<RecitedVerses?>(null)
    private val opened = mutableListOf<VerseRange>()
    private var next by mutableStateOf<AdhkarSet?>(null)
    private var asks by mutableStateOf(Asks())
    private val answers = mutableListOf<String>()

    private val counter = hasClickAction() and SemanticsMatcher("is the counter") {
        it.config.getOrNull(SemanticsProperties.StateDescription)?.contains(Regex(" of |Complete")) == true
    }

    @Test
    fun aTapOnTheWordsCounts() {
        show()

        repeat(2) { compose.onNodeWithText("أَسْتَغْفِرُ اللَّهَ").performClick() }

        compose.onNode(hasStateDescription("2 of 3")).assertIsDisplayed()
    }

    @Test
    fun aTapOnAButtonDoesNotCount() {
        show()

        compose.onNodeWithText("Transliteration").performClick()

        compose.onNodeWithText("Astaghfirullāh").assertIsDisplayed()
        compose.onNode(hasStateDescription("0 of 3")).assertIsDisplayed()
    }

    @Test
    fun theNextDhikrComesByItself() {
        show()

        say(times = 3)

        compose.onNodeWithText("2 of 3").assertIsDisplayed()
        compose.onNode(hasStateDescription("0 of 1")).assertIsDisplayed()
    }

    @Test
    fun aSkippedDhikrIsOfferedAtTheEndAndLeadsToTheStar() {
        show()
        compose.onRoot().performTouchInput { swipeLeft() }
        say(times = 1)
        say(times = 10)

        compose.onNodeWithText("1 dhikr left to say").assertIsDisplayed()
        compose.onNodeWithText("Go back").performClick()
        say(times = 3)

        compose.onNodeWithText("You have finished this set").assertIsDisplayed()
        compose.onNodeWithText("Done").performClick()
        assertEquals(1, closed)
    }

    @Test
    fun itOpensAtTheKeptPlace() {
        progress = AdhkarFixtures.progress(said = mapOf(661 to 3)).copy(place = 920)
        show()

        compose.onNodeWithText("3 of 3").assertIsDisplayed()
        compose.onNode(hasStateDescription("0 of 10")).assertIsDisplayed()
    }

    @Test
    fun aNewRoundReturnsToTheBeginning() {
        progress = AdhkarFixtures.progress(said = mapOf(661 to 3)).copy(place = 920)
        show()

        progress = AdhkarFixtures.progress().copy(round = Instant.EPOCH)

        compose.onNodeWithText("1 of 3").assertIsDisplayed()
    }

    @Test
    fun aScreenReaderCanMoveWithoutSwiping() {
        show()
        val actions = compose.onNode(counter).fetchSemanticsNode().config[SemanticsActions.CustomActions]

        compose.runOnUiThread { actions.first { it.label == "Next dhikr" }.action() }

        compose.onNodeWithText("2 of 3").assertIsDisplayed()
    }

    @Test
    fun markingAsDoneShowsTheEnd() {
        show()

        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Mark as done").performClick()

        compose.onNodeWithText("You have finished this set").assertIsDisplayed()
        compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo(1f, 0f..1f))).assertIsDisplayed()
    }

    @Test
    fun theSleepSetEndsWithAlMulk() {
        progress = AdhkarFixtures.progress(AdhkarSet.Sleep, isMarkedDone = true)
        show()

        compose.onNodeWithContentDescription("Play, Surah Al-Mulk").performClick()
        compose.onNodeWithContentDescription("Pause, Surah Al-Mulk").assertIsDisplayed()
        compose.onNodeWithContentDescription("Open in the Mushaf, Surah Al-Mulk").performClick()

        assertEquals(listOf(AlMulk), opened)
        assertTrue(progress.said.isEmpty())
    }

    @Test
    fun otherSetsEndWithoutAlMulk() {
        progress = AdhkarFixtures.progress(isMarkedDone = true)
        show()

        compose.onNodeWithText("Surah Al-Mulk").assertDoesNotExist()
    }

    @Test
    fun atTheLargestTextLongWordsScrollAndTheCounterStays() {
        RuntimeEnvironment.setFontScale(2f)
        settings = AdhkarSettings(textSize = 36, transliteration = true)
        progress = AdhkarFixtures.progress().copy(place = 662)
        show()

        compose.onNode(counter).assertIsDisplayed().performClick()

        assertTrue(progress.said.containsKey(662))
    }

    @Test
    fun tappingOnWhileTheNextDhikrSlidesInDoesNotStopIt() {
        show()
        repeat(3) { compose.onNode(counter).performClick() }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(STAR_MILLIS)
        while (compose.onAllNodes(hasStateDescription("0 of 1")).fetchSemanticsNodes().isEmpty()) {
            compose.mainClock.advanceTimeByFrame()
        }

        compose.onNode(counter).performClick()
        compose.mainClock.autoAdvance = true

        compose.onNodeWithText("أَسْتَغْفِرُ اللَّهَ").assertIsNotDisplayed()
    }

    @Test
    fun anExtraTapOnTheWordsNeverHoldsBackTheNextDhikr() {
        show()
        val held = (1..12).filter { frames ->
            compose.mainClock.autoAdvance = true
            compose.runOnUiThread {
                progress =
                    AdhkarFixtures.progress().copy(round = Instant.ofEpochSecond(frames.toLong()))
            }
            compose.waitForIdle()
            repeat(3) { compose.onNode(counter).performClick() }
            compose.mainClock.autoAdvance = false
            compose.mainClock.advanceTimeBy(SLIDE_STARTS)
            repeat(frames) { compose.mainClock.advanceTimeByFrame() }
            compose.onRoot().performTouchInput { down(Offset(width / 2f, height * WORDS)) }
            compose.mainClock.advanceTimeBy(HELD)
            compose.onRoot().performTouchInput { up() }
            compose.mainClock.autoAdvance = true
            compose.mainClock.advanceTimeBy(STAR_MILLIS)
            compose.waitForIdle()
            compose.onAllNodes(hasText("1 of 3")).fetchSemanticsNodes().isNotEmpty()
        }

        assertEquals(emptyList<Int>(), held)
    }

    @Test
    fun theFinishedAfterPrayerSetLeadsOnInOneTap() {
        progress = AdhkarFixtures.progress(AdhkarSet.AfterPrayer, isMarkedDone = true)
        next = AdhkarSet.Evening
        show()

        compose.onNodeWithText("Continue to evening adhkar").performClick()
        assertEquals(listOf("continue Evening"), answers)

        compose.onNodeWithText("Done").performClick()
        assertEquals(1, closed)
    }

    @Test
    fun onOnePageDoneStaysWhereThereIsMore() {
        settings = AdhkarSettings(plainReading = true)
        next = AdhkarSet.Morning
        show()

        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Done"))
        compose.onNodeWithText("Done").performClick()

        assertEquals(0, closed)
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Continue to morning adhkar"))
    }

    @Test
    fun aSetClosedUnfinishedLeavesThePill() {
        progress = AdhkarFixtures.progress(said = mapOf(661 to 3)).copy(place = 920)
        show()
        say(times = 10)

        compose.onNodeWithText("Close").performClick()

        assertEquals(listOf("close"), answers)
    }

    @Test
    fun theQuestionWaitsForTheEndOfTheSet() {
        asks = Asks(toRemind = true)
        show()
        compose.onNodeWithText("Remind you after Fajr and after Asr?").assertDoesNotExist()

        progress = progress.copy(isMarkedDone = true)

        compose.onNodeWithText("Remind you after Fajr and after Asr?").assertIsDisplayed()
        compose.onNodeWithText("Remind me").performClick()
        compose.onNodeWithText("No thanks").performClick()
        assertEquals(listOf("remind true", "remind false"), answers)
    }

    @Test
    fun theSleepSetOffersItsReminderAtTheChosenTime() {
        asks = Asks(offersSleep = true)
        show()

        compose.onNodeWithText("Remind you at", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Remind me").performClick()

        assertEquals(listOf("sleep true"), answers)
    }

    private fun say(times: Int) {
        repeat(times) { compose.onNode(counter).performClick() }
        compose.mainClock.advanceTimeBy(STAR_MILLIS)
        compose.waitForIdle()
    }

    private fun show() = compose.setContent {
        TawakkulTheme {
            AdhkarSetScreen(
                state = AdhkarFixtures.ready(progress, settings, next, asks).copy(recited = recited),
                actions = AdhkarSetActions(
                    onBack = { closed++ },
                    onCount = { index -> progress = progress.plusOne(index) },
                    onMarkDone = { progress = progress.copy(isMarkedDone = it) },
                    passages = PassageActions(
                        onPlay = { recited = RecitedVerses(it, verse = null, isPlaying = true) },
                        onOpen = { opened += it },
                    ),
                    onClose = { answers += "close" },
                    onContinue = { answers += "continue $it" },
                    onReminderAnswer = { answers += "remind $it" },
                    onSleepAnswer = { answers += "sleep $it" },
                    onSettingsChange = { settings = it(settings) },
                ),
            )
        }
    }

    private fun SetProgress.plusOne(index: Int): SetProgress {
        val item = dhikr[index]
        val times = (timesSaid(item) + 1).coerceAtMost(checkNotNull(item.dhikr.count).full)
        return copy(said = said + (item.dhikr.id to times))
    }

    private companion object {
        const val STAR_MILLIS = 800L
        const val SLIDE_STARTS = 640L
        const val HELD = 80L
        const val WORDS = 0.3f
    }
}
