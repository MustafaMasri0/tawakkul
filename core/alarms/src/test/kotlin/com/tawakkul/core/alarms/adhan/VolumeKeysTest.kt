package com.tawakkul.core.alarms.adhan

import android.content.Context
import android.media.AudioManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class VolumeKeysTest {
    @Test
    fun eitherKeyStopsTheAdhanAndLettingGoDoesNothing() {
        var pressed = 0
        val keys = VolumeKeys(ApplicationProvider.getApplicationContext<Context>()) { pressed++ }

        keys.provider.onAdjustVolume(AudioManager.ADJUST_SAME)
        assertEquals(0, pressed)

        keys.provider.onAdjustVolume(AudioManager.ADJUST_LOWER)
        keys.provider.onAdjustVolume(AudioManager.ADJUST_RAISE)
        assertEquals(2, pressed)
        keys.release()
    }
}
