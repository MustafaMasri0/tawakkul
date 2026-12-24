package com.tawakkul.core.audio

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.model.VerseKey
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class VerseDurationsTest {
    @Test
    fun everyRecitationHasEveryVerse() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        Recitation.entries.forEach { recitation ->
            val surahs = VerseDurations(context, StandardTestDispatcher(testScheduler)).of(recitation)

            assertEquals(VerseKey.SURAHS.last, surahs.size)
            assertEquals(VERSES, surahs.sumOf { it.size })
            assertTrue(surahs.flatten().all { it > SHORTEST_MILLIS })
        }
    }

    private companion object {
        const val VERSES = 6236
        const val SHORTEST_MILLIS = 500L
    }
}
