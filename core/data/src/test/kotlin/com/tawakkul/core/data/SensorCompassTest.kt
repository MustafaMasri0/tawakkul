package com.tawakkul.core.data

import android.app.Application
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import androidx.test.core.app.ApplicationProvider
import com.tawakkul.core.prayertimes.shortestTurn
import com.tawakkul.core.testing.Cities
import com.tawakkul.core.testing.SettableClock
import java.time.Instant
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.SensorBuilder
import org.robolectric.shadows.SensorEventBuilder

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SensorCompassTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val manager = app.getSystemService(SensorManager::class.java)
    private val magnet = SensorBuilder.newBuilder().setType(Sensor.TYPE_MAGNETIC_FIELD).build()
    private val rotation = SensorBuilder.newBuilder().setType(Sensor.TYPE_ROTATION_VECTOR).build()
    private val gravity = SensorBuilder.newBuilder().setType(Sensor.TYPE_ACCELEROMETER).build()
    private val readings = mutableListOf<CompassReading>()

    @Test
    fun addsTheDifferenceBetweenMagneticAndTrueNorth() = watching(magnet, rotation) {
        send(magnet, NorthOnATable, SensorManager.SENSOR_STATUS_ACCURACY_HIGH)
        send(rotation, facing(100.0))

        assertHeading(100f + AMMAN_DECLINATION)
        assertEquals(CompassAccuracy.Good, heading().accuracy)
    }

    @Test
    fun staysRightWhileThePhoneIsRaised() = watching(magnet, rotation) {
        send(magnet, NorthOnATable, SensorManager.SENSOR_STATUS_ACCURACY_HIGH)

        listOf(0.0, 45.0, 80.0, 90.0).forEach { raised ->
            send(rotation, facing(200.0, raised))
            assertHeading(200f + AMMAN_DECLINATION)
        }
    }

    @Test
    fun staysRightWhenTheScreenTurnsToLandscape() = watching(magnet, rotation) {
        shadowOf(app.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY))
            .setRotation(Surface.ROTATION_90)
        send(magnet, NorthOnATable, SensorManager.SENSOR_STATUS_ACCURACY_HIGH)
        send(rotation, facing(10.0))

        assertHeading(100f + AMMAN_DECLINATION)
    }

    @Test
    fun crossingNorthNeverSwingsTheLongWay() = watching(magnet, rotation) {
        send(magnet, NorthOnATable, SensorManager.SENSOR_STATUS_ACCURACY_HIGH)
        send(rotation, facing(355.0 - AMMAN_DECLINATION))
        repeat(20) {
            send(rotation, facing(5.0 - AMMAN_DECLINATION))
            assertTrue("${heading()}", shortestTurn(0f, heading().degreesFromTrueNorth) in -7f..7f)
        }
        assertHeading(5f)
    }

    @Test
    fun saysHowAccurateItIs() = watching(magnet, rotation) {
        val expected = mapOf(
            SensorManager.SENSOR_STATUS_ACCURACY_HIGH to CompassAccuracy.Good,
            SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM to CompassAccuracy.Fair,
            SensorManager.SENSOR_STATUS_ACCURACY_LOW to CompassAccuracy.Low,
            SensorManager.SENSOR_STATUS_UNRELIABLE to CompassAccuracy.Low,
        )

        expected.forEach { (status, accuracy) ->
            send(magnet, NorthOnATable, status)
            send(rotation, facing(0.0))
            assertEquals(accuracy, heading().accuracy)
        }
    }

    @Test
    fun aSimplePhoneUsesGravityAndTheMagnet() = watching(magnet, gravity) {
        send(magnet, floatArrayOf(-30f, 0f, -30f), SensorManager.SENSOR_STATUS_ACCURACY_HIGH)
        send(gravity, floatArrayOf(0f, 0f, 9.8f))

        assertHeading(90f + AMMAN_DECLINATION)
    }

    @Test
    fun aPhoneWithoutAMagnetHasNoCompass() = watching(rotation, gravity) {
        assertEquals(listOf<CompassReading>(CompassReading.NoCompass), readings)
    }

    @Test
    fun theSensorsRestWhenNobodyWatches() {
        watching(magnet, rotation) { assertTrue(shadowOf(manager).listeners.isNotEmpty()) }

        assertFalse(shadowOf(manager).listeners.isNotEmpty())
    }

    private fun watching(vararg sensors: Sensor, test: TestScope.() -> Unit) = runTest(UnconfinedTestDispatcher()) {
        sensors.forEach { shadowOf(manager).addSensor(it) }
        val compass = SensorCompass(app, SettableClock(Instant.parse("2026-12-25T08:00:00Z")))
        val watching = launch { compass.readings(Cities.Amman.coordinates).collect(readings::add) }
        test()
        watching.cancel()
    }

    @Suppress("DEPRECATION")
    private fun send(sensor: Sensor, values: FloatArray, accuracy: Int = SensorManager.SENSOR_STATUS_ACCURACY_HIGH) {
        val event = SensorEventBuilder.newBuilder().setSensor(sensor).setValues(values).setAccuracy(accuracy).build()
        shadowOf(manager).sendSensorEventToListeners(event)
    }

    private fun facing(degrees: Double, raised: Double = 0.0): FloatArray {
        val turn = Math.toRadians(-degrees) / 2
        val tilt = Math.toRadians(raised) / 2
        return doubleArrayOf(
            cos(turn) * sin(tilt),
            sin(turn) * sin(tilt),
            sin(turn) * cos(tilt),
            cos(turn) * cos(tilt),
        ).map(Double::toFloat).toFloatArray()
    }

    private fun heading() = readings.last() as CompassReading.Heading

    private fun assertHeading(degrees: Float) =
        assertEquals(0f, shortestTurn(degrees, heading().degreesFromTrueNorth), TOLERANCE)

    private companion object {
        const val AMMAN_DECLINATION = 5f
        const val TOLERANCE = 1f
        val NorthOnATable = floatArrayOf(0f, 30f, -30f)
    }
}
