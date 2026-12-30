package com.tawakkul

import android.os.Looper
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ActivityScenario
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import java.time.Duration
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-port-xhdpi")
class AdhkarVersesJourneyTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @get:Rule
    val recitation = SilentRecitation(mapOf(67 to 1..30, 112 to 1..4))

    private lateinit var screen: ActivityScenario<MainActivity>

    @Before
    fun openTheApp() {
        screen = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun closeTheApp() = screen.close()

    @Test
    fun aVersePlaysOpensInTheMushafAndLeadsBackToItsDhikr() {
        openAdhkar()
        tap(hasClickAction() and hasText("Morning"))
        tap(hasText("Next · 2 of 25"))
        awaitNode(hasStateDescription("0 of 3"))
        tap(hasStateDescription("0 of 3"))
        awaitNode(hasStateDescription("1 of 3"))

        tap(hasContentDescription("Play, Al-Ikhlas 112:1–4"))
        awaitNode(hasContentDescription("Pause, Al-Ikhlas 112:1–4"))
        recitation.player.seekToNext()
        compose.waitUntil(TIMEOUT) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(FRAME))
            recitation.player.currentMediaItem?.mediaId == "112:1"
        }
        repeat(20) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(FRAME)) }
        compose.waitForIdle()
        capture("playing")
        tap(hasContentDescription("Open in the Mushaf, Al-Ikhlas 112:1–4"))
        awaitNode(hasContentDescription("page 604", substring = true))
        capture("mushaf")
        goBack()

        awaitNode(hasStateDescription("1 of 3"))
        awaitNode(hasContentDescription("Pause, Al-Ikhlas 112:1–4"))
        tap(hasText("Next · 3 of 25"))
        awaitNode(hasStateDescription("0 of 3"))
        compose.waitUntil(TIMEOUT) { recitation.player.mediaItemCount == 0 }

        goBack()
        awaitNode(hasText("Daily"))
    }

    @Test
    fun theSleepSetEndsWithAlMulkUntilTheEndOfTheSurah() {
        openAdhkar()
        tap(hasClickAction() and hasText("Before sleep"))
        tap(hasText("No thanks"))
        tap(hasContentDescription("More options"))
        tap(hasText("Mark as done"))

        tap(hasContentDescription("Play, Surah Al-Mulk"))
        awaitNode(hasContentDescription("Pause, Surah Al-Mulk"))
        capture("mulk")
        tap(hasContentDescription("Open in the Mushaf, Surah Al-Mulk"))
        tap(hasContentDescription("Al-Mulk 1. Open the player"))
        awaitNode(hasText("End of the surah"))
        capture("mulk_player")
    }

    @Test
    fun aDuaCollectionLeadsToTheMushafAndBack() {
        openAdhkar()
        tap(hasClickAction() and hasText("Du'a collections"))
        tap(hasClickAction() and hasText("Du'as of the Prophets"))
        awaitNode(hasText("Adam and Hawwa, peace be upon them"))
        capture("prophets")
        val yunus = hasContentDescription("Open in the Mushaf, Al-Anbya 21:87")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(yunus)
        tap(yunus)
        awaitNode(hasContentDescription("page 329", substring = true))
        goBack()

        awaitNode(yunus)
        assertTrue(isShown(hasText("Du'as of the Prophets")))
        goBack()
        awaitNode(hasText("Du'as of the Quran"))
    }

    private fun openAdhkar() {
        tap(hasContentDescription("Open the Tawakkul page"))
        awaitNode(hasText("Explore"))
        compose.onNode(hasText("Adhkar")).performScrollTo()
        tap(hasText("Adhkar"))
        awaitNode(hasText("Daily"))
    }

    private fun goBack() {
        screen.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private fun tap(target: SemanticsMatcher) {
        awaitNode(target)
        compose.onNode(target).performClick()
    }

    private fun awaitNode(matcher: SemanticsMatcher) {
        compose.waitUntil("${matcher.description} never came", TIMEOUT) {
            shadowOf(Looper.getMainLooper()).idle()
            isShown(matcher)
        }
        compose.waitForIdle()
    }

    private fun isShown(matcher: SemanticsMatcher) = compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()

    private fun capture(name: String) = captureScreenRoboImage("build/outputs/roborazzi/adhkar_verses_$name.png")

    private companion object {
        const val TIMEOUT = 30_000L
        const val FRAME = 20L
    }
}
