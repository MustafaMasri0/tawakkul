package com.tawakkul

import android.os.Looper
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ActivityScenario
import java.time.Duration
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-port-mdpi")
class ListeningJourneyTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @get:Rule
    val recitation = SilentRecitation(mapOf(1 to 1..7))

    private lateinit var screen: ActivityScenario<MainActivity>

    @Before
    fun openTheAppWithAlFatihahOnThePhone() {
        screen = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun closeTheApp() = screen.close()

    @Test
    fun theFullPagePlayerStaysOpenAndControlsTheRecitation() {
        play()
        tap(openPlayer)
        listen(seconds = 1)
        awaitNode(hasText("Change reciter"))

        tap(hasContentDescription("Pause"))
        listen(seconds = 1)
        assertTrue(isShown(hasContentDescription("Play")))
        tap(hasContentDescription("Play"))
        awaitNode(hasContentDescription("Pause"))

        tap(hasContentDescription("Close the player"))
        awaitNode(openPlayer)
    }

    @Test
    fun reopeningTheAppKeepsFollowing() {
        play()
        screen.close()
        listen(seconds = 3)

        screen = ActivityScenario.launch(MainActivity::class.java)

        awaitNode(openPlayer)
        listen(seconds = 1)
        assertFalse(isShown(backToTheRecitation))
    }

    @Test
    fun turningThePageStopsFollowingUntilAskedBack() {
        play()
        compose.onRoot().performTouchInput { swipeRight() }
        awaitNode(hasContentDescription("Al-Baqarah, page 2", substring = true))

        tap(backToTheRecitation)

        awaitNode(hasContentDescription("Al-Fatihah, page 1", substring = true))
        compose.waitUntil(TIMEOUT) { !isShown(backToTheRecitation) }
    }

    @Test
    @Config(qualifiers = "w360dp-h560dp-port-mdpi")
    fun changingTheReadingViewKeepsFollowing() {
        play()
        changeViewTo("Verse by verse")
        (2..7).forEach(::skipTo)
        compose.onNodeWithContentDescription("More for Al-Fatihah 7").assertIsDisplayed()
        listOf("Flowing", "Mushaf").forEach { view ->
            changeViewTo(view)
            assertFalse(view, isShown(backToTheRecitation))
        }
    }

    private fun changeViewTo(view: String) {
        tap(hasContentDescription("Reading view and text size"))
        tap(hasText(view))
        awaitNode(hasText(view) and isOn())
        screen.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        listen(seconds = 1)
    }

    private fun play() {
        tap(hasContentDescription("Play"))
        awaitNode(openPlayer)
        listen(seconds = 1)
        awaitNode(hasContentDescription("Pause"))
    }

    private fun tap(target: SemanticsMatcher) {
        awaitNode(target)
        compose.onNode(target).performClick()
    }

    private fun listen(seconds: Int) = repeat(seconds * STEPS_PER_SECOND) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(MILLIS / STEPS_PER_SECOND))
        Thread.sleep(1)
    }

    private fun skipTo(verse: Int) {
        recitation.player.seekToNext()
        awaitNode(hasContentDescription("Al-Fatihah $verse. Open the player"))
    }

    private fun awaitNode(matcher: SemanticsMatcher) {
        compose.waitUntil(TIMEOUT) {
            shadowOf(Looper.getMainLooper()).idle()
            isShown(matcher)
        }
        compose.waitForIdle()
    }

    private fun isShown(matcher: SemanticsMatcher) = compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()

    private companion object {
        const val TIMEOUT = 30_000L
        const val MILLIS = 1_000L
        const val STEPS_PER_SECOND = 50

        val openPlayer = hasContentDescription("Open the player", substring = true)
        val backToTheRecitation = hasText("Back to the recitation")
    }
}
