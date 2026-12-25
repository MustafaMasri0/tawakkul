package com.tawakkul.core.data

import android.Manifest
import android.app.Application
import android.location.Location
import android.location.LocationManager
import android.os.SystemClock
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.prayertimes.Coordinates
import java.time.Duration
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NetworkLocatorTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val manager = app.getSystemService(LocationManager::class.java)

    @Before
    fun allowApproximateLocation() {
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)
        shadowOf(manager).setLocationEnabled(true)
    }

    @Test
    fun yesterdaysLocationIsNotUsed() = runTest {
        lastSeenInAmman(Duration.ofDays(1))

        assertNull(NetworkLocator(app).locate())
    }

    @Test
    fun aLocationFromMinutesAgoIsUsed() = runTest {
        lastSeenInAmman(Duration.ofMinutes(10))

        assertEquals(Coordinates(31.95, 35.91), NetworkLocator(app).locate())
    }

    @Suppress("DEPRECATION")
    private fun lastSeenInAmman(ago: Duration) {
        SystemClock.setCurrentTimeMillis(Duration.ofDays(3).toMillis())
        shadowOf(manager).setProviderEnabled(LocationManager.NETWORK_PROVIDER, false)
        shadowOf(manager).setLastKnownLocation(
            LocationManager.NETWORK_PROVIDER,
            Location(LocationManager.NETWORK_PROVIDER).apply {
                latitude = 31.95
                longitude = 35.91
                elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos() - ago.toNanos()
            },
        )
    }
}
