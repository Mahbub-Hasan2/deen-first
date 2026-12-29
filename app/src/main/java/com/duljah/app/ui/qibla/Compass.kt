// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.ui.qibla

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.duljah.app.domain.CompassTrust
import com.duljah.app.domain.Facing
import com.duljah.app.domain.Pointing
import com.duljah.app.domain.Qibla
import com.duljah.app.domain.SteadyHeading
import com.duljah.app.domain.turn
import kotlin.math.abs
import kotlin.math.sqrt

/** What the screen knows of the compass at this moment. */
@Stable
class CompassState(trust: CompassTrust) {
    /** Where the phone points, from true north. */
    var heading by mutableDoubleStateOf(0.0)
    var trust by mutableStateOf(trust)
    /** The heading error in degrees as the phone itself estimates it; null when it does not. */
    var error by mutableStateOf<Int?>(null)
    /** Whether the phone lies flat enough for its compass to give a direction. */
    var flat by mutableStateOf(true)
    /** The Qibla is reached, and everything allows to say so. */
    var facing by mutableStateOf(false)
}

/**
 * Listens to the phone's own sensors, only while the screen is open.
 * Android gives the direction from magnetic north; the declination comes from Android's model of the earth's field.
 */
internal class CompassListener(
    private val manager: SensorManager,
    private val view: View?,
    private val state: CompassState,
    private val bearing: Double,
    private val declination: Double,
    /** The earth's field at the place, in microtesla. */
    private val field: Double,
    /** Whether the place is known well enough to confirm the direction. */
    private val placeIsEnough: Boolean,
) : SensorEventListener {
    private val magnet = manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    private val turning = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        ?: manager.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
    private val gravity = if (turning == null) manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) else null

    private val matrix = FloatArray(9)
    private val steady = SteadyHeading()
    private val facing = Facing()
    private var down: FloatArray? = null
    private var north: FloatArray? = null
    private var strength = 0.0
    private var strengthAt = 0L
    private var error: Double? = null

    /** Without a magnetic sensor any direction would be invented, whatever else the phone offers. */
    val works: Boolean get() = magnet != null && (turning != null || gravity != null)

    fun start() {
        if (!works) return
        // The magnetic field alone also says how far the compass can be trusted.
        manager.registerListener(this, magnet, if (turning == null) SensorManager.SENSOR_DELAY_GAME else SensorManager.SENSOR_DELAY_UI)
        (turning ?: gravity)?.let { manager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
    }

    fun stop() {
        manager.unregisterListener(this)
        steady.reset()
        facing.reset()
        strengthAt = 0
        if (works) state.trust = CompassTrust.WAITING
        state.facing = false
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit // every reading brings its accuracy

    override fun onSensorChanged(event: SensorEvent) {
        val v = event.values
        when (event.sensor.type) {
            Sensor.TYPE_MAGNETIC_FIELD -> {
                measure(sqrt((v[0] * v[0] + v[1] * v[1] + v[2] * v[2]).toDouble()), event.timestamp)
                state.trust = CompassTrust.of(event.accuracy, error, strength, field)
                if (turning == null) { north = eased(north, v); fromTwo(event.timestamp) }
            }
            Sensor.TYPE_ACCELEROMETER -> { down = eased(down, v); fromTwo(event.timestamp) }
            else -> {
                // The fifth value is the phone's own estimate of the heading error, in radians; below 0 when it has none.
                error = v.getOrNull(4)?.takeIf { event.sensor.type == Sensor.TYPE_ROTATION_VECTOR && it > 0 }?.let { Math.toDegrees(it.toDouble()) }
                // Some phones refuse more than four values here.
                SensorManager.getRotationMatrixFromVector(matrix, if (v.size > 4) v.copyOf(4) else v)
                point(event.timestamp)
            }
        }
    }

    private fun fromTwo(nanos: Long) {
        if (SensorManager.getRotationMatrix(matrix, null, down ?: return, north ?: return)) point(nanos)
    }

    private fun point(nanos: Long) {
        val tilt = Pointing.tilt(matrix)
        // Two limits, so that the message does not flicker.
        state.flat = tilt < if (state.flat) 60 else 50
        if (state.flat) state.heading = steady.add(Pointing.trueNorth(Pointing.heading(matrix, view?.display?.rotation ?: 0), declination), nanos)
        state.error = error?.let { Math.round(it).toInt().coerceAtLeast(1) }
        state.facing = facing.add(turn(state.heading, bearing), placeIsEnough && state.flat && state.trust.usable, nanos / 1_000_000)
    }

    /** The strength over about half a second, so that one odd reading raises no alarm. */
    private fun measure(now: Double, nanos: Long) {
        val since = (nanos - strengthAt) / 1e9
        strength = if (strengthAt == 0L || since !in 0.0..2.0) now else strength + (now - strength) * (1 - Math.exp(-since / 0.5))
        strengthAt = nanos
    }

    private fun eased(old: FloatArray?, new: FloatArray) = FloatArray(3) { i -> if (old == null) new[i] else old[i] + (new[i] - old[i]) * 0.15f }
}

@Composable
internal fun rememberCompass(place: QiblaPlace): CompassState {
    val context = LocalContext.current
    val view = LocalView.current
    val (state, listener) = remember(place, view) {
        val earth = GeomagneticField(place.latitude.toFloat(), place.longitude.toFloat(), 0f, System.currentTimeMillis())
        val state = CompassState(CompassTrust.WAITING)
        val listener = CompassListener(
            context.getSystemService(Context.SENSOR_SERVICE) as SensorManager, view, state, place.bearing,
            earth.declination.toDouble(), earth.fieldStrength / 1000.0, place.isEnough,
        )
        if (!listener.works) state.trust = CompassTrust.NONE
        state to listener
    }
    LifecycleResumeEffect(listener) {
        listener.start()
        onPauseOrDispose { listener.stop() }
    }
    return state
}

/** The place the direction is calculated for. [withinKm]: how exactly it is known. [readNow]: just read from the phone. */
data class QiblaPlace(val latitude: Double, val longitude: Double, val name: String?, val withinKm: Double, val readNow: Boolean) {
    val bearing = Qibla.bearing(latitude, longitude)
    val distance = Qibla.distance(latitude, longitude)
    /** Close to the Kaaba, an approximate place is not enough for a direction. */
    val isEnough = abs(Qibla.uncertainty(latitude, longitude, withinKm)) <= 3
}
