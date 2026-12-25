package com.tawakkul.core.audio.sample

import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.audio.Connection
import com.tawakkul.core.audio.HeadphoneMonitor
import com.tawakkul.core.audio.MobileDataGate
import com.tawakkul.core.audio.PlaybackStatus
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.audio.download.FakeAudioHost
import com.tawakkul.core.model.VerseKey
import com.tawakkul.core.testing.FakeListeningSettingsRepository
import com.tawakkul.core.testing.FakeNetworkMonitor
import com.tawakkul.core.testing.FakeRecitationDownloads
import com.tawakkul.core.testing.FakeRecitationPlayer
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FatihahSamplerTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val scope = CoroutineScope(Dispatchers.Main.immediate)
    private val recitations = FakeRecitationPlayer()
    private val network = FakeNetworkMonitor()
    private val gate = MobileDataGate(network, HeadphoneMonitor(context), FakeListeningSettingsRepository(), scope)
    private val sampler =
        FatihahSampler(context, FakeAudioHost(), recitations, FakeRecitationDownloads(), gate, scope)

    @Test
    fun pausesTheRecitationAndGivesItBack() {
        recitations.play(VerseKey(2, 255))

        sampler.play(Recitation.Husary)
        idle()
        assertEquals(Recitation.Husary, sampler.playing.value)
        assertEquals(PlaybackStatus.Paused, recitations.playback.value?.status)

        sampler.play(Recitation.Minshawi)
        idle()
        assertEquals(Recitation.Minshawi, sampler.playing.value)

        sampler.stop()
        idle()
        assertNull(sampler.playing.value)
        assertEquals(PlaybackStatus.Playing, recitations.playback.value?.status)
    }

    @Test
    fun leavesAPausedRecitationPaused() {
        recitations.play(VerseKey(2, 255))
        recitations.pause()

        sampler.play(Recitation.Husary)
        idle()
        sampler.stop()
        idle()

        assertEquals(PlaybackStatus.Paused, recitations.playback.value?.status)
    }

    @Test
    fun asksOnMobileData() = runBlocking {
        network.connection.value = Connection.MobileData

        sampler.play(Recitation.Husary)
        idle()

        assertTrue(gate.asking.first())
        assertNull(sampler.playing.value)
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()
}
