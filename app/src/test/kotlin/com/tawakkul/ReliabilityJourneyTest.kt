package com.tawakkul

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.os.Looper
import android.provider.Settings
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.tawakkul.core.alarms.CountdownDismissedReceiver
import com.tawakkul.core.alarms.TickReceiver
import com.tawakkul.core.model.AlertProblem
import java.io.File
import java.util.TimeZone
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h1100dp-port-mdpi")
class ReliabilityJourneyTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @get:Rule
    val folder = TemporaryFolder()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val notifications = app.getSystemService(NotificationManager::class.java)
    private val usualZone = TimeZone.getDefault()
    private lateinit var screen: ActivityScenario<MainActivity>

    @Before
    fun openTheAppInRiyadh() {
        TimeZone.setDefault(TimeZone.getTimeZone(RIYADH))
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        app.sendBroadcast(Intent(AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED))
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        shadowOf(notifications).setNotificationsEnabled(true)
        screen = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun closeTheApp() {
        screen.close()
        TimeZone.setDefault(usualZone)
    }

    @Test
    fun blockedNotificationsAreShownUntilTheyAreAllowed() {
        chooseRiyadhAndSayYes()
        awaitNode(hasStateDescription("Alerts on"))

        comeBackAfter { shadowOf(notifications).setNotificationsEnabled(false) }
        awaitNode(hasText("Prayer alerts are off"))
        assertTrue(!isShown(hasStateDescription("Alerts on")))
        tap(hasText("Open settings"))
        assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, openedPage())

        tap(hasContentDescription("Settings"))
        scrollTo(hasText("Some alerts may not arrive"))
        tap(hasText("Notification health check"))
        tap(hasContentDescription("Allow: Notifications"))
        assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, openedPage())

        comeBackAfter { shadowOf(notifications).setNotificationsEnabled(true) }
        waitUntil { !isShown(hasContentDescription("Allow: Notifications")) }
        repeat(2) { goBack() }
        awaitNode(hasStateDescription("Alerts on"))
        assertTrue(!isShown(hasText("Prayer alerts are off")))
    }

    @Test
    fun withEveryAlertOffTheHealthCheckSaysSoAndLeadsToThePrayers() {
        chooseRiyadhAndSay("No thanks")
        tap(hasContentDescription("Settings"))
        scrollTo(hasText("No alerts are on"))
        tap(hasText("Notification health check"))

        tap(hasContentDescription("Choose: Prayers with alerts"))
        awaitNode(hasContentDescription("Fajr", substring = true) and hasStateDescription("Alerts off"))
    }

    @Test
    fun aProblemPutAsideStaysInTheHealthCheck() {
        chooseRiyadhAndSayYes()
        comeBackAfter { shadowOf(notifications).setNotificationsEnabled(false) }
        tap(hasText("Not now"))
        waitUntil { !isShown(hasText("Prayer alerts are off")) }

        tap(hasContentDescription("Settings"))
        scrollTo(hasText("Some alerts may not arrive"))
        tap(hasText("Notification health check"))
        awaitNode(hasContentDescription("Allow: Notifications"))
    }

    @Test
    fun aProblemPutAsideIsNotTakenToAnotherPhone() {
        chooseRiyadhAndSayYes()
        comeBackAfter { shadowOf(notifications).setNotificationsEnabled(false) }
        tap(hasText("Not now"))
        waitUntil { !isShown(hasText("Prayer alerts are off")) }

        waitUntil { app.filesDir.walk().any { it.holdsSetting(AlertProblem.Notifications.name) } }
        BackupRules.sections.forEach { (file, sections) ->
            sections.forEach { section ->
                val carried = BackupRules.filesSent(app.filesDir, file, section)
                    .filter { it.holdsSetting(AlertProblem.Notifications.name) }
                assertEquals(section, emptyList<String>(), carried.map(File::getName))
            }
        }
    }

    @Test
    fun silentModeAsksForPermissionAndIsSetForTheNextPrayer() {
        chooseRiyadhAndSayYes()
        tap(hasContentDescription("Settings"))
        scrollTo(hasText("Automatic silent mode"))
        tap(hasText("Automatic silent mode"))
        tap(hasText("Automatic silent mode") and isToggleable())
        assertEquals(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS, openedPage())
        awaitNode(hasText("Your phone needs your permission"))

        comeBackAfter {
            shadowOf(notifications).setNotificationPolicyAccessGranted(true)
            app.sendBroadcast(Intent(NotificationManager.ACTION_NOTIFICATION_POLICY_ACCESS_GRANTED_CHANGED))
        }
        waitUntil { !isShown(hasText("Your phone needs your permission")) }
        tap(hasContentDescription("Silent for longer"))
        awaitNode(hasText("25\u00A0min"))
        waitUntil { silences().isNotEmpty() }
        assertTrue("It never starts in the middle of a prayer", notifications.automaticZenRules.isEmpty())
        goBack()
        awaitNode(hasText("Automatic silent mode") and hasText("25\u00A0min"))

        tap(hasText("Automatic silent mode"))
        tap(hasText("Automatic silent mode") and isToggleable())
        waitUntil { silences().isEmpty() }
    }

    @Test
    fun theCountdownStaysAwayOnceSwipedAndLeadsToTheReader() {
        chooseRiyadhAndSayYes()
        tap(hasContentDescription("Settings"))
        scrollTo(countdownSwitch)
        tap(countdownSwitch)
        waitUntil { notifications.activeNotifications.isNotEmpty() }
        val shown = notifications.activeNotifications.single().notification

        notifications.cancelAll()
        CountdownDismissedReceiver().onReceive(app, shadowOf(shown.deleteIntent).savedIntent)
        assertStaysAway()
        waitUntil { minuteTicks().isNotEmpty() }
        TickReceiver().onReceive(app, minuteTicks().first())
        assertStaysAway()

        tap(countdownSwitch and isOn())
        tap(countdownSwitch and isOff())
        waitUntil { notifications.activeNotifications.isNotEmpty() }
        screen.onActivity {
            InstrumentationRegistry.getInstrumentation()
                .callActivityOnNewIntent(it, shadowOf(shown.contentIntent).savedIntent)
        }
        awaitNode(hasContentDescription("Al-Fatihah, page 1", substring = true))
    }

    @Test
    fun theCountdownAppearsOnceNotificationsAreAllowed() {
        withoutExactAlarms()
        shadowOf(notifications).setNotificationsEnabled(false)
        chooseRiyadhAndSay("No thanks")
        tap(hasContentDescription("Settings"))
        scrollTo(countdownSwitch)
        tap(countdownSwitch)
        awaitNode(countdownSwitch and isOn())
        assertStaysAway()

        comeBackAfter { shadowOf(notifications).setNotificationsEnabled(true) }

        waitUntil { notifications.activeNotifications.isNotEmpty() }
    }

    @Test
    fun mutingOnlyRemindersKeepsTheAdhanBells() {
        chooseRiyadhAndSayYes()
        tap(hasStateDescription("Alerts on") and hasContentDescription("Fajr", substring = true))
        tap(hasText("Iqama reminder"))
        goBack()
        comeBackAfter {
            notifications.createNotificationChannel(
                NotificationChannel("Reminders", "Prayer reminders", NotificationManager.IMPORTANCE_NONE),
            )
        }

        awaitNode(hasText("Some prayer alerts are off"))
        assertTrue(isShown(hasStateDescription("Alerts on") and hasContentDescription("Fajr", substring = true)))
    }

    @Test
    fun silentModeWarnsThatItMayComeLate() {
        withoutExactAlarms()
        shadowOf(notifications).setNotificationPolicyAccessGranted(true)
        chooseRiyadhAndSay("No thanks")
        tap(hasContentDescription("Settings"))
        scrollTo(hasText("Automatic silent mode"))
        tap(hasText("Automatic silent mode"))
        tap(hasText("Automatic silent mode") and isToggleable())

        awaitNode(hasText("Silent mode may start late"))
        tap(hasText("Allow"))
        assertEquals(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, openedPage())
    }

    private fun withoutExactAlarms() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        app.sendBroadcast(Intent(AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED))
    }

    private fun chooseRiyadhAndSayYes() = chooseRiyadhAndSay("Yes")

    private fun chooseRiyadhAndSay(answer: String) {
        tap(hasText("Set prayer times"))
        tap(hasText("Choose city"))
        awaitNode(hasSetTextAction())
        compose.onNode(hasSetTextAction()).performTextInput("riyad")
        tap(hasText("Riyadh"))
        awaitNode(hasText("Hear the adhan at prayer times?"))
        tap(hasText(answer))
        waitUntil { !isShown(hasText("Hear the adhan at prayer times?")) }
    }

    private fun comeBackAfter(change: () -> Unit) {
        screen.moveToState(Lifecycle.State.STARTED)
        change()
        screen.moveToState(Lifecycle.State.RESUMED)
    }

    private fun assertStaysAway() {
        val cameBack = runCatching {
            compose.waitUntil(A_MOMENT) {
                shadowOf(Looper.getMainLooper()).idle()
                notifications.activeNotifications.isNotEmpty()
            }
        }
        assertTrue("The countdown came back", cameBack.isFailure)
    }

    private fun File.holdsSetting(value: String): Boolean {
        if (extension != PREFERENCES) return false
        val copy = copyTo(File(folder.newFolder(), name))
        val scope = CoroutineScope(Dispatchers.IO + Job())
        return try {
            runBlocking {
                PreferenceDataStoreFactory.create(scope = scope) { copy }.data.first().asMap().values
                    .any { it == value || (it as? Set<*>)?.contains(value) == true }
            }
        } finally {
            scope.cancel()
        }
    }

    private fun openedPage() = shadowOf(app).nextStartedActivity?.action

    private fun silences() = alarms("com.tawakkul.silence.change")

    private fun minuteTicks() = alarms("com.tawakkul.tick")

    @Suppress("DEPRECATION")
    private fun alarms(action: String): List<Intent> =
        shadowOf(app.getSystemService(AlarmManager::class.java)).scheduledAlarms
            .mapNotNull { alarm -> alarm.operation?.let { shadowOf(it).savedIntent } }
            .filter { it.action == action }

    private fun goBack() {
        screen.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private fun scrollTo(target: SemanticsMatcher) {
        awaitNode(hasScrollToNodeAction())
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(target)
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

    private companion object {
        const val TIMEOUT = 30_000L
        const val A_MOMENT = 1_000L
        const val RIYADH = "Asia/Riyadh"
        const val PREFERENCES = "preferences_pb"
        val countdownSwitch = hasText("Next prayer in notifications")
    }
}
