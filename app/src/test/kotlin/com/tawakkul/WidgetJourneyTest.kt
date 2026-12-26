package com.tawakkul

import android.app.AlarmManager
import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.core.view.children
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.tawakkul.widgets.NextPrayerWidget
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-port-mdpi")
class WidgetJourneyTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val widgets = AppWidgetManager.getInstance(app)
    private lateinit var screen: ActivityScenario<MainActivity>

    @Before
    fun openTheApp() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        app.sendBroadcast(Intent(AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED))
        screen = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun closeTheApp() = screen.close()

    @Test
    fun theWidgetLeadsToTheCityAndThenShowsTheNextPrayer() {
        awaitNode(contents)
        placeTheWidget()
        waitUntil { "Set your city" in texts() }

        tapTheWidget()
        awaitNode(hasText("Prayer times need your city"))
        chooseRiyadh()

        waitUntil { texts().firstOrNull() in prayers }
        assertTrue(texts().last(), texts().last().startsWith("in"))
    }

    @Test
    fun theMinuteRefreshLastsAsLongAsTheWidget() {
        awaitNode(contents)
        placeTheWidget()
        waitUntil { "Set your city" in texts() }
        tapTheWidget()
        chooseRiyadh()
        waitUntil { minuteAlarms() == 1 }

        tellTheWidget(AppWidgetManager.ACTION_APPWIDGET_DELETED) {
            shadowOf(widgets).bindAppWidgetId(ID, ComponentName(app, MainActivity::class.java))
        }

        waitUntil { minuteAlarms() == 0 }
    }

    @Test
    fun aNewAppLanguageReachesTheWidgetWithoutExactAlarms() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        app.sendBroadcast(Intent(AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED))
        awaitNode(contents)
        placeTheWidget()
        waitUntil { "Set your city" in texts() }
        letTheWidgetSettle()

        RuntimeEnvironment.setQualifiers("+ar")
        app.onConfigurationChanged(app.resources.configuration)

        waitUntil { "تحديد المدينة" in texts() }
    }

    private fun chooseRiyadh() {
        tap(hasText("Choose city"))
        awaitNode(hasSetTextAction())
        compose.onNode(hasSetTextAction()).performTextInput("riyad")
        tap(hasText("Riyadh"))
        awaitNode(hasContentDescription("Riyadh. Change city"))
    }

    private fun placeTheWidget() = tellTheWidget(AppWidgetManager.ACTION_APPWIDGET_UPDATE) {
        shadowOf(widgets).bindAppWidgetId(ID, ComponentName(app, NextPrayerWidget::class.java))
    }

    private fun tellTheWidget(action: String, change: () -> Unit) {
        change()
        val told = Intent(app, NextPrayerWidget::class.java).setAction(action)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(ID))
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, ID)
        app.sendBroadcast(told)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun letTheWidgetSettle() = repeat(SETTLE_STEPS) {
        Thread.sleep(SETTLE_STEP_MS)
        compose.waitForIdle()
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun tapTheWidget() {
        views().first { it.hasOnClickListeners() }.performClick()
        val opened = shadowOf(app).nextStartedActivity
        assertEquals(MainActivity::class.java.name, opened.component?.className)
        screen.onActivity { InstrumentationRegistry.getInstrumentation().callActivityOnNewIntent(it, opened) }
    }

    @Suppress("DEPRECATION")
    private fun minuteAlarms(): Int = shadowOf(app.getSystemService(AlarmManager::class.java)).scheduledAlarms
        .count { alarm -> alarm.operation?.let { shadowOf(it).savedIntent.action } == "com.tawakkul.tick" }

    private fun texts(): List<String> = views().filterIsInstance<TextView>()
        .map { it.text.toString() }
        .filter { it.isNotBlank() }

    private fun views(): List<View> = shadowOf(widgets).getViewFor(ID)?.withChildren().orEmpty()

    private fun View.withChildren(): List<View> =
        listOf(this) + ((this as? ViewGroup)?.children?.flatMap { it.withChildren() }?.toList().orEmpty())

    private fun tap(target: SemanticsMatcher) {
        awaitNode(target)
        compose.onNode(target).performClick()
    }

    private fun awaitNode(matcher: SemanticsMatcher) {
        waitUntil { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
    }

    private fun waitUntil(isTrue: () -> Boolean) = compose.waitUntil(TIMEOUT) {
        shadowOf(Looper.getMainLooper()).idle()
        isTrue()
    }

    private companion object {
        const val ID = 1
        const val TIMEOUT = 30_000L
        const val SETTLE_STEPS = 30
        const val SETTLE_STEP_MS = 100L

        val prayers = listOf("Fajr", "Dhuhr", "Jumu'ah", "Asr", "Maghrib", "Isha")
        val contents = hasContentDescription("Al-Fatihah, page 1", substring = true)
    }
}
