// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorManager
import com.duljah.app.domain.CompassTrust
import com.duljah.app.ui.qibla.CompassListener
import com.duljah.app.ui.qibla.CompassState
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.SensorEventBuilder
import org.robolectric.shadows.ShadowSensor
import org.robolectric.shadows.ShadowSensorManager

/** The way from the phone's sensors to what the screen says. A real compass can only be tried on a real phone. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CompassListenerTest {
    private val manager = RuntimeEnvironment.getApplication().getSystemService(SensorManager::class.java)
    private val shadow = Shadow.extract<ShadowSensorManager>(manager)
    private val state = CompassState(CompassTrust.WAITING)
    private var time = 1_000_000_000L

    private fun phoneWith(vararg types: Int) = types.forEach { shadow.addSensor(ShadowSensor.newInstance(it)) }
    private fun listener(bearing: Double = 100.0, declination: Double = 10.0, enough: Boolean = true) =
        CompassListener(manager, null, state, bearing, declination, 45.0, enough)

    private fun CompassListener.send(type: Int, accuracy: Int, vararg values: Float) {
        val event: SensorEvent = SensorEventBuilder.newBuilder().setSensor(manager.getDefaultSensor(type)!!).setValues(values).setTimestamp(time).setAccuracy(accuracy).build()
        onSensorChanged(event)
    }

    /** One second with the phone lying flat, its top [degrees] from magnetic north. */
    private fun CompassListener.lie(degrees: Double, accuracy: Int = 3, field: Float = 45f, error: Float = -1f) = repeat(50) {
        time += 20_000_000
        val half = Math.toRadians(-degrees) / 2
        send(Sensor.TYPE_MAGNETIC_FIELD, accuracy, 0f, field, 0f)
        send(Sensor.TYPE_ROTATION_VECTOR, accuracy, 0f, 0f, sin(half).toFloat(), cos(half).toFloat(), error)
    }

    @Test
    fun confirmsTheQiblaFromTrueNorth() {
        phoneWith(Sensor.TYPE_MAGNETIC_FIELD, Sensor.TYPE_ROTATION_VECTOR)
        val l = listener()
        l.lie(90.0)
        assertEquals(100.0, state.heading, 0.1) // 90 from magnetic north, 10 declination, once
        assertEquals(CompassTrust.GOOD, state.trust)
        assertTrue(state.facing)
        l.lie(110.0)
        assertFalse(state.facing)
    }

    @Test
    fun doubtIsNeverConfirmed() {
        phoneWith(Sensor.TYPE_MAGNETIC_FIELD, Sensor.TYPE_ROTATION_VECTOR)
        val l = listener()
        l.lie(90.0, accuracy = 1)
        assertEquals(CompassTrust.LOW, state.trust); assertFalse(state.facing)
        l.lie(90.0, field = 200f)
        assertEquals(CompassTrust.DISTURBED, state.trust); assertFalse(state.facing)
        repeat(4) { l.lie(90.0) }
        assertEquals(CompassTrust.GOOD, state.trust); assertTrue(state.facing)
        l.lie(90.0, error = 0.7f) // the phone itself estimates 40°
        assertEquals(CompassTrust.LOW, state.trust); assertFalse(state.facing); assertEquals(40, state.error)
        listener(enough = false).lie(90.0)
        assertFalse(state.facing)
    }

    @Test
    fun anUprightPhoneIsAskedToLieDown() {
        phoneWith(Sensor.TYPE_MAGNETIC_FIELD, Sensor.TYPE_ROTATION_VECTOR)
        val l = listener()
        l.lie(90.0)
        val up = Math.toRadians(80.0) / 2
        time += 20_000_000
        l.send(Sensor.TYPE_ROTATION_VECTOR, 3, sin(up).toFloat(), 0f, 0f, cos(up).toFloat())
        assertFalse(state.flat); assertFalse(state.facing)
        l.lie(90.0)
        assertTrue(state.flat)
    }

    @Test
    fun olderPhonesUseGravityAndMagnet() {
        phoneWith(Sensor.TYPE_MAGNETIC_FIELD, Sensor.TYPE_ACCELEROMETER)
        val l = listener()
        assertTrue(l.works)
        repeat(100) {
            time += 20_000_000
            l.send(Sensor.TYPE_ACCELEROMETER, 3, 0f, 0f, 9.81f)
            // The top points east: north, with the field also going down into the earth, is at the left edge.
            l.send(Sensor.TYPE_MAGNETIC_FIELD, 3, -35f, 0f, -28f)
        }
        assertEquals(100.0, state.heading, 0.5)
        assertTrue(state.facing)
    }

    @Test
    fun withoutACompassNothingIsInvented() {
        phoneWith(Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_ROTATION_VECTOR)
        val l = listener()
        assertFalse(l.works)
        l.start()
        assertFalse(shadow.hasListener(l))
    }

    @Test
    fun sensorsRunOnlyWhileTheScreenIsOpen() {
        phoneWith(Sensor.TYPE_MAGNETIC_FIELD, Sensor.TYPE_ROTATION_VECTOR)
        val l = listener()
        l.start()
        assertTrue(shadow.hasListener(l))
        l.lie(90.0)
        l.stop()
        assertFalse(shadow.hasListener(l))
        assertEquals(CompassTrust.WAITING, state.trust); assertFalse(state.facing)
    }
}
