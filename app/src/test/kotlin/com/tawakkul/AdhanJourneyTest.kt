package com.tawakkul

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Intent
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.os.Looper
import androidx.annotation.OptIn
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.tawakkul.core.alarms.AlarmReceiver
import com.tawakkul.core.alarms.adhan.AdhanService
import com.tawakkul.core.alarms.notify.EXTRA_OPEN_PRAYER_TIMES
import com.tawakkul.core.audio.RecitationService
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowAlarmManager

@OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h1100dp-port-mdpi")
class AdhanJourneyTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val notifications = app.getSystemService(NotificationManager::class.java)
    private val recitation = Robolectric.buildService(RecitationService::class.java)
    private val usualZone = TimeZone.getDefault()
    private lateinit var screen: ActivityScenario<MainActivity>

    @Before
    fun openTheAppInRiyadh() {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Riyadh"))
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val adhan = File(app.filesDir, "adhan").apply { mkdirs() }
        listOf("alafasy.mp3", "alafasy-fajr.mp3").forEach { File(adhan, it).writeBytes(SilentMinutes) }
        val surah = File(app.filesDir, "recitations/Alafasy_128kbps/001").apply { mkdirs() }
        (1..7).forEach { File(surah, "00$it.mp3").writeBytes(SilentMinutes) }
        recitation.create()
        shadowOf(app).setComponentNameAndServiceForBindService(
            ComponentName(app, RecitationService::class.java),
            recitation.get().onBind(Intent(MediaSessionService.SERVICE_INTERFACE)),
        )
        recitation.playOnTheTestClock()
        screen = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun closeTheApp() {
        screen.close()
        recitation.destroy()
        TimeZone.setDefault(usualZone)
    }

    @Test
    fun yesRingsAtTheNextPrayerAndStopLeadsBackToTheReader() {
        chooseRiyadhAndAnswer("Yes")
        awaitNode(hasContentDescription("Fajr", substring = true) and hasStateDescription("Alerts on"))
        assertEquals(5, adhans().size)

        val service = ring()
        val adhan = checkNotNull(shadowOf(service.get()).lastForegroundNotification)
        assertEquals("Stop", adhan.actions.single().title.toString())

        service.press(adhan.actions.single().actionIntent)
        assertTrue(shadowOf(service.get()).isStoppedBySelf)
        assertTrue(shadowOf(service.get()).isForegroundStopped)

        tap(adhan)
        awaitNode(contents)
        service.destroy()
    }

    @Test
    fun theAdhanPausesTheRecitationUntilItIsResumed() {
        chooseRiyadhAndAnswer("Yes")
        tap(hasText("Continue reading"))
        tap(hasContentDescription("Play"))
        awaitNode(hasContentDescription("Pause"))

        val service = ring()
        awaitNode(hasContentDescription("Play"))
        assertFalse(recitation.player().playWhenReady)
        service.press(checkNotNull(shadowOf(service.get()).lastForegroundNotification).actions.single().actionIntent)
        shadowOf(Looper.getMainLooper()).idle()
        awaitNode(hasContentDescription("Play"))

        tap(hasContentDescription("Play"))
        awaitNode(hasContentDescription("Pause"))
        service.destroy()
    }

    @Test
    fun onSilentThereIsOnlyAQuietNotification() {
        chooseRiyadhAndAnswer("Yes")
        app.getSystemService(AudioManager::class.java).ringerMode = AudioManager.RINGER_MODE_SILENT

        receiveTheNextAlarm()
        waitUntil { notifications.activeNotifications.isNotEmpty() }

        val shown = notifications.activeNotifications.single().notification
        assertEquals(
            NotificationManager.IMPORTANCE_LOW,
            notifications.getNotificationChannel(shown.channelId).importance,
        )
        assertTrue(startedAdhans().isEmpty())
    }

    @Test
    fun noThanksIsNotAskedAgainAndOnePrayerCanStillBeSet() {
        chooseRiyadhAndAnswer("No thanks")
        awaitNode(hasContentDescription("Asr", substring = true) and hasStateDescription("Alerts off"))
        compose.waitUntil(TIMEOUT) { !isShown(question) }
        assertEquals(0, adhans().size)

        tap(hasContentDescription("Asr", substring = true) and hasStateDescription("Alerts off"))
        tap(hasText("Short"))
        awaitNode(hasText("Play on silent"))

        waitUntil { adhans().size == 1 }
        assertEquals("Asr", adhans().single().getStringExtra("prayer"))
    }

    @Test
    fun theUpdateNotificationOpensThePrayerTimes() {
        awaitNode(contents)

        open(Intent().putExtra(EXTRA_OPEN_PRAYER_TIMES, true))

        awaitNode(hasText("Prayer times need your city"))
    }

    @Test
    fun aCallStopsTheAdhanAndLeavesItsNotification() {
        chooseRiyadhAndAnswer("Yes")
        val service = ring()
        val audio = shadowOf(service.get().getSystemService(AudioManager::class.java))
        val focus = checkNotNull(audio.lastAudioFocusRequest).audioFocusRequest
        val listener = AudioFocusRequest::class.java.getDeclaredMethod("getOnAudioFocusChangeListener")
            .apply { isAccessible = true }
            .invoke(focus) as AudioManager.OnAudioFocusChangeListener
        assertFalse(shadowOf(service.get()).isStoppedBySelf)

        listener.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)

        assertTrue(shadowOf(service.get()).isStoppedBySelf)
        assertEquals(focus, audio.lastAbandonedAudioFocusRequest)
        val left = notifications.activeNotifications.single().notification
        assertEquals(
            NotificationManager.IMPORTANCE_LOW,
            notifications.getNotificationChannel(left.channelId).importance,
        )
        service.destroy()
    }

    @Test
    fun duringACallTheAdhanNeverStarts() {
        chooseRiyadhAndAnswer("Yes")
        shadowOf(app.getSystemService(AudioManager::class.java))
            .setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_FAILED)

        val service = ring()

        assertTrue(shadowOf(service.get()).isStoppedBySelf)
        assertEquals(1, notifications.activeNotifications.size)
        service.destroy()
    }

    @Test
    fun theReminderIsGoneOnceTheAdhanIsStopped() {
        chooseRiyadhAndAnswer("Yes")
        waitUntil { adhans().isNotEmpty() }
        val prayer = checkNotNull(adhans().first().getStringExtra("prayer"))
        val row = hasContentDescription(prayer, substring = true)
        val friday = hasContentDescription("Jumu", substring = true)
        tap((if (prayer == "Dhuhr") row or friday else row) and hasStateDescription("Alerts on"))
        tap(hasText("Reminder before"))
        waitUntil { alarms("Reminder.").isNotEmpty() }
        AlarmReceiver().onReceive(app, alarms("Reminder.").first())
        waitUntil { notifications.activeNotifications.isNotEmpty() }

        val service = ring()
        service.press(checkNotNull(shadowOf(service.get()).lastForegroundNotification).actions.single().actionIntent)
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(0, notifications.activeNotifications.size)
        service.destroy()
    }

    private fun ServiceController<RecitationService>.playOnTheTestClock() {
        val player = player()
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
            .build()
    }

    private fun ServiceController<RecitationService>.player(): Player {
        val app = MediaSession.ControllerInfo
            .createTestOnlyControllerInfo(app.packageName, 0, 0, 0, 0, true, Bundle.EMPTY, true)
        return checkNotNull(get().onGetSession(app)).player
    }

    private fun chooseRiyadhAndAnswer(answer: String) {
        tap(hasText("Set prayer times"))
        tap(hasText("Choose city"))
        awaitNode(hasSetTextAction())
        compose.onNode(hasSetTextAction()).performTextInput("riyad")
        tap(hasText("Riyadh"))
        awaitNode(question)
        tap(hasText(answer))
    }

    private fun ring(): ServiceController<AdhanService> {
        receiveTheNextAlarm()
        waitUntil { startedAdhans().isNotEmpty() }
        return Robolectric.buildService(AdhanService::class.java, startedAdhans().single())
            .create()
            .startCommand(0, 1)
            .also { shadowOf(Looper.getMainLooper()).idle() }
    }

    private fun receiveTheNextAlarm() {
        waitUntil { adhans().isNotEmpty() }
        AlarmReceiver().onReceive(app, adhans().first())
    }

    private fun startedAdhans() = shadowOf(app).allStartedServices.filter {
        it.component?.className == AdhanService::class.java.name
    }

    private fun adhans() = alarms("Adhan.")

    @Suppress("DEPRECATION")
    private fun alarms(kind: String): List<Intent> =
        shadowOf(app.getSystemService(AlarmManager::class.java)).scheduledAlarms
            .filterNotNull()
            .sortedBy { it.triggerAtMs }
            .mapNotNull { alarm -> alarm.operation?.let { shadowOf(it).savedIntent } }
            .filter { it.action.orEmpty().startsWith(kind) }

    private fun ServiceController<AdhanService>.press(button: PendingIntent) {
        get().onStartCommand(shadowOf(button).savedIntent, 0, 2)
    }

    private fun tap(notification: Notification) = open(shadowOf(notification.contentIntent).savedIntent)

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

    private fun waitUntil(condition: () -> Boolean) = try {
        compose.waitUntil(TIMEOUT) {
            shadowOf(Looper.getMainLooper()).idle()
            condition()
        }
    } catch (e: androidx.compose.ui.test.ComposeTimeoutException) {
        Diag.dump(compose, runCatching { recitation.player() }.getOrNull(), "adhan waitUntil")
        throw e
    }

    private fun isShown(matcher: SemanticsMatcher) = compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()

    private companion object {
        const val TIMEOUT = 30_000L
        const val RATE = 8_000
        const val SOUND = RATE * 2 * 180

        val question = hasText("Hear the adhan at prayer times?")
        val contents = hasContentDescription("Al-Fatihah, page 1", substring = true)

        val SilentMinutes: ByteArray = ByteBuffer.allocate(44 + SOUND).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()).putInt(36 + SOUND).put("WAVEfmt ".toByteArray())
            putInt(16).putShort(1).putShort(1).putInt(RATE).putInt(RATE * 2).putShort(2).putShort(16)
            put("data".toByteArray()).putInt(SOUND)
        }.array()
    }
}
