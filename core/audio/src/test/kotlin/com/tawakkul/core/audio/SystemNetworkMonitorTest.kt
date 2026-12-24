package com.tawakkul.core.audio

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.core.content.getSystemService
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SystemNetworkMonitorTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun meteredMobileDataAsks() = runTest {
        connect(NetworkCapabilities.TRANSPORT_CELLULAR, metered = true)

        assertEquals(Connection.MobileData, SystemNetworkMonitor(context).connection.first())
    }

    @Test
    fun unmeteredMobileDataCountsAsWifi() = runTest {
        connect(NetworkCapabilities.TRANSPORT_CELLULAR, metered = false)

        assertEquals(Connection.Unlimited, SystemNetworkMonitor(context).connection.first())
    }

    @Test
    fun meteredWifiIsStillWifi() = runTest {
        connect(NetworkCapabilities.TRANSPORT_WIFI, metered = true)

        assertEquals(Connection.Unlimited, SystemNetworkMonitor(context).connection.first())
    }

    private fun connect(transport: Int, metered: Boolean) {
        val connectivity = checkNotNull(context.getSystemService<ConnectivityManager>())
        val capabilities = ShadowNetworkCapabilities.newInstance()
        shadowOf(capabilities).addTransportType(transport)
        if (!metered) shadowOf(capabilities).addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        shadowOf(connectivity).setNetworkCapabilities(connectivity.activeNetwork, capabilities)
    }
}
