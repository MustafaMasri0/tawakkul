package com.tawakkul

import android.Manifest
import android.app.Application
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import android.os.SystemClock
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ApplicationProvider
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowLocationManager

@Implements(LocationManager::class)
class LocationManagerRefusingPreciseProviders : ShadowLocationManager() {
    @Implementation
    override fun getLastKnownLocation(provider: String): Location? {
        if (provider == LocationManager.PASSIVE_PROVIDER || provider == LocationManager.GPS_PROVIDER) {
            throw SecurityException("\"$provider\" location provider requires ACCESS_FINE_LOCATION permission.")
        }
        return super.getLastKnownLocation(provider)
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [29], qualifiers = "w411dp-h891dp-port-mdpi", shadows = [LocationManagerRefusingPreciseProviders::class])
class OldAndroidLocationTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val location get() = shadowOf(app.getSystemService(LocationManager::class.java))

    @Before
    fun allowLocation() {
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)
        location.setLocationEnabled(true)
        location.setProviderEnabled(LocationManager.NETWORK_PROVIDER, true)
    }

    @Test
    fun askingForLocationWithoutAFixDoesNotCrash() {
        location.setProviderEnabled(LocationManager.NETWORK_PROVIDER, false)
        tap(hasText("Set prayer times"))
        tap(hasText("Use my location"))
        awaitNode(hasText("find your location", substring = true))
    }

    @Test
    fun openingTheAppAgainWithoutAFixDoesNotCrash() {
        tap(hasText("Set prayer times"))
        tap(hasText("Use my location"))
        awaitNode(hasText("Finding your city…"))
        location.simulateLocation(
            Location(LocationManager.NETWORK_PROVIDER).apply {
                latitude = 25.29
                longitude = 51.53
                elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
            },
        )
        awaitNode(hasContentDescription("Doha. Change city"))

        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        location.setProviderEnabled(LocationManager.NETWORK_PROVIDER, false)
        SystemClock.setCurrentTimeMillis(SystemClock.uptimeMillis() + 60_000)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        repeat(20) {
            Thread.sleep(100)
            shadowOf(Looper.getMainLooper()).idle()
        }
        awaitNode(hasContentDescription("Doha. Change city"))
    }

    private fun tap(target: SemanticsMatcher) {
        awaitNode(target)
        compose.onNode(target).performClick()
    }

    private fun awaitNode(matcher: SemanticsMatcher) = compose.waitUntil(30_000) {
        shadowOf(Looper.getMainLooper()).idle()
        compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
    }
}
