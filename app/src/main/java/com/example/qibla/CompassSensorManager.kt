package com.example.qibla

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/**
 * Rotation-vector compass with an accelerometer + magnetometer fallback, low-pass smoothing and
 * true-north correction using geomagnetic declination when a location is known. Accuracy is
 * reported honestly and never conflated with GPS accuracy.
 */
class CompassSensorManager(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val rotationVector = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometer = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val _headingDegrees = MutableStateFlow(0f)
    val headingDegrees: StateFlow<Float> = _headingDegrees.asStateFlow()

    private val _accuracy = MutableStateFlow(CompassAccuracy.UNAVAILABLE)
    val accuracy: StateFlow<CompassAccuracy> = _accuracy.asStateFlow()

    private val _sensorAvailable = MutableStateFlow(false)
    val sensorAvailable: StateFlow<Boolean> = _sensorAvailable.asStateFlow()

    private val _pitchDegrees = MutableStateFlow(0f)
    val pitchDegrees: StateFlow<Float> = _pitchDegrees.asStateFlow()

    private val _rollDegrees = MutableStateFlow(0f)
    val rollDegrees: StateFlow<Float> = _rollDegrees.asStateFlow()

    private var declinationDegrees = 0f
    private var started = false

    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private val rotationMatrix = FloatArray(9)
    private val orientation = FloatArray(3)
    private var hasGravity = false
    private var hasGeomagnetic = false
    private var smoothed: Float? = null
    private var lastPublishedHeading: Float? = null
    private var smoothedPitch: Float? = null
    private var smoothedRoll: Float? = null

    fun updateLocation(latitude: Double, longitude: Double, altitudeMeters: Double = 0.0) {
        try {
            val field = GeomagneticField(
                latitude.toFloat(),
                longitude.toFloat(),
                altitudeMeters.toFloat(),
                System.currentTimeMillis()
            )
            declinationDegrees = field.declination
        } catch (error: Exception) {
            declinationDegrees = 0f
        }
    }

    fun start() {
        if (started) return
        started = true
        val manager = sensorManager ?: return
        val usingRotation = if (rotationVector != null) {
            manager.registerListener(this, rotationVector, SensorManager.SENSOR_DELAY_GAME)
        } else {
            false
        }
        if (!usingRotation && accelerometer != null && magnetometer != null) {
            manager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME)
            manager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_GAME)
        }
        _sensorAvailable.value = usingRotation || (accelerometer != null && magnetometer != null)
        _accuracy.value = if (_sensorAvailable.value) CompassAccuracy.MODERATE else CompassAccuracy.UNAVAILABLE
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
        started = false
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val sensorEvent = event ?: return
        when (sensorEvent.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, sensorEvent.values)
                publish()
                return
            }
            Sensor.TYPE_ACCELEROMETER -> {
                val len = minOf(3, sensorEvent.values.size)
                System.arraycopy(sensorEvent.values, 0, gravity, 0, len)
                hasGravity = true
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                val len = minOf(3, sensorEvent.values.size)
                System.arraycopy(sensorEvent.values, 0, geomagnetic, 0, len)
                hasGeomagnetic = true
            }
            else -> return
        }
        if (hasGravity && hasGeomagnetic && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
            publish()
        }
    }

    private fun publish() {
        SensorManager.getOrientation(rotationMatrix, orientation)
        var degrees = Math.toDegrees(orientation[0].toDouble()).toFloat()
        degrees = (degrees + 360f) % 360f
        val trueHeading = (degrees + declinationDegrees + 360f) % 360f
        val previous = smoothed
        val next = if (previous == null) {
            trueHeading
        } else {
            // Shortest-path low-pass smoothing to avoid needle jitter.
            var delta = trueHeading - previous
            if (delta > 180f) delta -= 360f
            if (delta < -180f) delta += 360f
            if (abs(delta) > 45f) trueHeading else (previous + delta * 0.18f + 360f) % 360f
        }
        smoothed = next
        val prevPublished = lastPublishedHeading
        if (prevPublished == null || angularDelta(next, prevPublished) >= HEADING_DEADBAND_DEGREES) {
            lastPublishedHeading = next
            _headingDegrees.value = next
        }

        val rawPitch = Math.toDegrees(orientation[1].toDouble()).toFloat()
        val rawRoll = Math.toDegrees(orientation[2].toDouble()).toFloat()
        val nextPitch = smoothedPitch?.let { it + (rawPitch - it) * 0.22f } ?: rawPitch
        val nextRoll = smoothedRoll?.let { it + (rawRoll - it) * 0.22f } ?: rawRoll
        smoothedPitch = nextPitch
        smoothedRoll = nextRoll
        if (abs(_pitchDegrees.value - nextPitch) >= TILT_DEADBAND_DEGREES) {
            _pitchDegrees.value = nextPitch
        }
        if (abs(_rollDegrees.value - nextRoll) >= TILT_DEADBAND_DEGREES) {
            _rollDegrees.value = nextRoll
        }
    }

    private fun angularDelta(a: Float, b: Float): Float {
        var diff = abs(a - b) % 360f
        if (diff > 180f) diff = 360f - diff
        return diff
    }

    companion object {
        const val HEADING_DEADBAND_DEGREES = 0.25f
        const val TILT_DEADBAND_DEGREES = 0.35f
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        val mapped = when (accuracy) {
            SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> CompassAccuracy.HIGH
            SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> CompassAccuracy.MODERATE
            SensorManager.SENSOR_STATUS_ACCURACY_LOW -> CompassAccuracy.LOW
            SensorManager.SENSOR_STATUS_UNRELIABLE -> CompassAccuracy.LOW
            else -> CompassAccuracy.UNAVAILABLE
        }
        _accuracy.value = if (!_sensorAvailable.value) CompassAccuracy.UNAVAILABLE else mapped
    }
}
