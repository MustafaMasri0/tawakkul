package com.tawakkul

import android.Manifest
import android.app.Application
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import android.os.SystemClock
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ApplicationProvider
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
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
        awaitNode(pillForThisMoment)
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
    fun theMosquesIqamaAndAnAdjustedAdhanReachThePage() {
        chooseRiyadh()
        val asr = spokenTimes("Asr")

        tap(hasContentDescription("Settings"))
        scrollTo(hasText("Umm al-Qura, Makkah", substring = true))
        tap(hasText("Location and calculation"))
        scrollTo(hasContentDescription("Asr one minute later"))
        repeat(3) { tap(hasContentDescription("Asr one minute later")) }
        awaitNode(hasText("+3\u00A0min"))
        goBack()

        scrollTo(hasText("Iqama times"))
        tap(hasText("Iqama times"))
        tap(hasText("Asr") and isToggleable())
        repeat(2) { tap(hasContentDescription("Asr iqama one minute earlier")) }
        awaitNode(hasText("18\u00A0min after adhan · my mosque", substring = true))
        goBack()
        awaitNode(hasText("My mosque's times"))
        goBack()

        awaitNode(inRiyadh)
        awaitTimes("Asr") { it == SpokenTimes(asr.adhan.plusMinutes(3), iqama = asr.adhan.plusMinutes(3 + 18)) }
    }

    @Test
    fun anotherMethodChangesTheTimesAndAutomaticBringsThemBack() {
        chooseRiyadh()
        val usual = spokenTimes("Isha")

        tap(hasContentDescription("Settings"))
        scrollTo(hasText("Location and calculation"))
        tap(hasText("Location and calculation"))
        tap(hasText("Calculation method"))
        scrollTo(hasText("Muslims of France"))
        tap(hasText("Muslims of France"))
        repeat(3) { goBack() }
        awaitNode(inRiyadh)
        awaitTimes("Isha") { it != usual }

        tap(hasContentDescription("Settings"))
        tap(hasText("Location and calculation"))
        tap(hasText("Calculation method"))
        tap(hasText("Automatic · Umm al-Qura, Makkah"))
        repeat(3) { goBack() }
        awaitNode(inRiyadh)
        awaitTimes("Isha") { it == usual }
    }

    @Test
    fun leavingWithoutACityKeepsTheCard() {
        tap(setPrayerTimes)
        tap(hasText("Choose city"))
        awaitNode(hasSetTextAction())
        goBack()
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
        awaitNode(inRiyadh)

        phoneIsAt(25.29, 51.53)
        val replaced = runCatching { awaitNode(inDoha) }.isSuccess

        assertFalse("Doha replaced the chosen Riyadh", replaced)
        assertTrue(isShown(inRiyadh))
    }

    private fun chooseRiyadh() {
        tap(setPrayerTimes)
        tap(hasText("Choose city"))
        awaitNode(hasSetTextAction())
        compose.onNode(hasSetTextAction()).performTextInput("riyad")
        tap(hasText("Riyadh"))
        awaitNode(inRiyadh)
    }

    private fun spokenTimes(prayer: String): SpokenTimes {
        val row = compose.onNode(hasContentDescription("$prayer, ", substring = true)).fetchSemanticsNode()
        val times = Regex("""\d+:\d\d\s[AP]M""").findAll(row.config[SemanticsProperties.ContentDescription].single())
            .map { LocalTime.parse(it.value.replace(Regex("\\s"), " "), Clock) }
            .toList()
        return SpokenTimes(times.first(), times.last())
    }

    private fun awaitTimes(prayer: String, isRight: (SpokenTimes) -> Boolean) = compose.waitUntil(TIMEOUT) {
        shadowOf(Looper.getMainLooper()).idle()
        isRight(spokenTimes(prayer))
    }

    private data class SpokenTimes(val adhan: LocalTime, val iqama: LocalTime)

    private fun goBack() {
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private fun scrollTo(target: SemanticsMatcher) {
        awaitNode(hasScrollToNodeAction())
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(target)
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
        val Clock: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
        val inRiyadh = hasContentDescription("Riyadh. Change city")
        val inDoha = hasContentDescription("Doha. Change city")
        val setPrayerTimes = hasText("Set prayer times")
        val contents = hasContentDescription("Al-Fatihah, page 1", substring = true)
        val adhkar = listOf("Morning adhkar", "Evening adhkar", "After prayer", "Adhkar before sleep").map {
            hasText(it)
        }
        val pillForThisMoment = (listOf("Dhuhr", "Jumu'ah") + prayers)
            .map { hasText("$it · ", substring = true) or hasText("$it in ", substring = true) }
            .plus(adhkar)
            .reduce(SemanticsMatcher::or)
    }
}
