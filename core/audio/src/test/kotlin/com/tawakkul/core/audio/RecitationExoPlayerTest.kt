package com.tawakkul.core.audio

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Looper
import androidx.annotation.OptIn
import androidx.core.content.getSystemService
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.ByteArrayDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException
import androidx.media3.datasource.TransferListener
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.RenderersFactory
import androidx.media3.test.utils.FakeRenderer
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.model.VersePause
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.time.Duration
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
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

@OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RecitationExoPlayerTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private var failure: (DataSpec) -> IOException? = { null }
    private val player = ExoPlayer.Builder(
        context,
        RenderersFactory { _, _, _, _, _ ->
            arrayOf(FakeRenderer(C.TRACK_TYPE_AUDIO))
        },
    )
        .forRecitation(context) { FlakySource() }
        .build()

    @After
    fun release() = player.release()

    @Test
    fun keepsTryingUntilTheConnectionReturns() {
        val attempts = AtomicInteger()
        failure = { IOException("offline").takeIf { attempts.incrementAndGet() <= OFFLINE_ATTEMPTS } }

        start()
        runUntil { attempts.get() > OFFLINE_ATTEMPTS && player.playbackState == Player.STATE_READY }

        assertTrue(player.isPlaying)
    }

    @Test
    fun returnsAfterALongTimeOffline() {
        val offline = AtomicBoolean(true)
        failure = { IOException("offline").takeIf { offline.get() } }

        start()
        repeat(OFFLINE_SECONDS) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
            Thread.sleep(1)
        }
        assertNull(player.playerError)

        offline.set(false)
        runUntil { player.isPlaying }
    }

    @Test
    fun givesUpOnAMissingFile() {
        failure = { InvalidResponseCodeException(404, null, null, emptyMap(), it, byteArrayOf()) }

        start()
        runUntil { player.playerError != null }

        assertEquals(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, player.playerError?.errorCode)
    }

    @Test
    fun playsVersesOneAfterTheOther() {
        start(verses = 3)

        runUntil { player.playbackState == Player.STATE_ENDED }

        assertEquals(2, player.currentMediaItemIndex)
    }

    @Test
    fun shortSoundsPauseItAndItReturns() {
        start()
        runUntil { player.isPlaying }
        val focus = checkNotNull(shadowOf(context.getSystemService<AudioManager>()).lastAudioFocusRequest)

        focus.listener.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK)
        runUntil { !player.isPlaying }
        assertEquals(1f, player.volume)
        assertTrue(player.playWhenReady)
        assertEquals(Player.PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS, player.playbackSuppressionReason)

        focus.listener.onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN)
        runUntil { player.isPlaying }
    }

    @Test
    fun unpluggingHeadphonesPausesUntilThePersonResumes() {
        start()
        runUntil { player.isPlaying }

        context.sendBroadcast(Intent(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
        runUntil { !player.isPlaying }

        assertFalse(player.playWhenReady)
    }

    @Test
    fun recitesSilencesAndRepeatsInOrder() {
        val queue = RecitationQueue(player)
        val parts = (1..2).map { RecitedPart(VerseKey(112, it), 1_000L) }
        val items = parts.associateWith { MediaItem.fromUri("https://example.com/${it.verse.ayah}.wav") }
        val passage = RecitedPassage(Recitation.Alafasy, parts)
        var plan = RecitationPlan(passage, ListeningOptions(verseTimes = 2))
        val heard = mutableListOf<RecitedStep>()
        player.addListener(
            object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) {
                    val step = queue.step?.takeIf { it != heard.lastOrNull() } ?: return
                    heard += step
                    queue.settle(plan, items, step)
                }
            },
        )
        queue.load(plan, items, RecitedStep(0))
        player.prepare()
        player.play()
        runUntil { player.isPlaying }
        plan = plan.copy(options = ListeningOptions(verseTimes = 2, pause = VersePause.TwoSeconds))
        queue.settle(plan, items, checkNotNull(queue.step))
        plan = plan.copy(options = ListeningOptions(verseTimes = 2, pause = VersePause.FiveSeconds))
        queue.settle(plan, items, checkNotNull(queue.step))
        runUntil { queue.step?.kind == StepKind.Pause }
        assertEquals(5_000L, player.duration)

        runUntil { player.playbackState == Player.STATE_ENDED }

        assertNull(player.playerError)
        assertEquals(
            listOf("1.1", "1.1~", "1.2", "1.2~", "2.1", "2.1~", "2.2"),
            heard.map { "${it.index + 1}.${it.verseRound}" + if (it.kind == StepKind.Pause) "~" else "" },
        )
    }

    private fun start(verses: Int = 1) {
        player.setMediaItems(List(verses) { MediaItem.fromUri("https://example.com/$it.wav") })
        player.prepare()
        player.play()
    }

    private fun runUntil(condition: () -> Boolean) {
        val deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos()
        while (!condition()) {
            check(System.nanoTime() < deadline) { "stuck in state ${player.playbackState}" }
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(10))
            Thread.sleep(1)
        }
    }

    private inner class FlakySource : DataSource {
        private val sound = ByteArrayDataSource(SilentWav)

        override fun open(dataSpec: DataSpec): Long {
            failure(dataSpec)?.let { throw it }
            return sound.open(dataSpec)
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int) = sound.read(buffer, offset, length)

        override fun addTransferListener(transferListener: TransferListener) = Unit

        override fun getUri(): Uri? = sound.uri

        override fun close() = sound.close()
    }

    private companion object {
        const val OFFLINE_ATTEMPTS = 12
        const val OFFLINE_SECONDS = 660
        const val RATE = 8_000

        val SilentWav: ByteArray = ByteBuffer.allocate(44 + RATE * 2).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()).putInt(36 + RATE * 2).put("WAVEfmt ".toByteArray())
            putInt(16).putShort(1).putShort(1).putInt(RATE).putInt(RATE * 2).putShort(2).putShort(16)
            put("data".toByteArray()).putInt(RATE * 2)
        }.array()
    }
}
