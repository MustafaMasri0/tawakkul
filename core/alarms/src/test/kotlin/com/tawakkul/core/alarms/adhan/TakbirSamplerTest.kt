package com.tawakkul.core.alarms.adhan

import android.content.Context
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.audio.AudioManagerCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.ByteArrayDataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.ResolvingDataSource
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.audio.Connection
import com.tawakkul.core.audio.HeadphoneMonitor
import com.tawakkul.core.audio.MobileDataGate
import com.tawakkul.core.audio.PlaybackStatus
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.testing.FakeAlertSettingsRepository
import com.tawakkul.core.testing.FakeListeningSettingsRepository
import com.tawakkul.core.testing.FakeNetworkMonitor
import com.tawakkul.core.testing.FakeRecitationPlayer
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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
class TakbirSamplerTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val scope = CoroutineScope(Dispatchers.Main.immediate)
    private val recitations = FakeRecitationPlayer()
    private val network = FakeNetworkMonitor()
    private val gate = MobileDataGate(network, HeadphoneMonitor(context), FakeListeningSettingsRepository(), scope)
    private val asked = mutableListOf<String>()
    private var blocked = listOf("islamweb.net", "archive.org")
    private val sampler = TakbirSampler(
        context,
        AdhanFiles(context),
        FakeAlertSettingsRepository(),
        recitations,
        gate,
        { ResolvingDataSource(ByteArrayDataSource(SilentWav), ::answer) },
        scope,
    )

    @Test
    fun pausesTheRecitationAndGivesItBack() {
        recitations.play(VerseKey(2, 255))

        sampler.play(AdhanRecording.Alafasy)
        idle()
        assertEquals(AdhanRecording.Alafasy, sampler.sample.value.playing)
        assertEquals(PlaybackStatus.Paused, recitations.playback.value?.status)

        sampler.stop()
        idle()
        assertNull(sampler.sample.value.playing)
        assertEquals(PlaybackStatus.Playing, recitations.playback.value?.status)
    }

    @Test
    fun asksOnMobileDataUnlessTheVoiceIsSaved() = runBlocking {
        network.connection.value = Connection.MobileData
        sampler.play(AdhanRecording.Alafasy)
        idle()
        assertTrue(gate.asking.first())
        assertNull(sampler.sample.value.playing)

        AdhanFiles(context).file(AdhanRecording.AlafasyFajr).run {
            parentFile?.mkdirs()
            writeText("adhan")
        }
        sampler.play(AdhanRecording.AlafasyFajr)
        idle()
        assertEquals(AdhanRecording.AlafasyFajr, sampler.sample.value.playing)
    }

    @Test
    fun aBlockedSiteIsReplacedByTheOther() {
        blocked = listOf("islamweb.net")

        sampler.play(AdhanRecording.Alafasy)
        idle()
        assertEquals(AdhanSample(AdhanRecording.Alafasy, isLoading = true), sampler.sample.value)

        waitUntil { sampler.sample.value == AdhanSample(AdhanRecording.Alafasy) }
        assertTrue("archive.org" in asked.last())
        sampler.stop()
    }

    @Test
    fun saysWhenNoSiteAnswersAndGivesTheRecitationBack() {
        recitations.play(VerseKey(2, 255))

        sampler.play(AdhanRecording.Alafasy)

        waitUntil { sampler.sample.value == AdhanSample(failed = AdhanRecording.Alafasy) }
        assertEquals(PlaybackStatus.Playing, recitations.playback.value?.status)

        sampler.stop()
        assertEquals(AdhanSample(), sampler.sample.value)
    }

    @Test
    fun anotherSoundTakingOverEndsTheSampleAndLeavesTheRecitationPaused() {
        AdhanFiles(context).file(AdhanRecording.Alafasy).run {
            parentFile?.mkdirs()
            writeBytes(SilentWav)
        }
        recitations.play(VerseKey(2, 255))
        sampler.play(AdhanRecording.Alafasy)
        waitUntil { audio().lastAudioFocusRequest != null }

        focusListener().onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        waitUntil { sampler.sample.value.playing == null }
        sampler.stop()
        idle()

        assertEquals(PlaybackStatus.Paused, recitations.playback.value?.status)
    }

    private fun focusListener(): AudioManager.OnAudioFocusChangeListener {
        val focus = audio().lastAudioFocusRequest
        return focus.listener ?: AudioFocusRequest::class.java.getDeclaredMethod("getOnAudioFocusChangeListener")
            .apply { isAccessible = true }
            .invoke(focus.audioFocusRequest) as AudioManager.OnAudioFocusChangeListener
    }

    private fun audio() = shadowOf(AudioManagerCompat.getAudioManager(context))

    private fun answer(request: DataSpec): DataSpec {
        val host = request.uri.host.orEmpty()
        asked += host
        if (blocked.any(host::endsWith)) throw IOException("$host is blocked")
        return request
    }

    private fun waitUntil(condition: () -> Boolean) {
        val deadline = System.nanoTime() + TIMEOUT_NANOS
        while (!condition()) {
            check(System.nanoTime() < deadline) { "stuck at ${sampler.sample.value}" }
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(10))
            Thread.sleep(1)
        }
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private companion object {
        const val TIMEOUT_NANOS = 30_000_000_000
        const val RATE = 8_000
        const val SOUND = RATE * 2 * 20

        val SilentWav: ByteArray = ByteBuffer.allocate(44 + SOUND).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()).putInt(36 + SOUND).put("WAVEfmt ".toByteArray())
            putInt(16).putShort(1).putShort(1).putInt(RATE).putInt(RATE * 2).putShort(2).putShort(16)
            put("data".toByteArray()).putInt(SOUND)
        }.array()
    }
}
