package com.tawakkul.core.audio.download

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WorkDownloadSchedulerTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val scheduler = WorkDownloadScheduler(context)

    @Before
    fun startWorkManager() = WorkManagerTestInitHelper.initializeTestWorkManager(context)

    @Test
    fun waitsForWifiUnlessToldOtherwise() {
        scheduler.schedule(needsWifi = true)
        assertEquals(NetworkType.UNMETERED, waiting().constraints.requiredNetworkType)

        scheduler.schedule(needsWifi = false)
        assertEquals(NetworkType.CONNECTED, waiting().constraints.requiredNetworkType)
    }

    private fun waiting(): WorkInfo = WorkManager.getInstance(context)
        .getWorkInfosForUniqueWork(WorkDownloadScheduler.NAME).get()
        .single { it.state == WorkInfo.State.ENQUEUED }
}
