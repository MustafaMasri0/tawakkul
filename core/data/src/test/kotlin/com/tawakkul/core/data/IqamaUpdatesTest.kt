package com.tawakkul.core.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.NetworkType
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class IqamaUpdatesTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun checksOnceAWeekWhenOnlineHoweverOftenTheAppOpens() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)

        repeat(2) { IqamaUpdates(context).keepFresh() }

        val check = WorkManager.getInstance(context).getWorkInfosForUniqueWork(IqamaUpdates.NAME).get().single()
        assertEquals(NetworkType.CONNECTED, check.constraints.requiredNetworkType)
        assertEquals(TimeUnit.DAYS.toMillis(7), check.periodicityInfo?.repeatIntervalMillis)
    }
}
