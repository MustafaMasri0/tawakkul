package com.tawakkul.core.alarms.adhan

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
class AdhanDownloadSchedulerTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val scheduler = WorkAdhanDownloadScheduler(context)

    @Before
    fun startWorkManager() = WorkManagerTestInitHelper.initializeTestWorkManager(context)

    @Test
    fun waitsForTheNetworkItIsAllowedToUse() {
        scheduler.schedule(needsWifi = true, restart = true)
        assertEquals(NetworkType.UNMETERED, network())

        scheduler.schedule(needsWifi = false, restart = true)
        assertEquals(NetworkType.CONNECTED, network())
    }

    @Test
    fun aRunningDownloadIsNotStartedOver() {
        scheduler.schedule(needsWifi = true, restart = true)
        val first = work().id

        scheduler.schedule(needsWifi = true, restart = false)

        assertEquals(first, work().id)
    }

    private fun network() = work().constraints.requiredNetworkType

    private fun work(): WorkInfo = WorkManager.getInstance(context)
        .getWorkInfosForUniqueWork("adhan-downloads").get()
        .single { !it.state.isFinished }
}
