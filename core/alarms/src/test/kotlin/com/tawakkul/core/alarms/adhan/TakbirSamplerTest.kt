package com.tawakkul.core.alarms.adhan

import android.content.Context
import android.os.Looper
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
class TakbirSamplerTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val scope = CoroutineScope(Dispatchers.Main.immediate)
    private val recitations = FakeRecitationPlayer()
    private val network = FakeNetworkMonitor()
    private val gate = MobileDataGate(network, HeadphoneMonitor(context), FakeListeningSettingsRepository(), scope)
    private val sampler =
        TakbirSampler(context, AdhanFiles(context), FakeAlertSettingsRepository(), recitations, gate, scope)

    @Test
    fun pausesTheRecitationAndGivesItBack() {
        recitations.play(VerseKey(2, 255))

        sampler.play(AdhanRecording.Alafasy)
        idle()
        assertEquals(AdhanRecording.Alafasy, sampler.playing.value)
        assertEquals(PlaybackStatus.Paused, recitations.playback.value?.status)

        sampler.stop()
        idle()
        assertNull(sampler.playing.value)
        assertEquals(PlaybackStatus.Playing, recitations.playback.value?.status)
    }

    @Test
    fun asksOnMobileDataUnlessTheVoiceIsSaved() = runBlocking {
        network.connection.value = Connection.MobileData
        sampler.play(AdhanRecording.Alafasy)
        idle()
        assertTrue(gate.asking.first())
        assertNull(sampler.playing.value)

        AdhanFiles(context).file(AdhanRecording.AlafasyFajr).run {
            parentFile?.mkdirs()
            writeText("adhan")
        }
        sampler.play(AdhanRecording.AlafasyFajr)
        idle()
        assertEquals(AdhanRecording.AlafasyFajr, sampler.playing.value)
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()
}
