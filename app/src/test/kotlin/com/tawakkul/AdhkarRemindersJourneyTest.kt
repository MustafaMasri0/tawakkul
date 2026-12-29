package com.tawakkul

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import android.os.Looper
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.tawakkul.core.alarms.AlarmReceiver
import com.tawakkul.core.model.AdhkarReminder
import com.tawakkul.core.model.AdhkarSettings
import com.tawakkul.core.model.Prayer
import com.tawakkul.core.prayertimes.City
import com.tawakkul.core.prayertimes.Coordinates
import com.tawakkul.core.prayertimes.IqamaTimes
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.prayertimes.PrayerSettings
import com.tawakkul.core.prayertimes.Timetable
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.util.TimeZone
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowAlarmManager

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-port-xhdpi")
class AdhkarRemindersJourneyTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val notifications = app.getSystemService(NotificationManager::class.java)
    private val usualZone = TimeZone.getDefault()
    private val here = cityWhereAsrHasJustStood()
    private lateinit var screen: ActivityScenario<MainActivity>

    @Before
    fun openTheAppAfterAsr() {
        TimeZone.setDefault(TimeZone.getTimeZone(here.zone))
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        screen = ActivityScenario.launch(MainActivity::class.java)
        screen.onActivity { runBlocking { it.places.choose(here) } }
    }

    @After
    fun closeTheApp() {
        screen.close()
        TimeZone.setDefault(usualZone)
    }

    @Test
    fun thePillLeadsFromAfterAsrToAFinishedEveningAndTheQuestion() {
        shadowOf(notifications).setNotificationsEnabled(false)
        awaitNode(afterPrayerPill)
        capture("pill")
        tap(afterPrayerPill)
        markAsDone()
        capture("continue")
        tap(hasText("Continue to evening adhkar"))
        awaitNode(hasText("Evening adhkar"))
        markAsDone()

        awaitNode(hasText("Remind you after Fajr and after Asr?"))
        capture("question")
        tap(hasText("Remind me"))
        waitUntil { settings().remindersChosen }
        assertEquals(AdhkarReminder.AroundTheDay, settings().remindersOn(notificationsAllowed = false))

        tap(hasText("Done"))
        awaitNode(contents)
        waitUntil { !isShown(afterPrayerPill) && !isShown(eveningPill) }
    }

    @Test
    fun aReminderBringsBackAnOfferThatWasPutAside() {
        putAside(afterPrayerPill)
        putAside(eveningPill)
        tap(hasContentDescription("Open the Tawakkul page"))
        awaitNode(hasText("Explore"))

        receive(eveningReminder())
        waitUntil { notifications.activeNotifications.isNotEmpty() }
        val shown = notifications.activeNotifications.single().notification
        assertEquals("Evening adhkar", shown.extras.getCharSequence(Notification.EXTRA_TITLE).toString())

        open(shadowOf(shown.contentIntent).savedIntent)

        awaitNode(contents)
        awaitNode(afterPrayerPill)
    }

    @Test
    fun aFinishedEveningIsNotRemindedOf() {
        putAside(afterPrayerPill)
        tap(eveningPill)
        markAsDone()
        tap(hasText("Done"))
        awaitNode(contents)

        receive(eveningReminder())

        val came = runCatching {
            compose.waitUntil(LONG_ENOUGH) {
                shadowOf(Looper.getMainLooper()).idle()
                notifications.activeNotifications.isNotEmpty()
            }
        }
        assertTrue("A reminder came for a finished set", came.isFailure)
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-hdpi")
    fun onATabletThePillOpensTheSetBesideTheReader() {
        tap(afterPrayerPill)

        awaitNode(hasContentDescription("More options"))
        assertTrue(isShown(contents))
        capture("tablet")
    }

    private fun cityWhereAsrHasJustStood(): City {
        val stood = Instant.now() - Duration.ofMinutes(3)
        return (-FARTHEST..FARTHEST).firstNotNullOf { step ->
            val longitude = step / 4.0
            val zone = ZoneOffset.ofHours(Math.round(longitude / DEGREES_AN_HOUR).toInt())
            val city = City("Here", "هنا", "XX", "", zone, Coordinates(20.0, longitude))
            val times = Timetable(Place(city, city.coordinates, true), PrayerSettings(), IqamaTimes.None)
            val stands = times.standsAt(times.day(stood.atZone(zone).toLocalDate()), Prayer.Asr)
            city.takeIf { Duration.between(stands, stood).abs() < Duration.ofMinutes(1) }
        }
    }

    private fun markAsDone() {
        tap(hasContentDescription("More options"))
        tap(hasText("Mark as done"))
        awaitNode(hasText("You have finished this set"))
    }

    private fun putAside(pill: SemanticsMatcher) {
        awaitNode(pill)
        compose.onNode(pill).performTouchInput { longClick(center) }
        tap(hasText("Not now"))
        waitUntil { !isShown(pill) }
    }

    private fun settings(): AdhkarSettings {
        lateinit var settings: AdhkarSettings
        screen.onActivity { settings = runBlocking { it.adhkarSettings.settings.first() } }
        return settings
    }

    private fun receive(alarm: Intent) = AlarmReceiver().onReceive(app, alarm)

    private fun eveningReminder(): Intent {
        waitUntil { alarms("Adhkar.").any { it.getStringExtra("prayer") == "Asr" } }
        return alarms("Adhkar.").first { it.getStringExtra("prayer") == "Asr" }
    }

    @Suppress("DEPRECATION")
    private fun alarms(kind: String): List<Intent> =
        shadowOf(app.getSystemService(AlarmManager::class.java)).scheduledAlarms
            .filterNotNull()
            .sortedBy { it.triggerAtMs }
            .mapNotNull { alarm -> alarm.operation?.let { shadowOf(it).savedIntent } }
            .filter { it.action.orEmpty().startsWith(kind) }

    private fun open(tap: Intent) = screen.onActivity {
        InstrumentationRegistry.getInstrumentation().callActivityOnNewIntent(it, tap)
    }

    private fun tap(target: SemanticsMatcher) {
        awaitNode(target)
        compose.onNode(target).performClick()
    }

    private fun awaitNode(matcher: SemanticsMatcher) {
        waitUntil { isShown(matcher) }
        compose.waitForIdle()
    }

    private fun waitUntil(condition: () -> Boolean) = compose.waitUntil(TIMEOUT) {
        shadowOf(Looper.getMainLooper()).idle()
        condition()
    }

    private fun isShown(matcher: SemanticsMatcher) = compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()

    private fun capture(name: String) = captureScreenRoboImage("build/outputs/roborazzi/adhkar_reminders_$name.png")

    private companion object {
        const val TIMEOUT = 30_000L
        const val LONG_ENOUGH = 3_000L
        const val FARTHEST = 720
        const val DEGREES_AN_HOUR = 15

        val afterPrayerPill = hasClickAction() and hasText("After prayer")
        val eveningPill = hasClickAction() and hasText("Evening adhkar")
        val contents = hasContentDescription("Al-Fatihah, page", substring = true)
    }
}
