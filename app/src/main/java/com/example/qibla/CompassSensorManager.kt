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

    private val sensorLock = Any()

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
        val resolved = if (!latitude.isFinite() || !longitude.isFinite() || !altitudeMeters.isFinite()) {
            0f
        } else {
            try {
                val field = GeomagneticField(
                    latitude.toFloat(),
                    longitude.toFloat(),
                    altitudeMeters.toFloat(),
                    System.currentTimeMillis()
                )
                field.declination.takeIf { it.isFinite() } ?: 0f
            } catch (_: Throwable) {
                0f
            }
        }
        synchronized(sensorLock) {
            declinationDegrees = resolved
        }
    }

    fun start() {
        val manager = sensorManager
        var available = false
        synchronized(sensorLock) {
            if (started) return
            started = true
            if (manager == null) {
                _sensorAvailable.value = false
                _accuracy.value = CompassAccuracy.UNAVAILABLE
                return
            }
            val usingRotation = if (rotationVector != null) {
                runCatching {
                    manager.registerListener(this, rotationVector, SensorManager.SENSOR_DELAY_GAME)
                }.getOrDefault(false)
            } else {
                false
            }
            val usingFallback = if (!usingRotation && accelerometer != null && magnetometer != null) {
                val accOk = runCatching {
                    manager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME)
                }.getOrDefault(false)
                val magOk = runCatching {
                    manager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_GAME)
                }.getOrDefault(false)
                if (!(accOk && magOk)) {
                    runCatching { manager.unregisterListener(this) }
                    false
                } else {
                    true
                }
            } else {
                false
            }
            available = usingRotation || usingFallback
        }
        _sensorAvailable.value = available
        _accuracy.value = if (available) CompassAccuracy.MODERATE else CompassAccuracy.UNAVAILABLE
    }

    fun stop() {
        synchronized(sensorLock) {
            runCatching { sensorManager?.unregisterListener(this) }
            started = false
            hasGravity = false
            hasGeomagnetic = false
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val sensorEvent = event ?: return
        val values = sensorEvent.values ?: return
        val sensor = sensorEvent.sensor ?: return
        if (values.size < 3 || !values.all { it.isFinite() }) return

        synchronized(sensorLock) {
            when (sensor.type) {
                Sensor.TYPE_ROTATION_VECTOR -> {
                    val safeVector = if (values.size > 4) values.copyOf(4) else values
                    val ok = runCatching {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, safeVector)
                        true
                    }.getOrDefault(false)
                    if (ok) publishLocked()
                    return
                }
                Sensor.TYPE_ACCELEROMETER -> {
                    System.arraycopy(values, 0, gravity, 0, 3)
                    hasGravity = true
                }
                Sensor.TYPE_MAGNETIC_FIELD -> {
                    System.arraycopy(values, 0, geomagnetic, 0, 3)
                    hasGeomagnetic = true
                }
                else -> return
            }
            if (hasGravity && hasGeomagnetic) {
                val ok = runCatching {
                    SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)
                }.getOrDefault(false)
                if (ok) publishLocked()
            }
        }
    }

    private fun publishLocked() {
        val oriented = runCatching {
            SensorManager.getOrientation(rotationMatrix, orientation)
            true
        }.getOrDefault(false)
        if (!oriented || !orientation.all { it.isFinite() }) return
        var degrees = Math.toDegrees(orientation[0].toDouble()).toFloat()
        if (!degrees.isFinite()) return
        degrees = (degrees + 360f) % 360f
        val safeDeclination = if (declinationDegrees.isFinite()) declinationDegrees else 0f
        val trueHeading = (degrees + safeDeclination + 360f) % 360f
        if (!trueHeading.isFinite()) return
        val previous = smoothed?.takeIf { it.isFinite() }
        val next = if (previous == null) {
            trueHeading
        } else {
            // Shortest-path low-pass smoothing to avoid needle jitter.
            var delta = trueHeading - previous
            if (delta > 180f) delta -= 360f
            if (delta < -180f) delta += 360f
            val candidate = if (abs(delta) > 45f) trueHeading else (previous + delta * 0.18f + 360f) % 360f
            if (candidate.isFinite()) candidate else trueHeading
        }
        smoothed = next
        val prevPublished = lastPublishedHeading?.takeIf { it.isFinite() }
        if (prevPublished == null || angularDelta(next, prevPublished) >= HEADING_DEADBAND_DEGREES) {
            lastPublishedHeading = next
            _headingDegrees.value = next
        }

        val rawPitch = Math.toDegrees(orientation[1].toDouble()).toFloat()
        val rawRoll = Math.toDegrees(orientation[2].toDouble()).toFloat()
        if (rawPitch.isFinite() && rawRoll.isFinite()) {
            val nextPitch = smoothedPitch?.takeIf { it.isFinite() }?.let { it + (rawPitch - it) * 0.22f } ?: rawPitch
            val nextRoll = smoothedRoll?.takeIf { it.isFinite() }?.let { it + (rawRoll - it) * 0.22f } ?: rawRoll
            if (nextPitch.isFinite()) {
                smoothedPitch = nextPitch
                if (abs(_pitchDegrees.value - nextPitch) >= TILT_DEADBAND_DEGREES) {
                    _pitchDegrees.value = nextPitch
                }
            }
            if (nextRoll.isFinite()) {
                smoothedRoll = nextRoll
                if (abs(_rollDegrees.value - nextRoll) >= TILT_DEADBAND_DEGREES) {
                    _rollDegrees.value = nextRoll
                }
            }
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
