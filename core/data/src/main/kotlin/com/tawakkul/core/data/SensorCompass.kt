package com.tawakkul.core.data

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import com.tawakkul.core.prayertimes.Coordinates
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

internal class SensorCompass @Inject constructor(@ApplicationContext context: Context, private val clock: Clock) :
    Compass {
    private val manager = context.getSystemService(SensorManager::class.java)
    private val display = context.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)

    override fun readings(place: Coordinates): Flow<CompassReading> = callbackFlow {
        val listener = HeadingListener(declination(place), { display.rotation }) { trySend(it) }
        val sensors = sensors()
        val works = sensors.isNotEmpty() &&
            sensors.map { manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }.all { it }
        if (!works) trySend(CompassReading.NoCompass)
        awaitClose { manager.unregisterListener(listener) }
    }.conflate()

    private fun sensors(): List<Sensor> {
        val magnet = manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val direction = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: manager.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
            ?: manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        return if (magnet == null || direction == null) emptyList() else listOf(magnet, direction)
    }

    private fun declination(place: Coordinates): Float =
        GeomagneticField(place.latitude.toFloat(), place.longitude.toFloat(), 0f, clock.millis()).declination
}

private class HeadingListener(
    private val declination: Float,
    private val displayRotation: () -> Int,
    private val onReading: (CompassReading.Heading) -> Unit,
) : SensorEventListener {
    private val attitude = FloatArray(MATRIX_SIZE)
    private val direction = SteadyDirection()
    private var field: FloatArray? = null
    private var accuracy: CompassAccuracy? = null

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
            field = event.values.clone()
            accuracy = accuracyOf(event.accuracy)
        } else if (readAttitude(event)) {
            direction.add(attitude, displayRotation())
            accuracy?.let { onReading(CompassReading.Heading((direction.degrees + declination).mod(FULL_TURN), it)) }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit

    private fun readAttitude(event: SensorEvent): Boolean {
        if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            return field?.let { SensorManager.getRotationMatrix(attitude, null, event.values, it) } ?: false
        }
        val vector = event.values.copyOf(minOf(event.values.size, ROTATION_VECTOR_SIZE))
        SensorManager.getRotationMatrixFromVector(attitude, vector)
        return true
    }

    private fun accuracyOf(status: Int) = when (status) {
        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> CompassAccuracy.Good
        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> CompassAccuracy.Fair
        else -> CompassAccuracy.Low
    }

    private companion object {
        const val MATRIX_SIZE = 9
        const val ROTATION_VECTOR_SIZE = 4
        const val FULL_TURN = 360f
    }
}
