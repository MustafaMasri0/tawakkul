package com.tawakkul.core.audio.download

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.audio.Recitation
import com.tawakkul.core.model.VerseKey
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ShippedRecitationSizesTest {
    @Test
    fun everyRecitationHasEverySurah() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sizes = ShippedRecitationSizes(context, StandardTestDispatcher(testScheduler))
        Recitation.entries.forEach { recitation ->
            assertEquals(VerseKey.SURAHS.last, sizes.of(recitation).size)
            assertTrue(sizes.of(recitation).all { it > 0 })
        }
    }
}
