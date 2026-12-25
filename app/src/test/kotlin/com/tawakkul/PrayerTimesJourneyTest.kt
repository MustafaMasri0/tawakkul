package com.tawakkul

import android.Manifest
import android.app.Application
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import android.os.SystemClock
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-port-mdpi")
class PrayerTimesJourneyTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun choosingACityBringsTheTimesToThePageAndThePill() {
        tap(setPrayerTimes)
        tap(hasText("Choose city"))
        awaitNode(hasSetTextAction())
        compose.onNode(hasSetTextAction()).performTextInput("riyad")
        tap(hasText("Riyadh"))

        awaitNode(hasContentDescription("Riyadh. Change city"))
        prayers.forEach { assertTrue(it, isShown(hasContentDescription("$it, ", substring = true))) }
        assertTrue(isShown(hasContentDescription(", iqama ", substring = true)))

        compose.onNode(hasText("Continue reading")).performScrollTo()
        tap(hasText("Continue reading"))
        awaitNode(contents)
        awaitNode(pillWithAPrayer)
        assertFalse(isShown(setPrayerTimes))
    }

    @Test
    fun locationFindsTheCityAndFollowsTheTraveller() {
        allowLocation()
        tap(setPrayerTimes)
        tap(hasText("Use my location"))
        awaitNode(hasText("Finding your city…"))
        phoneIsAt(31.95, 35.91)
        awaitNode(hasContentDescription(". Change city", substring = true))
        assertFalse(isShown(inDoha))

        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        phoneIsAt(25.29, 51.53)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        awaitNode(inDoha)
    }

    @Test
    fun leavingWithoutACityKeepsTheCard() {
        tap(setPrayerTimes)
        tap(hasText("Choose city"))
        awaitNode(hasSetTextAction())
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        awaitNode(hasText("Prayer times need your city"))
        assertTrue(isShown(hasText("Continue reading")))
    }

    @Test
    fun aCityPickedWhileLocationIsSearchingStays() {
        allowLocation()
        tap(setPrayerTimes)
        tap(hasText("Use my location"))
        awaitNode(hasText("Finding your city…"))
        tap(hasText("Choose city"))
        awaitNode(hasSetTextAction())
        compose.onNode(hasSetTextAction()).performTextInput("riyad")
        tap(hasText("Riyadh"))
        val inRiyadh = hasContentDescription("Riyadh. Change city")
        awaitNode(inRiyadh)

        phoneIsAt(25.29, 51.53)
        val replaced = runCatching { awaitNode(inDoha) }.isSuccess

        assertFalse("Doha replaced the chosen Riyadh", replaced)
        assertTrue(isShown(inRiyadh))
    }

    private fun allowLocation() {
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)
        shadowOf(app.getSystemService(LocationManager::class.java)).run {
            setLocationEnabled(true)
            setProviderEnabled(LocationManager.FUSED_PROVIDER, true)
        }
    }

    private fun phoneIsAt(latitude: Double, longitude: Double) {
        val location = Location(LocationManager.FUSED_PROVIDER).apply {
            this.latitude = latitude
            this.longitude = longitude
            elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
        }
        shadowOf(app.getSystemService(LocationManager::class.java)).simulateLocation(location)
    }

    private fun tap(target: SemanticsMatcher) {
        awaitNode(target)
        compose.onNode(target).performClick()
    }

    private fun awaitNode(matcher: SemanticsMatcher) {
        compose.waitUntil(TIMEOUT) {
            shadowOf(Looper.getMainLooper()).idle()
            isShown(matcher)
        }
        compose.waitForIdle()
    }

    private fun isShown(matcher: SemanticsMatcher) = compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()

    private companion object {
        const val TIMEOUT = 30_000L

        val prayers = listOf("Fajr", "Asr", "Maghrib", "Isha")
        val inDoha = hasContentDescription("Doha. Change city")
        val setPrayerTimes = hasText("Set prayer times")
        val contents = hasContentDescription("Al-Fatihah, page 1", substring = true)
        val pillWithAPrayer = (listOf("Dhuhr", "Jumu'ah") + prayers)
            .map { hasText("$it · ", substring = true) or hasText("$it in ", substring = true) }
            .reduce(SemanticsMatcher::or)
    }
}
