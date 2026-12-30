package com.tawakkul.core.audio

import android.content.Context
import android.os.Looper
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.MediaSession
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.model.Revelation
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VersePause
import com.tawakkul.core.testing.FakeListeningSettingsRepository
import com.tawakkul.core.testing.FakeNetworkMonitor
import com.tawakkul.core.testing.FakeQuranRepository
import com.tawakkul.core.testing.FakeRecitationDownloads
import java.time.Duration
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.After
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
class RepeatAndTimingTest {
    private val device = FakePlayer()
    private val outside = VersePlayer(device)
    private val settings = FakeListeningSettingsRepository()
    private val network = FakeNetworkMonitor()
    private var session: MediaSession? = null
    private var controller: MediaController? = null
    private lateinit var gate: MobileDataGate
    private lateinit var controls: ListeningControls
    private lateinit var sleepTimer: SleepTimer
    private lateinit var player: SessionRecitationPlayer

    @After
    fun release() {
        controller?.release()
        session?.release()
    }

    @Test
    fun repeatsEachVerse() = listening {
        play(2, 3)
        controls.repeatVerse(2)

        assertEquals(listOf("2", "2", "3", "3"), heard())
        assertNull(player.playback.value)
    }

    @Test
    fun repeatsTheRange() = listening {
        play(2, 3)
        controls.repeatRange(3)

        assertEquals(listOf("2", "3", "2", "3", "2", "3"), heard())
    }

    @Test
    fun repeatsVersesInsideARepeatedRange() = listening {
        play(2, 3)
        controls.repeatVerse(2)
        controls.repeatRange(2)

        assertEquals(listOf("2", "2", "3", "3", "2", "2", "3", "3"), heard())
    }

    @Test
    fun theBasmalaIsRecitedOnce() = listening {
        play(1, 2)
        controls.repeatVerse(2)
        controls.repeatRange(2)
        controls.pauseBetweenVerses(VersePause.TwoSeconds)

        assertEquals(
            "basmala 1 ~2000 1 ~2000 2 ~2000 2 ~2000 1 ~2000 1 ~2000 2 ~2000 2",
            heard().joinToString(" "),
        )
    }

    @Test
    fun repeatsWithoutEndAndKeepsThePlaylistShort() = listening {
        play(2, 4)
        controls.repeatVerse(Repeats.ENDLESS)

        assertEquals(List(300) { "2" }, heard(atMost = 300))
        assertTrue(device.items.size <= 5)
        assertEquals(301, playback.verseRepeat.round)
    }

    @Test
    fun countsTheRounds() = listening {
        play(2, 3)
        controls.repeatVerse(2)
        controls.repeatRange(3)
        repeat(5) { finishItem() }

        assertEquals(VerseKey(112, 2), playback.verse)
        assertEquals(Repetition(2, 2), playback.verseRepeat)
        assertEquals(Repetition(2, 3), playback.rangeRepeat)
    }

    @Test
    fun aNewReciterKeepsTheRounds() = listening {
        play(1, 2)
        controls.repeatVerse(2)
        controls.repeatRange(2)
        repeat(2) { finishItem() }
        assertEquals("1 round 2, range 1", place())

        settings.setReciter(Recitation.Husary.name)
        idle()

        assertEquals("1 round 2, range 1", place())
        assertEquals(Recitation.Husary, playback.passage.recitation)
        assertTrue(device.items.all { "/Husary_128kbps/" in it.localConfiguration?.uri.toString() })
        assertEquals(listOf("1", "2", "2", "1", "1", "2", "2"), heard())
    }

    @Test
    fun aNewReciterDuringAPauseStartsThatVerseAgain() = listening {
        play(2, 3)
        controls.pauseBetweenVerses(VersePause.TwoSeconds)
        finishItem()

        settings.setReciter(Recitation.Husary.name)

        assertEquals(listOf("2", "~2000", "3"), heard())
    }

    @Test
    fun aNewRangeKeepsTheNewReciter() = listening {
        play(2, 4)
        settings.setReciter(Recitation.Husary.name)
        idle()

        player.changeRange(1..3)
        idle()

        assertEquals(Recitation.Husary, playback.passage.recitation)
        assertTrue(device.items.all { "/Husary_128kbps/" in it.localConfiguration?.uri.toString() })
        assertEquals(listOf("2", "3"), heard())
    }

    @Test
    fun loweringTheRepeatsMovesOnAfterThisOne() = listening {
        play(2, 3)
        controls.repeatVerse(Repeats.ENDLESS)
        repeat(4) { finishItem() }

        controls.repeatVerse(2)

        assertEquals(listOf("2", "3", "3"), heard())
    }

    @Test
    fun pausesAfterEachVerseButNotAfterTheLast() = listening {
        play(2, 4)
        controls.pauseBetweenVerses(VersePause.FiveSeconds)

        assertEquals(listOf("2", "~5000", "3", "~5000", "4"), heard())
    }

    @Test
    fun pausesAsLongAsTheVerse() = listening {
        play(2, 3)
        controls.pauseBetweenVerses(VersePause.VerseLength)

        assertEquals(listOf("2", "~${playback.passage.parts[0].duration}", "3"), heard())
    }

    @Test
    fun aPauseKeepsItsLengthAtAnySpeed() = listening {
        play(2, 3)
        controls.pauseBetweenVerses(VersePause.TwoSeconds)
        controls.playAt(1.5f)
        idle()

        assertEquals(1.5f, device.playbackParameters.speed)
        assertEquals(1f, device.playbackParameters.pitch)
        assertEquals(listOf("2", "~3000", "3"), heard())
    }

    @Test
    fun theVerseStaysMarkedDuringThePause() = listening {
        play(2, 3)
        controls.pauseBetweenVerses(VersePause.TwoSeconds)
        finishItem()

        assertEquals(VerseKey(112, 2), playback.verse)
        assertEquals(PlaybackStatus.Playing, playback.status)
        assertEquals(playback.passage.startOf(1), player.progress.first().elapsed)
    }

    @Test
    fun theBarWaitsDuringThePause() = listening {
        play(2, 3)
        controls.pauseBetweenVerses(VersePause.TenSeconds)
        finishItem()
        val shown = mutableListOf<Long>()
        backgroundScope.launch { player.progress.collect { shown += it.elapsed } }

        pass(Duration.ofSeconds(5), step = Duration.ofMillis(10))

        assertEquals(setOf(playback.passage.startOf(1)), shown.toSet())
    }

    @Test
    fun theBarKeepsPaceAtDoubleSpeed() = listening {
        play(2, 4)
        controls.playAt(2f)
        idle()
        val shown = mutableListOf<Long>()
        backgroundScope.launch { player.progress.collect { shown += it.elapsed } }

        repeat(80) {
            device.reach(0, (it + 1) * 40L)
            idle()
            pass(Duration.ofMillis(20), step = Duration.ofMillis(10))
        }

        assertTrue(shown.last() in 3_100..3_300)
        assertTrue(shown.zipWithNext().all { (before, after) -> after - before in 0..60 })
    }

    @Test
    fun theBarReturnsToTheStartOfARepeatedVerse() = listening {
        play(2, 3)
        controls.repeatVerse(2)
        val shown = mutableListOf<Long>()
        backgroundScope.launch { player.progress.collect { shown += it.elapsed } }
        device.reach(0, 700)
        pass(Duration.ofMillis(100), step = Duration.ofMillis(10))

        finishItem()

        assertEquals(0L, shown.last())
    }

    @Test
    fun nextAndPreviousMoveByVerseThroughRepeatsAndPauses() = listening {
        play(2, 4)
        controls.repeatVerse(Repeats.ENDLESS)
        controls.pauseBetweenVerses(VersePause.TwoSeconds)
        repeat(3) { finishItem() }

        player.next()
        idle()
        assertEquals(VerseKey(112, 3), playback.verse)
        assertEquals(1, playback.verseRepeat.round)

        outside.seekToNext()
        idle()
        assertEquals(VerseKey(112, 4), playback.verse)
        assertFalse(playback.hasNext)

        repeat(2) { finishItem() }
        outside.seekToPreviousMediaItem()
        idle()
        assertEquals(VerseKey(112, 3), playback.verse)
        assertEquals(listOf("3", "~2000", "3"), heard(atMost = 3))
    }

    @Test
    fun nextGoesAroundARepeatedRange() = listening {
        play(2, 3)
        controls.repeatRange(2)
        finishItem()
        assertTrue(playback.hasNext)

        player.next()
        idle()

        assertEquals(VerseKey(112, 2), playback.verse)
        assertEquals(2, playback.rangeRepeat.round)
        assertTrue(playback.hasNext)
    }

    @Test
    fun releasingTheBarWorksInsideARepeat() = listening {
        play(2, 4)
        controls.repeatVerse(3)
        finishItem()

        player.seekTo(playback.passage.startOf(2))
        idle()
        assertEquals(VerseKey(112, 4), playback.verse)

        player.seekTo(0)
        idle()
        assertEquals(VerseKey(112, 2), playback.verse)
        assertEquals(listOf("2", "2", "2", "3"), heard(atMost = 4))
    }

    @Test
    fun aRangeAroundTheVerseKeepsReciting() = listening {
        play(2, 4)
        finishItem()
        device.reach(device.currentMediaItemIndex, 900)
        idle()

        player.changeRange(1..3)
        idle()

        assertEquals(VerseKey(112, 3), playback.verse)
        assertEquals(900L, device.currentPosition)
        assertEquals(VerseKey(112, 1), playback.passage.first)
        controls.repeatRange(2)
        assertEquals(listOf("3", "1", "2", "3"), heard())
    }

    @Test
    fun aRangeAwayFromTheVerseStartsAtItsBeginning() = listening {
        play(3, 4)

        player.changeRange(1..2)
        idle()

        assertTrue(playback.part.basmala)
        assertEquals(listOf("basmala", "1", "2"), heard())
    }

    @Test
    fun aRangeChosenWhilePausedStaysPaused() = listening {
        play(3, 4)
        player.pause()
        idle()

        player.changeRange(1..2)
        idle()

        assertEquals(PlaybackStatus.Paused, playback.status)
        assertEquals(VerseKey(112, 1), playback.verse)
    }

    @Test
    fun theBasmalaStaysWhenTheRangeStillOpensTheSurah() = listening {
        play(1, 4)

        player.changeRange(1..2)
        idle()

        assertTrue(playback.part.basmala)
        assertEquals(listOf("basmala", "1", "2"), heard())
    }

    @Test
    fun theTimerLetsTheVerseFinishAndKeepsThePlace() = listening {
        play(2, 4)
        sleepTimer.choose(SleepChoice.FifteenMinutes)
        pass(Duration.ofMinutes(14))
        assertEquals(1, sleepTimer.sleep.value?.minutesLeft)

        pass(Duration.ofMinutes(2))
        assertEquals(VerseKey(112, 2), playback.verse)
        assertEquals(PlaybackStatus.Playing, playback.status)

        finishItem()
        assertEquals(PlaybackStatus.Paused, playback.status)
        assertEquals(VerseKey(112, 3), playback.verse)
        assertNull(sleepTimer.sleep.value)

        player.resume()
        assertEquals(listOf("3", "4"), heard())
    }

    @Test
    fun theTimerStopsEndlessRepeats() = listening {
        play(2, 4)
        controls.repeatVerse(Repeats.ENDLESS)
        sleepTimer.choose(SleepChoice.FifteenMinutes)
        pass(Duration.ofMinutes(16))

        finishItem()

        assertEquals(PlaybackStatus.Paused, playback.status)
        assertEquals(VerseKey(112, 2), playback.verse)
        assertEquals(2, playback.verseRepeat.round)
    }

    @Test
    fun theTimerEndsDuringAPauseBetweenVerses() = listening {
        play(2, 4)
        controls.pauseBetweenVerses(VersePause.TenSeconds)
        sleepTimer.choose(SleepChoice.FifteenMinutes)
        finishItem()

        pass(Duration.ofMinutes(16))

        assertEquals(PlaybackStatus.Paused, playback.status)
        assertEquals(VerseKey(112, 3), playback.verse)
    }

    @Test
    fun movingToAnotherVerseAfterTheTimeStillStopsThere() = listening {
        play(2, 4)
        sleepTimer.choose(SleepChoice.FifteenMinutes)
        pass(Duration.ofMinutes(16))

        player.next()
        idle()
        assertEquals(PlaybackStatus.Playing, playback.status)
        finishItem()

        assertEquals(PlaybackStatus.Paused, playback.status)
        assertEquals(VerseKey(112, 4), playback.verse)
    }

    @Test
    fun aTimerThatEndsWhilePausedIsForgotten() = listening {
        play(2, 4)
        sleepTimer.choose(SleepChoice.FifteenMinutes)
        player.pause()
        idle()
        pass(Duration.ofMinutes(16))
        assertNull(sleepTimer.sleep.value)

        player.resume()
        assertEquals(listOf("2", "3", "4"), heard())
    }

    @Test
    fun aTimerThatRanOutWhileThePhoneSleptIsForgottenOnResume() = listening {
        play(2, 4)
        sleepTimer.choose(SleepChoice.ThirtyMinutes)
        player.pause()
        idle()
        ShadowSystemClock.advanceBy(Duration.ofHours(8))

        player.resume()
        idle()

        assertNull(sleepTimer.sleep.value)
    }

    @Test
    fun theEndOfTheRangeStopsItsRepeats() = listening {
        play(2, 3)
        controls.repeatRange(Repeats.ENDLESS)
        finishItem()
        finishItem()
        sleepTimer.choose(SleepChoice.EndOfRange)

        assertEquals(listOf("2", "3"), heard())
        assertNull(player.playback.value)
        assertNull(sleepTimer.sleep.value)
    }

    @Test
    fun aPassageCanStartWithItsOwnSleepTimer() = listening {
        play(2, 3)
        controls.repeatRange(Repeats.ENDLESS)

        player.play(VerseKey(112, 3), VerseKey(112, 4), sleep = SleepChoice.EndOfRange)
        idle()

        assertEquals(SleepChoice.EndOfRange, sleepTimer.sleep.value?.choice)
        assertEquals(listOf("3", "4"), heard())
        assertNull(player.playback.value)
        assertNull(sleepTimer.sleep.value)
    }

    @Test
    fun somethingNewKeepsSpeedAndPauseOnly() = listening {
        play(2, 3)
        controls.repeatVerse(3)
        controls.repeatRange(3)
        controls.pauseBetweenVerses(VersePause.TwoSeconds)
        controls.playAt(0.75f)
        sleepTimer.choose(SleepChoice.OneHour)

        play(3, 4)

        assertEquals(ListeningOptions(pause = VersePause.TwoSeconds, speed = 0.75f), controls.options.first())
        assertNull(sleepTimer.sleep.value)
        assertEquals(0.75f, device.playbackParameters.speed)
        assertEquals(VersePause.TwoSeconds, settings.versePause.value)
        assertEquals(0.75f, settings.playbackSpeed.value)
        assertEquals(listOf("3", "~1500", "4"), heard())
    }

    @Test
    fun playingTheSamePassageAgainKeepsItsRepeats() = listening {
        play(2, 3)
        controls.repeatRange(2)
        val passage = playback.passage
        heard()

        player.play(passage.first, passage.last, again = true)
        idle()

        assertEquals(listOf("2", "3", "2", "3"), heard())
    }

    @Test
    fun startsWithTheRememberedSpeedAndPause() {
        settings.playbackSpeed.value = 1.25f
        settings.versePause.value = VersePause.TwoSeconds
        listening {
            play(2, 3)

            assertEquals(1.25f, device.playbackParameters.speed)
            assertEquals(listOf("2", "~2500", "3"), heard())
        }
    }

    @Test
    fun nextAfterTheTimeLeavesARepeatedVerse() = listening {
        play(2, 4)
        controls.repeatVerse(2)
        sleepTimer.choose(SleepChoice.FifteenMinutes)
        pass(Duration.ofMinutes(16))

        player.next()
        idle()

        assertEquals("3 Playing", "${playback.verse.ayah} ${playback.status}")
    }

    @Test
    fun nextOutsideTheAppGoesAroundTheRangeDuringVerseRepeats() = listening {
        play(2, 3)
        controls.repeatVerse(2)
        controls.repeatRange(2)
        repeat(2) { finishItem() }
        assertEquals("3 round 1, range 1", place())
        assertTrue(playback.hasNext)

        outside.seekToNext()
        idle()

        assertEquals("2 round 1, range 2", place())
    }

    @Test
    fun nextGoesAroundTheRangeDuringVerseRepeats() = listening {
        play(2, 3)
        controls.repeatVerse(2)
        controls.repeatRange(2)
        repeat(2) { finishItem() }

        player.next()
        idle()

        assertEquals("2 round 1, range 2", place())
    }

    @Test
    fun aShortSoundAfterTheTimeKeepsTheTimer() = listening {
        play(2, 4)
        controls.repeatVerse(Repeats.ENDLESS)
        sleepTimer.choose(SleepChoice.FifteenMinutes)
        pass(Duration.ofMinutes(16))

        device.loseFocusBriefly()
        idle()
        device.regainFocus()
        idle()
        assertEquals(PlaybackStatus.Playing, playback.status)
        repeat(5) { finishItem() }

        assertEquals(PlaybackStatus.Paused, playback.status)
    }

    @Test
    fun theTimeEndingDuringACallKeepsTheTimer() = listening {
        play(2, 4)
        controls.repeatVerse(Repeats.ENDLESS)
        sleepTimer.choose(SleepChoice.FifteenMinutes)
        pass(Duration.ofMinutes(14))
        device.loseFocusBriefly()
        idle()
        pass(Duration.ofMinutes(2))
        device.regainFocus()
        idle()
        assertEquals(PlaybackStatus.Playing, playback.status)
        repeat(5) { finishItem() }

        assertEquals(PlaybackStatus.Paused, playback.status)
    }

    @Test
    fun aTimerThatRanOutAfterTheEndIsForgotten() = listening {
        play(2, 4)
        assertEquals(listOf("2", "3", "4"), heard())
        assertNull(player.playback.value)
        sleepTimer.choose(SleepChoice.FifteenMinutes)
        pass(Duration.ofMinutes(20))

        player.play(VerseKey(112, 2), VerseKey(112, 4), again = true)
        idle()
        device.reach(0)

        assertEquals(listOf("2", "3", "4"), heard())
    }

    @Test
    fun previousInTheFirstPauseRecitesTheVerseAgain() = listening {
        play(2, 4)
        controls.pauseBetweenVerses(VersePause.TenSeconds)
        finishItem()

        player.previous()
        idle()

        assertEquals("https", device.currentMediaItem?.localConfiguration?.uri?.scheme)
    }

    @Test
    fun twoQuickNextsMoveTwoVerses() = listening {
        play(1, 4)
        controls.repeatVerse(3)
        idle()
        player.next()
        player.next()
        idle()
        assertEquals(VerseKey(112, 2), playback.verse)
        assertEquals("112:2", device.currentMediaItem?.mediaId)
    }

    @Test
    fun theMobileDataQuestionKeepsTheTimer() = listening {
        play(2, 4)
        controls.repeatVerse(Repeats.ENDLESS)
        sleepTimer.choose(SleepChoice.FifteenMinutes)
        pass(Duration.ofMinutes(16))

        network.connection.value = Connection.MobileData
        idle()
        assertEquals(PlaybackStatus.Paused, playback.status)
        gate.listen()
        idle()
        assertEquals(PlaybackStatus.Playing, playback.status)
        repeat(5) { finishItem() }

        assertEquals(PlaybackStatus.Paused, playback.status)
    }

    private val playback: Playback get() = checkNotNull(player.playback.value)

    private fun place() = playback.run { "${verse.ayah} round ${verseRepeat.round}, range ${rangeRepeat.round}" }

    private fun play(first: Int, last: Int) {
        player.play(VerseKey(112, first), VerseKey(112, last))
        idle()
        ShadowSystemClock.advanceBy(Duration.ofMillis(1))
        device.reach(0)
        idle()
    }

    private fun finishItem() {
        idle()
        device.finishItem()
        idle()
    }

    private fun heard(atMost: Int = 100): List<String> {
        idle()
        return buildList {
            while (size < atMost && player.playback.value?.status?.isActive == true) {
                val item = checkNotNull(device.currentMediaItem)
                val uri = checkNotNull(item.localConfiguration).uri
                add(if (uri.scheme == "silence") "~${uri.schemeSpecificPart}" else item.mediaId.substringAfter(':'))
                finishItem()
            }
        }
    }

    private fun TestScope.pass(time: Duration, step: Duration = Duration.ofSeconds(1)) {
        repeat((time.toMillis() / step.toMillis()).toInt()) {
            ShadowSystemClock.advanceBy(step)
            advanceTimeBy(step.toMillis())
        }
        idle()
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun listening(test: suspend TestScope.() -> Unit) = runTest(UnconfinedTestDispatcher()) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val inApp = throughTheSession(context)
        val passages = Passages(
            context,
            FakeQuranRepository(surahs = listOf(Surah(112, "", "", "", 4, Revelation.Meccan, 1))),
            VerseDurations(context, UnconfinedTestDispatcher(testScheduler)),
            WordTimings(context, UnconfinedTestDispatcher(testScheduler)),
        )
        gate = MobileDataGate(network, HeadphoneMonitor(context), settings, backgroundScope)
        controls = ListeningControls(settings, backgroundScope)
        sleepTimer = SleepTimer(backgroundScope)
        player = SessionRecitationPlayer(
            object : PlayerConnection {
                override suspend fun connect(onLost: () -> Unit): Player = inApp

                override fun release() = Unit
            },
            passages,
            gate,
            network,
            ReciterChoice(settings),
            FakeRecitationDownloads(),
            controls,
            sleepTimer,
            backgroundScope,
        )
        test()
    }

    private fun throughTheSession(context: Context): Player {
        val opened = MediaSession.Builder(context, outside).setId("repeat-and-timing").build().also { session = it }
        val connecting = MediaController.Builder(context, opened.token).buildAsync()
        while (!connecting.isDone) idle()
        return connecting.get().also { controller = it }
    }
}
