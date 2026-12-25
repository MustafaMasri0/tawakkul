package com.tawakkul

import android.app.Application
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Looper
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.SensorBuilder
import org.robolectric.shadows.SensorEventBuilder

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-port-mdpi")
class MonthAndQiblaJourneyTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val sensors =
        ApplicationProvider.getApplicationContext<Application>().getSystemService(SensorManager::class.java)

    @Test
    fun theMonthStartsWithTheTimesOnThePageAndLooksAhead() {
        chooseRiyadh()
        val asr = spoken("Asr")

        scrollAndTap(hasText("This month"))
        awaitNode(hasContentDescription(", today", substring = true))
        compose.onNode(hasContentDescription(", today", substring = true)).assertIsSelected()
        assertEquals(asr, spoken("Asr"))

        repeat(3) { tap(hasContentDescription("Next month")) }
        awaitNode(isSelected() and hasContentDescription(" 1 ", substring = true))
        assertNotEquals(asr, spoken("Asr"))

        repeat(3) { tap(hasContentDescription("Previous month")) }
        awaitNode(isSelected() and hasContentDescription(", today", substring = true))
        tap(hasText("Hijri"))
        awaitNode(isSelected() and hasText("Hijri"))
        assertEquals(asr, spoken("Asr"))

        goBack()
        awaitNode(inRiyadh)
    }

    @Test
    fun theCompassLeadsToTheQibla() {
        val magnet = SensorBuilder.newBuilder().setType(Sensor.TYPE_MAGNETIC_FIELD).build()
        val gravity = SensorBuilder.newBuilder().setType(Sensor.TYPE_ACCELEROMETER).build()
        listOf(magnet, gravity).forEach { shadowOf(sensors).addSensor(it) }
        chooseRiyadh()

        scrollAndTap(hasText("Qibla"))
        compose.waitUntil(TIMEOUT) {
            shadowOf(Looper.getMainLooper()).idle()
            shadowOf(sensors).listeners.isNotEmpty()
        }
        send(magnet, floatArrayOf(0f, 30f, -30f))
        send(gravity, floatArrayOf(0f, 0f, 9.8f))
        awaitNode(hasText("Turn 1", substring = true) and hasText("° left", substring = true))

        repeat(40) {
            send(magnet, floatArrayOf(28f, -11f, -30f))
            send(gravity, floatArrayOf(0f, 0f, 9.8f))
        }
        awaitNode(hasText("You're facing the Qibla"))
        awaitNode(hasText("Compass accuracy: good"))

        goBack()
        awaitNode(inRiyadh)
    }

    @Test
    fun aPhoneWithoutACompassGivesTheDegrees() {
        chooseRiyadh()

        scrollAndTap(hasText("Qibla"))

        awaitNode(hasText("244° from north"))
        awaitNode(hasText("Face north, then turn 116° left.", substring = true))
    }

    @Suppress("DEPRECATION")
    private fun send(sensor: Sensor, values: FloatArray) {
        val event = SensorEventBuilder.newBuilder().setSensor(
            sensor,
        ).setValues(values).setAccuracy(SensorManager.SENSOR_STATUS_ACCURACY_HIGH).build()
        shadowOf(sensors).sendSensorEventToListeners(event)
    }

    private fun chooseRiyadh() {
        tap(hasText("Set prayer times"))
        tap(hasText("Choose city"))
        awaitNode(hasSetTextAction())
        compose.onNode(hasSetTextAction()).performTextInput("riyad")
        tap(hasText("Riyadh"))
        awaitNode(inRiyadh)
    }

    private fun spoken(prayer: String): String {
        val row = hasContentDescription("$prayer, ", substring = true)
        awaitNode(row)
        val text = compose.onNode(row).fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()
        return text.replace(", Next", "")
    }

    private fun goBack() {
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private fun scrollAndTap(target: SemanticsMatcher) {
        awaitNode(target)
        compose.onNode(target).performScrollTo().performClick()
    }

    private fun tap(target: SemanticsMatcher) {
        awaitNode(target)
        compose.onNode(target).performClick()
    }

    private fun awaitNode(matcher: SemanticsMatcher) {
        compose.waitUntil(TIMEOUT) {
            shadowOf(Looper.getMainLooper()).idle()
            compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()
    }

    private companion object {
        const val TIMEOUT = 30_000L
        val inRiyadh = hasContentDescription("Riyadh. Change city")
    }
}
