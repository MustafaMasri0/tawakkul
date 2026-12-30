package com.tawakkul.core.audio

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Looper
import androidx.media3.common.Player
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.model.Revelation
import com.tawakkul.core.model.Surah
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.testing.FakeListeningSettingsRepository
import com.tawakkul.core.testing.FakeNetworkMonitor
import com.tawakkul.core.testing.FakeQuranRepository
import com.tawakkul.core.testing.FakeRecitationDownloads
import java.time.Duration
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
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
class SessionRecitationPlayerTest {
    private val device = FakePlayer()
    private val connection = FakeConnection(VersePlayer(device))
    private val network = FakeNetworkMonitor()
    private val settings = FakeListeningSettingsRepository()
    private val downloads = FakeRecitationDownloads()
    private lateinit var gate: MobileDataGate
    private lateinit var player: SessionRecitationPlayer

    @Test
    fun playsFromAVerseToTheEndOfTheSurah() = listening {
        player.play(VerseKey(2, 280))
        idle()

        assertEquals(List(7) { "2:${280 + it}" }, device.items.map { it.mediaId })
        assertTrue(device.items.first().localConfiguration?.uri.toString().endsWith("/Alafasy_128kbps/002280.mp3"))
        assertEquals("Al-Baqarah 280", device.items.first().mediaMetadata.title)
        assertEquals("Mishary Rashid Alafasy", device.items.first().mediaMetadata.artist)
        assertEquals(VerseKey(2, 280), playback.verse)
        assertTrue(playback.status.isActive)
    }

    @Test
    fun playsOnlyTheSelectedVerses() = listening {
        player.play(VerseKey(2, 255), VerseKey(2, 257))
        idle()

        assertEquals(listOf("2:255", "2:256", "2:257"), device.items.map { it.mediaId })
    }

    @Test
    fun opensASurahWithTheBasmala() = listening {
        player.play(VerseKey(112, 1))
        idle()

        assertEquals(listOf("basmala", "112:1", "112:2", "112:3", "112:4"), device.items.map { it.mediaId })
        assertTrue(device.items.first().localConfiguration?.uri.toString().endsWith("/001001.mp3"))
        assertTrue(playback.part.basmala)
        assertEquals(VerseKey(112, 1), playback.verse)
    }

    @Test
    fun addsNoBasmalaToAlFatihahAtTawbahOrTheMiddleOfASurah() = listening {
        listOf(VerseKey(1, 1), VerseKey(9, 1), VerseKey(112, 2)).forEach { verse ->
            player.play(verse)
            idle()

            assertEquals(verse.toString(), device.items.first().mediaId)
        }
    }

    @Test
    fun followsTheVerseBeingRecited() = listening {
        play(VerseKey(2, 255))

        device.reach(2)
        idle()

        assertEquals(VerseKey(2, 257), playback.verse)
    }

    @Test
    fun countsTimeAcrossVerses() = listening {
        play(VerseKey(112, 2), VerseKey(112, 4))

        device.reach(1, position = 500)
        idle()

        val passage = playback.passage
        val progress = player.progress.first()
        assertEquals(passage.parts[0].duration + 500, progress.elapsed)
        assertEquals(passage.parts.sumOf { it.duration }, progress.duration)
    }

    @Test
    fun theBarNeverStepsBackWhenThePlayerCorrectsItsPosition() = listening {
        play(VerseKey(2, 255))
        val shown = shownProgress()

        val reported = listOf(0L, 300L, 600L, 450L, 750L, 1_050L, 900L, 1_200L, 1_500L)
        reported.forEach { position ->
            device.reach(0, position)
            pass(300)
        }

        assertTrue(shown.last() > 0)
        assertEquals(shown.sorted(), shown)
    }

    @Test
    fun theBarKeepsItsPaceIntoTheNextVerse() = listening {
        play(VerseKey(112, 2), VerseKey(112, 4))
        val boundary = playback.passage.startOf(1)
        device.reach(0, boundary - 100)
        val shown = shownProgress()
        pass(200)

        device.reach(1, 0)
        idle()
        pass(50)

        assertEquals(shown.sorted(), shown)
        assertTrue(shown.last() > boundary)
    }

    @Test
    fun aTickDuringTheVerseChangeDoesNotStepBack() = listening {
        play(VerseKey(112, 2), VerseKey(112, 4))
        val boundary = playback.passage.startOf(1)
        device.reach(0, boundary - 100)
        idle()
        val shown = shownProgress(StandardTestDispatcher(testScheduler))
        runCurrent()
        repeat(12) {
            tick()
            runCurrent()
        }

        tick()
        device.reach(1, 0)
        idle()
        runCurrent()

        assertTrue(shown.last() > boundary)
        assertEquals(shown.sorted(), shown)
    }

    @Test
    fun theBarHoldsStillWhilePaused() = listening {
        play(VerseKey(2, 255))
        device.reach(0, 1_000)
        val shown = shownProgress()
        pass(300)
        device.pauseByItself()
        idle()
        val before = shown.last()

        pass(5_000)
        assertEquals(before, shown.last())

        player.resume()
        idle()
        assertEquals(before, shown.last())
    }

    @Test
    fun aShortSeekBackMovesTheBarAtOnce() = listening {
        play(VerseKey(112, 2), VerseKey(112, 4))
        val second = playback.passage.startOf(1)
        device.reach(1, 500)
        val shown = shownProgress()

        player.seekTo(second)
        idle()

        assertEquals(second, shown.last())
    }

    @Test
    fun startsTheNearestVerseWhenTheBarIsReleased() = listening {
        play(VerseKey(112, 2), VerseKey(112, 4))
        val second = playback.passage.startOf(1)

        player.seekTo(second + 300)
        idle()

        assertEquals(VerseKey(112, 3), playback.verse)
        assertEquals(0L, device.currentPosition)
    }

    @Test
    fun movesByVerse() = listening {
        play(VerseKey(2, 255))
        device.reach(1, position = 60_000)

        player.previous()
        idle()
        assertEquals(VerseKey(2, 255), playback.verse)

        player.next()
        idle()
        assertEquals(VerseKey(2, 256), playback.verse)
    }

    @Test
    fun pausesAndResumes() = listening {
        play(VerseKey(2, 255))

        player.pause()
        idle()
        assertEquals(PlaybackStatus.Paused, playback.status)

        player.resume()
        idle()
        assertEquals(PlaybackStatus.Playing, playback.status)
    }

    @Test
    fun showsAPauseThatCameFromElsewhere() = listening {
        play(VerseKey(2, 255))

        device.pauseByItself()
        idle()

        assertEquals(PlaybackStatus.Paused, playback.status)
    }

    @Test
    fun endsAfterTheLastVerse() = listening {
        play(VerseKey(2, 255))

        device.end()
        idle()

        assertNull(player.playback.value)
        assertTrue(connection.released)
    }

    @Test
    fun endsWhenTheNotificationIsDismissed() = listening {
        play(VerseKey(2, 255))
        player.pause()

        device.stop()
        idle()

        assertNull(player.playback.value)
    }

    @Test
    fun aMissingFilePausesAndResumingTriesAgain() = listening {
        play(VerseKey(2, 255))

        device.fail()
        idle()
        assertEquals(PlaybackStatus.Paused, playback.status)

        player.resume()
        idle()
        assertEquals(Player.STATE_BUFFERING, device.playbackState)
        assertTrue(playback.status.isActive)
    }

    @Test
    fun waitsForInternetAndReturnsByItself() = listening {
        play(VerseKey(2, 255))

        network.connection.value = Connection.Offline
        assertEquals(PlaybackStatus.Playing, playback.status)
        device.buffer()
        idle()
        assertEquals(PlaybackStatus.Waiting, playback.status)

        network.connection.value = Connection.Unlimited
        device.load()
        idle()
        assertEquals(PlaybackStatus.Playing, playback.status)
    }

    @Test
    fun aLongSilenceOnASlowConnectionCountsAsWaiting() = listening {
        play(VerseKey(2, 255))
        device.buffer()
        idle()
        assertEquals(PlaybackStatus.Buffering, playback.status)

        testScheduler.advanceTimeBy(5_001)

        assertEquals(PlaybackStatus.Waiting, playback.status)
    }

    @Test
    fun asksBeforeTheFirstListeningOnMobileData() = listening {
        network.connection.value = Connection.MobileData

        player.play(VerseKey(2, 255))
        idle()
        assertTrue(gate.asking.first())
        assertNull(player.playback.value)

        gate.listen()
        idle()
        assertFalse(gate.asking.first())
        assertTrue(playback.status.isActive)
        assertTrue(settings.mobileDataAllowed.value)
    }

    @Test
    fun waitingForWifiStartsNothingAndAsksAgainNextTime() = listening {
        network.connection.value = Connection.MobileData
        player.play(VerseKey(2, 255))
        idle()

        gate.waitForWifi()
        idle()
        assertFalse(gate.asking.first())
        assertNull(player.playback.value)

        player.play(VerseKey(2, 255))
        idle()
        assertTrue(gate.asking.first())
    }

    @Test
    fun aRefusedOrPausedRequestIsAbandoned() = listening {
        val abandoned = mutableListOf<Unit>()
        backgroundScope.launch { player.abandonedRequests.toList(abandoned) }
        play(VerseKey(2, 255))
        player.pause()
        idle()
        assertEquals(0, abandoned.size)

        network.connection.value = Connection.MobileData
        player.resume()
        idle()
        gate.waitForWifi()
        idle()
        assertEquals(1, abandoned.size)

        player.resume()
        idle()
        player.pause()
        idle()
        assertEquals(2, abandoned.size)
    }

    @Test
    fun stoppingEndsTheRecitation() = listening {
        play(VerseKey(2, 255))

        player.stop()
        idle()

        assertNull(player.playback.value)
        assertFalse(device.playWhenReady && device.mediaItemCount > 0)
    }

    @Test
    fun stoppingBeforeTheSoundStartsKeepsItSilent() = listening {
        val connecting = CompletableDeferred<Unit>()
        connection.ready = connecting
        player.play(VerseKey(2, 255))
        idle()

        player.stop()
        connecting.complete(Unit)
        idle()

        assertNull(player.playback.value)
        assertEquals(0, device.mediaItemCount)
    }

    @Test
    fun losingWifiPausesUntilThePersonAnswers() = listening {
        play(VerseKey(2, 255))

        network.connection.value = Connection.MobileData
        idle()
        assertEquals(PlaybackStatus.Paused, playback.status)
        assertTrue(gate.asking.first())

        gate.listen()
        idle()
        assertTrue(playback.status.isActive)
    }

    @Test
    fun losingWifiTwiceAsksTwice() = listening {
        play(VerseKey(2, 255))
        network.connection.value = Connection.MobileData
        idle()
        gate.waitForWifi()
        idle()
        assertEquals(PlaybackStatus.Paused, playback.status)

        player.resume()
        idle()
        assertTrue(gate.asking.first())
        assertEquals(PlaybackStatus.Paused, playback.status)
    }

    @Test
    fun wifiReturningAnswersTheQuestion() = listening {
        play(VerseKey(2, 255))
        network.connection.value = Connection.MobileData
        idle()

        network.connection.value = Connection.Unlimited
        idle()

        assertFalse(gate.asking.first())
        assertEquals(PlaybackStatus.Playing, playback.status)
        assertFalse(settings.mobileDataAllowed.value)
    }

    @Test
    fun unpluggingHeadphonesMeansWifiReturningPlaysNothing() = listening {
        play(VerseKey(2, 255))
        network.connection.value = Connection.MobileData
        idle()

        unplugHeadphones()
        network.connection.value = Connection.Unlimited
        idle()

        assertFalse(gate.asking.first())
        assertEquals(PlaybackStatus.Paused, playback.status)
    }

    @Test
    fun unpluggingHeadphonesCancelsAPlayThatWaitsForTheAnswer() = listening {
        network.connection.value = Connection.MobileData
        player.play(VerseKey(2, 255))
        idle()

        unplugHeadphones()
        network.connection.value = Connection.Unlimited
        idle()

        assertNull(player.playback.value)
    }

    @Test
    fun aHeadsetPlayWhileTheQuestionIsOpenStaysPaused() = listening {
        play(VerseKey(2, 255))
        network.connection.value = Connection.MobileData
        idle()

        device.play()
        idle()

        assertTrue(gate.asking.first())
        assertEquals(PlaybackStatus.Paused, playback.status)

        gate.listen()
        idle()
        assertEquals(PlaybackStatus.Playing, playback.status)
    }

    @Test
    fun aNotificationPlayOnMobileDataAsksToo() = listening {
        play(VerseKey(2, 255))
        network.connection.value = Connection.MobileData
        idle()
        gate.waitForWifi()
        idle()

        device.play()
        idle()

        assertEquals(PlaybackStatus.Paused, playback.status)
        assertTrue(gate.asking.first())
    }

    @Test
    fun aNewReciterStartsTheCurrentVerseAgain() = listening {
        play(VerseKey(2, 255), VerseKey(2, 257))
        device.reach(1, position = 2_000)
        idle()

        settings.setReciter(Recitation.Husary.name)
        idle()

        assertEquals(Recitation.Husary, playback.passage.recitation)
        assertEquals(VerseKey(2, 256), playback.verse)
        assertEquals(0L, device.currentPosition)
        assertEquals(listOf("2:255", "2:256", "2:257"), device.items.map { it.mediaId })
        assertTrue(device.items.all { "/Husary_128kbps/" in it.localConfiguration?.uri.toString() })
        assertTrue(playback.status.isActive)
    }

    @Test
    fun aNewReciterLeavesAPausedRecitationPaused() = listening {
        play(VerseKey(2, 255))
        player.pause()
        idle()

        settings.setReciter(Recitation.Husary.name)
        idle()

        assertEquals(PlaybackStatus.Paused, playback.status)
        assertEquals(Recitation.Husary, playback.passage.recitation)
    }

    @Test
    fun aNewReciterWhilePausedLoadsNothingOnMobileData() = listening {
        play(VerseKey(2, 255))
        player.pause()
        idle()
        network.connection.value = Connection.MobileData

        settings.setReciter(Recitation.Husary.name)
        idle()

        assertEquals(PlaybackStatus.Paused, playback.status)
        assertEquals(Recitation.Husary, playback.passage.recitation)
        assertEquals(Player.STATE_IDLE, device.playbackState)
        assertFalse(gate.asking.first())

        player.resume()
        idle()
        assertTrue(gate.asking.first())
        gate.listen()
        idle()

        assertTrue(playback.status.isActive)
        assertEquals(Player.STATE_BUFFERING, device.playbackState)
    }

    @Test
    fun aReciterChosenWhileThePlayerConnectsIsTheOneHeard() = listening {
        val connecting = CompletableDeferred<Unit>()
        connection.ready = connecting
        player.play(VerseKey(2, 255))
        idle()

        settings.setReciter(Recitation.Husary.name)
        idle()
        connecting.complete(Unit)
        idle()

        assertEquals(Recitation.Husary, playback.passage.recitation)
        assertTrue(device.items.all { "/Husary_128kbps/" in it.localConfiguration?.uri.toString() })
    }

    @Test
    fun aDownloadedSurahNeverAsksAboutMobileData() = listening {
        downloads.save(Recitation.Alafasy, 2)
        network.connection.value = Connection.MobileData

        play(VerseKey(2, 255))

        assertFalse(gate.asking.first())
        assertEquals(PlaybackStatus.Playing, playback.status)
    }

    @Test
    fun aDownloadedSurahPlaysOnWhenWifiIsLost() = listening {
        downloads.save(Recitation.Alafasy, 2)
        play(VerseKey(2, 255))

        network.connection.value = Connection.MobileData
        idle()

        assertFalse(gate.asking.first())
        assertEquals(PlaybackStatus.Playing, playback.status)
    }

    @Test
    fun aDownloadedSurahDoesNotWaitForInternet() = listening {
        downloads.save(Recitation.Alafasy, 2)
        network.connection.value = Connection.Offline
        play(VerseKey(2, 255))

        device.buffer()
        idle()

        assertEquals(PlaybackStatus.Buffering, playback.status)
    }

    @Test
    fun aNewReciterNotDownloadedAsksOnMobileData() = listening {
        downloads.save(Recitation.Alafasy, 2)
        network.connection.value = Connection.MobileData
        play(VerseKey(2, 255))

        settings.setReciter(Recitation.Husary.name)
        idle()

        assertTrue(gate.asking.first())
        assertEquals(PlaybackStatus.Paused, playback.status)
    }

    private val playback: Playback get() = checkNotNull(player.playback.value)

    private fun play(from: VerseKey, to: VerseKey? = null) {
        player.play(from, to)
        idle()
        device.reach(0)
        idle()
    }

    private fun TestScope.tick() {
        ShadowSystemClock.advanceBy(Duration.ofMillis(TICK_MILLIS))
        testScheduler.advanceTimeBy(TICK_MILLIS)
    }

    private fun TestScope.shownProgress(context: CoroutineContext = EmptyCoroutineContext): List<Long> =
        mutableListOf<Long>().also { shown ->
            backgroundScope.launch(context) { player.progress.collect { shown += it.elapsed } }
        }

    private fun TestScope.pass(millis: Long) {
        idle()
        repeat((millis / 10).toInt()) {
            ShadowSystemClock.advanceBy(Duration.ofMillis(10))
            testScheduler.advanceTimeBy(10)
        }
    }

    private fun unplugHeadphones() {
        ApplicationProvider.getApplicationContext<Context>()
            .sendBroadcast(Intent(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
        idle()
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun listening(test: suspend TestScope.() -> Unit) = runTest(UnconfinedTestDispatcher()) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        gate = MobileDataGate(network, HeadphoneMonitor(context), settings, backgroundScope)
        val passages = Passages(
            context,
            FakeQuranRepository(
                surahs = listOf(1 to "Al-Fatihah", 2 to "Al-Baqarah", 9 to "At-Tawbah", 112 to "Al-Ikhlas")
                    .map { (number, name) -> Surah(number, name, name, name, 1, Revelation.Meccan, 1) },
            ),
            VerseDurations(context, UnconfinedTestDispatcher(testScheduler)),
            WordTimings(context, UnconfinedTestDispatcher(testScheduler)),
        )
        player = SessionRecitationPlayer(
            connection,
            passages,
            gate,
            network,
            ReciterChoice(settings),
            downloads,
            ListeningControls(settings, backgroundScope),
            SleepTimer(backgroundScope),
            backgroundScope,
        )
        test()
    }

    private class FakeConnection(private val player: Player) : PlayerConnection {
        var released = false
        var ready: Deferred<Unit> = CompletableDeferred(Unit)

        override suspend fun connect(onLost: () -> Unit): Player {
            ready.await()
            return player
        }

        override fun release() {
            released = true
        }
    }
}

private const val TICK_MILLIS = 16L
