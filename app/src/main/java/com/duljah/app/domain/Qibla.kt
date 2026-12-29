// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.domain

import java.time.Instant
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The direction of the Kaaba: the start of the shortest way over the earth, in degrees from true north, clockwise.
 * The earth is taken as a ball. Against the exact shape of the earth this differs by at most about a fifth of a degree,
 * far less than any phone's compass can show.
 */
object Qibla {
    const val LATITUDE = 21.4225
    const val LONGITUDE = 39.8262
    private const val EARTH_KM = 6371.0088

    fun bearing(latitude: Double, longitude: Double): Double {
        val lat = Math.toRadians(latitude)
        val kaaba = Math.toRadians(LATITUDE)
        // Sine and cosine take care of the change from 180° east to 180° west.
        val turn = Math.toRadians(LONGITUDE - longitude)
        return circle(Math.toDegrees(atan2(sin(turn) * cos(kaaba), cos(lat) * sin(kaaba) - sin(lat) * cos(kaaba) * cos(turn))))
    }

    /** Along the surface, in kilometres; exact also for places beside the Kaaba. */
    fun distance(latitude: Double, longitude: Double): Double {
        val up = sin(Math.toRadians(LATITUDE - latitude) / 2)
        val across = sin(Math.toRadians(LONGITUDE - longitude) / 2)
        val a = up * up + cos(Math.toRadians(latitude)) * cos(Math.toRadians(LATITUDE)) * across * across
        return 2 * EARTH_KM * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }

    /** How far the direction can be wrong, in degrees, when the place is only known to within [km]. */
    fun uncertainty(latitude: Double, longitude: Double, km: Double): Double {
        val way = distance(latitude, longitude)
        return if (km >= way) 180.0 else Math.toDegrees(asin(km / way))
    }
}

/** Any angle as 0 (included) to 360 (not included). */
fun circle(degrees: Double): Double = (degrees - 360 * floor(degrees / 360)).let { if (it >= 360) 0.0 else it }

/** The short way from one direction to another: above 0 to the right, below 0 to the left, never more than 180. */
fun turn(from: Double, to: Double): Double = circle(to - from).let { if (it > 180) it - 360 else it }

/** One of eight directions, 0 for north and then clockwise. */
fun eighth(degrees: Double): Int = floor(circle(degrees) / 45 + 0.5).toInt() % 8

/** Where the sun stands: [azimuth] from true north, [height] above the horizon, both in degrees. */
data class Sun(val azimuth: Double, val height: Double) {
    /** Low enough to give a clear direction, high enough to be seen. */
    val helps: Boolean get() = height in 4.0..70.0

    companion object {
        /** After the "low precision" formulas of the Astronomical Almanac, right to a few hundredths of a degree. */
        fun at(time: Instant, latitude: Double, longitude: Double): Sun {
            val n = time.toEpochMilli() / 86_400_000.0 - 10_957.5 // days since noon of 1 January 2000
            val anomaly = Math.toRadians(circle(357.528 + 0.9856003 * n))
            val along = Math.toRadians(circle(280.460 + 0.9856474 * n) + 1.915 * sin(anomaly) + 0.020 * sin(2 * anomaly))
            val tilt = Math.toRadians(23.439 - 0.0000004 * n)
            val ascension = atan2(cos(tilt) * sin(along), cos(along))
            val declination = asin(sin(tilt) * sin(along))
            val sidereal = circle(280.46062 + 360.98564737 * n + longitude)
            val hour = Math.toRadians(sidereal) - ascension
            val lat = Math.toRadians(latitude)
            val height = asin(sin(lat) * sin(declination) + cos(lat) * cos(declination) * cos(hour))
            val azimuth = atan2(-sin(hour) * cos(declination), cos(lat) * sin(declination) - sin(lat) * cos(declination) * cos(hour))
            return Sun(circle(Math.toDegrees(azimuth)), Math.toDegrees(height))
        }
    }
}

/**
 * A place on a map with the user in the middle, where every straight line from the middle is the true direction
 * and the true distance (azimuthal equidistant). x goes east and y north, in kilometres.
 */
class CentredMap(latitude: Double, longitude: Double) {
    private val sinLat = sin(Math.toRadians(latitude))
    private val cosLat = cos(Math.toRadians(latitude))
    private val middle = longitude

    fun at(latitude: Double, longitude: Double): Pair<Double, Double> {
        val lat = Math.toRadians(latitude)
        val turn = Math.toRadians(longitude - middle)
        val east = cos(lat) * sin(turn)
        val north = cosLat * sin(lat) - sinLat * cos(lat) * cos(turn)
        val side = sqrt(east * east + north * north)
        val angle = atan2(side, sinLat * sin(lat) + cosLat * cos(lat) * cos(turn))
        if (side < 1e-12) return 0.0 to if (angle < 1) 0.0 else angle * 6371.0088
        return east / side * angle * 6371.0088 to north / side * angle * 6371.0088
    }
}

/** What the phone's position says about the direction it points to. */
object Pointing {
    /**
     * Where the upper edge of the picture on the screen points, from magnetic north, for a rotation matrix as Android's
     * SensorManager gives it (rows: east, north, up). [quarter] is Surface.ROTATION_*: how far the picture is turned.
     */
    fun heading(matrix: FloatArray, quarter: Int): Double {
        val x = when (quarter) { 1 -> 1f; 3 -> -1f; else -> 0f }
        val y = when (quarter) { 0 -> 1f; 2 -> -1f; else -> 0f }
        val east = matrix[0] * x + matrix[1] * y
        val north = matrix[3] * x + matrix[4] * y
        return circle(Math.toDegrees(atan2(east.toDouble(), north.toDouble())))
    }

    /** How far the phone is from lying flat with the screen up, in degrees. */
    fun tilt(matrix: FloatArray): Double = Math.toDegrees(acos(matrix[8].toDouble().coerceIn(-1.0, 1.0)))

    /** From magnetic to true north. This is the only place where the declination is added. */
    fun trueNorth(magnetic: Double, declination: Double): Double = circle(magnetic + declination)
}

/** Takes the trembling out of the compass: slow when the phone rests, quick when it is turned. */
class SteadyHeading {
    private var x = 0.0
    private var y = 0.0
    private var last = 0L

    fun reset() { last = 0 }

    fun add(degrees: Double, nanos: Long): Double {
        val angle = Math.toRadians(degrees)
        val since = (nanos - last) / 1e9
        if (last == 0L || since < 0 || since > 1) {
            x = cos(angle); y = sin(angle)
        } else {
            val off = abs(turn(value(), degrees))
            val slowness = if (off > 12) 0.08 else 0.28 - off / 12 * 0.2
            val part = 1 - Math.exp(-since / slowness)
            x += (cos(angle) - x) * part
            y += (sin(angle) - y) * part
        }
        last = nanos
        return value()
    }

    private fun value() = circle(Math.toDegrees(atan2(y, x)))
}

/** How far the compass can be believed. It only repeats what the phone's own sensors report. */
enum class CompassTrust {
    /** The phone has no compass. */
    NONE,
    /** Nothing has been measured yet. */
    WAITING,
    /** The magnetic field is not the earth's: something magnetic is near. */
    DISTURBED,
    /** The phone calls its compass unreliable or of low accuracy. */
    LOW,
    MEDIUM,
    GOOD;

    val usable: Boolean get() = this == MEDIUM || this == GOOD

    companion object {
        /**
         * [status] is SensorManager.SENSOR_STATUS_* of the magnetic sensor, [error] the heading error in degrees that the phone
         * estimates, if it does, [field] the measured field and [expected] the earth's field at the place, in microtesla.
         */
        fun of(status: Int, error: Double?, field: Double, expected: Double): CompassTrust = when {
            field < expected * 0.65 || field > expected * 1.5 -> DISTURBED
            status <= 1 || (error != null && error > 25) -> LOW
            status == 2 || (error != null && error > 12) -> MEDIUM
            else -> GOOD
        }
    }
}

/** Says once that the Qibla is reached, and not again and again while the hand trembles at the edge. */
class Facing {
    var on = false
        private set
    private var since = 0L

    fun reset() { on = false; since = 0 }

    /** [off]: degrees from the Qibla. [sure]: whether place, compass and position of the phone allow a confirmation. */
    fun add(off: Double, sure: Boolean, millis: Long): Boolean {
        val within = sure && abs(off) <= if (on) LEAVE else REACH
        if (!within) reset()
        else if (!on) {
            if (since == 0L) since = millis
            on = millis - since >= HOLD
        }
        return on
    }

    companion object {
        const val REACH = 4.0
        const val LEAVE = 7.0
        const val HOLD = 400L
    }
}
