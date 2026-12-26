package com.tawakkul

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.os.Looper
import androidx.annotation.OptIn
import androidx.compose.ui.semantics.getOrNull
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
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.audio.RecitationService
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.time.Duration
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-port-mdpi")
class ListeningJourneyTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val service = Robolectric.buildService(RecitationService::class.java)
    private lateinit var screen: ActivityScenario<MainActivity>

    @Before
    fun openTheAppWithAlFatihahOnThePhone() {
        val surah = File(app.filesDir, "recitations/Alafasy_128kbps/001").apply { mkdirs() }
        (1..7).forEach { File(surah, "00$it.mp3").writeBytes(SilentMinutes) }
        service.create()
        shadowOf(app).setComponentNameAndServiceForBindService(
            ComponentName(app, RecitationService::class.java),
            service.get().onBind(Intent(MediaSessionService.SERVICE_INTERFACE)),
        )
        playOnTheTestClock()
        screen = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun closeTheApp() {
        screen.close()
        service.destroy()
    }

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
        (2..7).forEach {
            skipTo(it)
            println("DIAG52 after skip $it back=${isShown(backToTheRecitation)} uptime=${android.os.SystemClock.uptimeMillis()}")
        }
        try {
            compose.onNodeWithContentDescription("More for Al-Fatihah 7").assertIsDisplayed()
        } catch (e: AssertionError) {
            Diag.dump(compose, service.get().onGetSession(notification())?.player, "displayed 7")
            throw e
        }
        listOf("Flowing", "Mushaf").forEach { view ->
            changeViewTo(view)
            assertFalse(view, isShown(backToTheRecitation))
        }
    }

    @Test
    fun repro52AVerseLastsAsLongAsItsRecording() {
        play()
        listen(seconds = 10)
        val p = checkNotNull(service.get().onGetSession(notification())).player
        val shown = compose.onAllNodes(openPlayer).fetchSemanticsNodes().map {
            it.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription)
        }
        val state = "state=${p.playbackState} idx=${p.currentMediaItemIndex} pos=${p.currentPosition} " +
            "uptime=${android.os.SystemClock.uptimeMillis()}"
        assertTrue("after 10 s of a 180 s verse: $shown $state", isShown(hasContentDescription("Al-Fatihah 1. Open the player")))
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

    private fun playOnTheTestClock() {
        val player = checkNotNull(service.get().onGetSession(notification())).player
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
            .build()
    }

    private fun skipTo(verse: Int) {
        val session = checkNotNull(service.get().onGetSession(notification()))
        session.player.seekToNext()
        awaitNode(hasContentDescription("Al-Fatihah $verse. Open the player"))
    }

    private fun notification() = MediaSession.ControllerInfo.createTestOnlyControllerInfo(
        app.packageName,
        0,
        0,
        0,
        0,
        true,
        Bundle.EMPTY,
        true,
    )

    private fun awaitNode(matcher: SemanticsMatcher) {
        try {
            compose.waitUntil(TIMEOUT) {
                shadowOf(Looper.getMainLooper()).idle()
                isShown(matcher)
            }
        } catch (e: androidx.compose.ui.test.ComposeTimeoutException) {
            Diag.dump(compose, service.get().onGetSession(notification())?.player, matcher.description)
            throw e
        }
        compose.waitForIdle()
    }

    private fun isShown(matcher: SemanticsMatcher) = compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()

    private companion object {
        const val TIMEOUT = 30_000L
        const val MILLIS = 1_000L
        const val STEPS_PER_SECOND = 50
        const val RATE = 8_000
        const val SOUND = RATE * 2 * 180

        val openPlayer = hasContentDescription("Open the player", substring = true)
        val backToTheRecitation = hasText("Back to the recitation")

        val SilentMinutes: ByteArray = ByteBuffer.allocate(44 + SOUND).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()).putInt(36 + SOUND).put("WAVEfmt ".toByteArray())
            putInt(16).putShort(1).putShort(1).putInt(RATE).putInt(RATE * 2).putShort(2).putShort(16)
            put("data".toByteArray()).putInt(SOUND)
        }.array()
    }
}
