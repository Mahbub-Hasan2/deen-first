// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.batoulapps.adhan2.Coordinates
import com.duljah.app.content.Land
import com.duljah.app.domain.CentredMap
import com.duljah.app.domain.CompassTrust
import com.duljah.app.domain.Facing
import com.duljah.app.domain.Pointing
import com.duljah.app.domain.Qibla
import com.duljah.app.domain.SteadyHeading
import com.duljah.app.domain.Sun
import com.duljah.app.domain.circle
import com.duljah.app.domain.eighth
import com.duljah.app.domain.turn
import java.io.File
import java.time.Instant
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The calculation alone: no sensor is involved here. */
class QiblaTest {
    /** Made with GeographicLib on the WGS84 ellipsoid, which shares nothing with the formula in the app. */
    private class Known(val name: String, val lat: Double, val lon: Double, val bearing: Double, val km: Double)
    private val known = listOf(
        Known("Doha", 25.2854, 51.5310, 252.7257, 1270.4), Known("Dhaka", 23.8103, 90.4125, 277.5871, 5180.2),
        Known("London", 51.5074, -0.1278, 118.8684, 4794.8), Known("New York", 40.7128, -74.0060, 58.3960, 10323.9),
        Known("Tokyo", 35.6762, 139.6503, 293.0721, 9487.9), Known("Sydney", -33.8688, 151.2093, 277.3188, 13236.9),
        Known("Madinah", 24.4672, 39.6111, 176.2141, 337.9), Known("Jeddah", 21.4858, 39.1925, 95.9746, 66.1),
        Known("Suva", -18.1416, 178.4419, 281.8279, 15693.2), Known("Honolulu", 21.3069, -157.8583, 337.0209, 14905.6),
        Known("Anchorage", 61.2181, -149.9003, 350.8993, 10802.8), Known("Buenos Aires", -34.6037, -58.3816, 76.4441, 12058.5),
    )

    @Test
    fun agreesWithTheExactShapeOfTheEarth() = known.forEach {
        assertEquals(it.name, 0.0, turn(it.bearing, Qibla.bearing(it.lat, it.lon)), 0.2)
        assertEquals(it.name, it.km, Qibla.distance(it.lat, it.lon), it.km * 0.005)
    }

    @Test
    fun agreesWithTheAdhanLibraryEverywhere() {
        for (lat in -85..85 step 5) for (lon in -180..180 step 5) {
            val theirs = com.batoulapps.adhan2.Qibla(Coordinates(lat.toDouble(), lon.toDouble())).direction
            assertEquals("$lat $lon", 0.0, turn(theirs, Qibla.bearing(lat.toDouble(), lon.toDouble())), 0.02)
        }
    }

    @Test
    fun theLineOverTheDatelineIsTheShortWay() {
        // 1° on both sides of 180°: nearly the same direction, and the same place written in two ways.
        assertEquals(0.0, turn(Qibla.bearing(-17.0, 179.0), Qibla.bearing(-17.0, -179.0)), 2.0)
        assertEquals(Qibla.bearing(-17.0, 181.0), Qibla.bearing(-17.0, -179.0), 1e-9)
        assertEquals(Qibla.distance(-17.0, 181.0), Qibla.distance(-17.0, -179.0), 1e-6)
    }

    @Test
    fun aroundTheKaaba() {
        val step = 0.001 // about 100 m
        assertEquals(180.0, Qibla.bearing(Qibla.LATITUDE + step, Qibla.LONGITUDE), 0.01)
        assertEquals(270.0, Qibla.bearing(Qibla.LATITUDE, Qibla.LONGITUDE + step), 0.01)
        assertEquals(0.0, turn(0.0, Qibla.bearing(Qibla.LATITUDE - step, Qibla.LONGITUDE)), 0.01)
        assertEquals(0.111, Qibla.distance(Qibla.LATITUDE + step, Qibla.LONGITUDE), 0.001)
        assertTrue(Qibla.bearing(Qibla.LATITUDE, Qibla.LONGITUDE) in 0.0..360.0)
        assertEquals(0.0, Qibla.distance(Qibla.LATITUDE, Qibla.LONGITUDE), 1e-9)
    }

    @Test
    fun anApproximatePlaceMattersOnlyNearby() {
        assertTrue(Qibla.uncertainty(23.81, 90.41, 10.0) < 0.2)
        assertTrue(Qibla.uncertainty(21.4858, 39.1925, 10.0) > 3)
        assertTrue(Qibla.uncertainty(21.4858, 39.1925, 2.0) < 3)
        assertEquals(180.0, Qibla.uncertainty(21.43, 39.83, 10.0), 0.0)
    }

    @Test
    fun anglesStayInTheCircle() {
        assertEquals(350.0, circle(-10.0), 1e-9)
        assertEquals(0.0, circle(360.0), 0.0)
        assertEquals(0.0, circle(-1e-15), 0.0)
        assertEquals(20.0, turn(350.0, 10.0), 1e-9)
        assertEquals(-20.0, turn(10.0, 350.0), 1e-9)
        assertEquals(listOf(0, 1, 2, 6, 7, 0), listOf(0.0, 45.0, 90.0, 277.0, 300.0, 340.0).map(::eighth))
    }

    /** Against the astral package, without the bending of light in the air. */
    @Test
    fun theSunStandsWhereAstronomersSay() {
        fun check(lat: Double, lon: Double, time: String, azimuth: Double, height: Double) {
            val s = Sun.at(Instant.parse(time), lat, lon)
            assertEquals(time, 0.0, turn(azimuth, s.azimuth), 0.1)
            assertEquals(time, height, s.height, 0.1)
        }
        check(23.8103, 90.4125, "2026-12-24T06:00:00Z", 180.69, 42.771)
        check(25.2854, 51.531, "2027-06-21T05:30:00Z", 82.339, 47.903)
        check(51.5074, -0.1278, "2026-03-20T15:00:00Z", 230.018, 27.072)
        check(-33.8688, 151.2093, "2026-09-01T00:15:00Z", 34.086, 41.543)
        check(40.7128, -74.006, "2028-11-05T14:45:00Z", 148.721, 27.406)
    }

    @Test
    fun theMapShowsTrueDirectionAndDistance() = known.forEach {
        val (x, y) = CentredMap(it.lat, it.lon).at(Qibla.LATITUDE, Qibla.LONGITUDE)
        assertEquals(it.name, 0.0, turn(Qibla.bearing(it.lat, it.lon), Math.toDegrees(atan2(x, y))), 1e-6)
        assertEquals(it.name, Qibla.distance(it.lat, it.lon), hypot(x, y), 0.01)
    }

    @Test
    fun theLandIsWhereItShouldBe() {
        val land = File("../content/assets/" + Land.ASSET).inputStream().use(Land::read)
        assertTrue(land.has(24.0, 90.0)); assertTrue(land.has(21.42, 39.83)); assertTrue(land.has(-85.0, 100.0)); assertTrue(land.has(40.0, -100.0))
        assertFalse(land.has(0.0, -30.0)); assertFalse(land.has(10.0, 88.0)); assertFalse(land.has(30.0, -150.0))
    }
}

/** What becomes of the readings of the sensors. */
class CompassRulesTest {
    /** A phone lying flat, its top turned [degrees] from magnetic north, then its top raised by [raised]. Rows: east, north, up. */
    private fun matrix(degrees: Double, raised: Double = 0.0): FloatArray {
        val a = Math.toRadians(degrees); val p = Math.toRadians(raised)
        return doubleArrayOf(cos(a), sin(a) * cos(p), -sin(a) * sin(p), -sin(a), cos(a) * cos(p), -cos(a) * sin(p), 0.0, sin(p), cos(p)).map { it.toFloat() }.toFloatArray()
    }

    @Test
    fun headingFollowsThePictureOnTheScreen() {
        for (h in 0..350 step 10) for (raised in listOf(0.0, 30.0, 50.0)) assertEquals(0.0, turn(h.toDouble(), Pointing.heading(matrix(h.toDouble(), raised), 0)), 0.01)
        // Turned to the left, the right edge of the phone is on top: it points 90° further than the phone's own top.
        assertEquals(100.0, Pointing.heading(matrix(10.0), 1), 0.01)
        assertEquals(190.0, Pointing.heading(matrix(10.0), 2), 0.01)
        assertEquals(280.0, Pointing.heading(matrix(10.0), 3), 0.01)
        assertEquals(50.0, Pointing.tilt(matrix(77.0, 50.0)), 0.01)
    }

    @Test
    fun declinationIsAddedOnceAndEastIsPositive() {
        assertEquals(12.0, Pointing.trueNorth(0.0, 12.0), 0.0)
        assertEquals(347.0, Pointing.trueNorth(0.0, -13.0), 0.0)
    }

    @Test
    fun theHeadingIsSteadyButNotSlow() {
        val s = SteadyHeading()
        var t = 1_000_000_000L
        var last = 0.0
        // Trembling around north, over the change from 360 to 0.
        repeat(200) { i -> t += 20_000_000; last = s.add(if (i % 2 == 0) 358.0 else 2.0, t) }
        assertEquals(0.0, turn(0.0, last), 0.3)
        // A quick turn to the east arrives within half a second.
        repeat(25) { t += 20_000_000; last = s.add(90.0, t) }
        assertEquals(90.0, last, 2.0)
        // After a pause it begins anew.
        assertEquals(200.0, s.add(200.0, t + 5_000_000_000), 1e-6)
    }

    @Test
    fun trustOnlyRepeatsWhatTheSensorsSay() {
        fun of(status: Int, error: Double? = null, field: Double = 45.0) = CompassTrust.of(status, error, field, 45.0)
        assertEquals(CompassTrust.GOOD, of(3)); assertEquals(CompassTrust.MEDIUM, of(2))
        assertEquals(CompassTrust.LOW, of(1)); assertEquals(CompassTrust.LOW, of(0)); assertEquals(CompassTrust.LOW, of(-1))
        assertEquals(CompassTrust.LOW, of(3, error = 40.0)); assertEquals(CompassTrust.MEDIUM, of(3, error = 15.0))
        assertEquals(CompassTrust.DISTURBED, of(3, field = 90.0)); assertEquals(CompassTrust.DISTURBED, of(3, field = 15.0))
        assertEquals(listOf(CompassTrust.MEDIUM, CompassTrust.GOOD), CompassTrust.entries.filter { it.usable })
    }

    @Test
    fun confirmsOnceAndNotFromNoise() {
        val f = Facing()
        assertFalse(f.add(3.0, true, 1000))
        assertFalse(f.add(1.0, true, 1200))
        assertTrue(f.add(1.0, true, 1400))
        // Trembling over the first limit does not end it.
        assertTrue(f.add(5.5, true, 1450)); assertTrue(f.add(-6.0, true, 1500))
        assertFalse(f.add(8.0, true, 1550))
        assertFalse(f.add(5.0, true, 3000))
        // Passing by quickly is no confirmation.
        assertFalse(f.add(2.0, true, 3100)); assertFalse(f.add(9.0, true, 3300)); assertFalse(f.add(2.0, true, 3600))
    }

    @Test
    fun neverConfirmsWithoutTrust() {
        val f = Facing()
        for (t in 0L..5000 step 50) assertFalse(f.add(0.0, false, t))
        f.add(0.0, true, 6000); assertTrue(f.add(0.0, true, 6500))
        assertFalse(f.add(0.0, false, 6550))
    }
}
