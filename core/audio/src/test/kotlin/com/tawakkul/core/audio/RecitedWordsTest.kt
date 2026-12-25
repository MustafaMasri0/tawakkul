package com.tawakkul.core.audio

import android.content.Context
import android.os.Looper
import androidx.media3.common.Player
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.model.Revelation
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VersePause
import com.tawakkul.core.model.WordRange
import com.tawakkul.core.testing.FakeListeningSettingsRepository
import com.tawakkul.core.testing.FakeNetworkMonitor
import com.tawakkul.core.testing.FakeQuranRepository
import com.tawakkul.core.testing.FakeRecitationDownloads
import java.time.Duration
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSystemClock

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RecitedWordsTest {
    private val device = FakePlayer()
    private var connection = CompletableDeferred(Unit)
    private val settings = FakeListeningSettingsRepository()
    private lateinit var controls: ListeningControls
    private lateinit var player: SessionRecitationPlayer

    @Test
    fun followsEachWord() = listening {
        play(VerseKey(112, 2), VerseKey(112, 3))
        val shown = shownWords()

        device.reach(0)
        pass(playback.part.duration)

        assertEquals(listOf(1, 2).map { WordRange(VerseKey(112, 2), it..it) }, shown.filterNotNull().distinct())
    }

    @Test
    fun stepsBackWhenTheReciterRepeats() = listening {
        play(REPEATED, REPEATED)
        val shown = shownWords()

        device.reach(0)
        pass(playback.part.duration)

        val recited = shown.filterNotNull().map { it.positions }
        assertEquals(playback.part.words.map(TimedWords::positions), recited)
        assertTrue(recited.zipWithNext().any { (before, after) -> after.first < before.first })
    }

    @Test
    fun keepsUpAtDoubleSpeed() = listening {
        play(REPEATED, REPEATED)
        controls.playAt(2f)
        val shown = shownWords()

        device.reach(0)
        pass(playback.part.duration / 2)

        assertEquals(playback.part.words.map(TimedWords::positions), shown.filterNotNull().map { it.positions })
    }

    @Test
    fun theBasmalaAndTheSilenceBetweenVersesHaveNoWord() = listening {
        play(VerseKey(112, 1))
        controls.pauseBetweenVerses(VersePause.FiveSeconds)
        val shown = shownWords()
        assertNull(shown.last())

        device.reach(1)
        pass(FIRST_WORD)
        assertEquals(WordRange(VerseKey(112, 1), 1..1), shown.last())

        device.finishItem()
        pass(LONGEST_WAIT)
        assertEquals("silence", device.currentMediaItem?.localConfiguration?.uri?.scheme)
        assertNull(shown.last())
    }

    @Test
    fun aReciterWithoutTimingsHasNoWords() = listening {
        settings.setReciter(Recitation.Muaiqly.name)
        play(VerseKey(112, 2))

        assertNull(shownWords().last())
        assertFalse(playback.passage.hasWords)
    }

    @Test
    fun aTappedWordMovesTheRecitationThere() = listening {
        play(VerseKey(112, 2))
        val shown = shownWords()

        player.moveTo(VerseKey(112, 4), word = 3)
        idle()

        assertEquals(VerseKey(112, 4), playback.verse)
        assertEquals(playback.part.words[2].start, device.currentPosition)
        assertEquals(WordRange(VerseKey(112, 4), 3..3), shown.last())
        assertEquals(listOf("112:2", "112:3", "112:4"), device.items.map { it.mediaId })
    }

    @Test
    fun aNearbyWordInTheSameVerseIsShownAtOnce() = listening {
        play(VerseKey(112, 2))
        val shown = shownWords()
        pass(playback.part.words[1].start + STEP)
        assertEquals(2..2, shown.last()?.positions)

        player.moveTo(VerseKey(112, 2), word = 1)
        idle()

        assertEquals(1..1, shown.last()?.positions)
    }

    @Test
    fun aWordOutsideThePassageStartsFromIt() = listening {
        play(VerseKey(112, 3), VerseKey(112, 3))

        player.moveTo(VerseKey(112, 1), word = 2)
        idle()

        assertEquals(VerseKey(112, 1), playback.verse)
        assertFalse(playback.part.basmala)
        assertEquals("112:1", device.currentMediaItem?.mediaId)
        assertEquals(playback.part.words[1].start, device.currentPosition)
        assertEquals(VerseKey(112, 4), playback.passage.last)
    }

    @Test
    fun aWordTappedWhileThePlayerConnectsIsKept() = listening {
        idle()
        connection = CompletableDeferred()
        player.play(VerseKey(112, 2), VerseKey(112, 4))
        idle()

        player.moveTo(VerseKey(112, 3), word = 2)
        idle()
        connection.complete(Unit)
        idle()

        assertEquals("112:3", device.currentMediaItem?.mediaId)
        assertEquals(playback.part.words[1].start, device.currentPosition)
        assertEquals(VerseKey(112, 2) to VerseKey(112, 4), playback.passage.run { first to last })
    }

    private val playback: Playback get() = checkNotNull(player.playback.value)

    private fun play(from: VerseKey, to: VerseKey? = null) {
        idle()
        player.play(from, to)
        idle()
        device.reach(0)
        idle()
    }

    private fun TestScope.shownWords(): List<WordRange?> = mutableListOf<WordRange?>().also { shown ->
        backgroundScope.launch { player.words.collect { shown += it } }
    }

    private fun TestScope.pass(millis: Long) {
        idle()
        repeat((millis / STEP).toInt()) {
            ShadowSystemClock.advanceBy(Duration.ofMillis(STEP))
            advanceTimeBy(STEP)
        }
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun listening(test: suspend TestScope.() -> Unit) = runTest(UnconfinedTestDispatcher()) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val network = FakeNetworkMonitor()
        val passages = Passages(
            context,
            FakeQuranRepository(surahs = listOf(14, 112).map { Surah(it, "", "", "", 4, Revelation.Meccan, 1) }),
            VerseDurations(context, dispatcher),
            WordTimings(context, dispatcher),
        )
        controls = ListeningControls(settings, backgroundScope)
        player = SessionRecitationPlayer(
            object : PlayerConnection {
                override suspend fun connect(onLost: () -> Unit): Player {
                    connection.await()
                    return VersePlayer(device)
                }

                override fun release() = Unit
            },
            passages,
            MobileDataGate(network, HeadphoneMonitor(context), settings, backgroundScope),
            network,
            ReciterChoice(settings),
            FakeRecitationDownloads(),
            controls,
            SleepTimer(backgroundScope),
            backgroundScope,
        )
        test()
    }

    private companion object {
        const val STEP = 10L
        const val FIRST_WORD = 100L
        const val LONGEST_WAIT = 300L
        val REPEATED = VerseKey(14, 29)
    }
}
