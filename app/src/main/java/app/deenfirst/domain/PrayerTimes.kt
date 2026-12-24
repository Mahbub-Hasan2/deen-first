// SPDX-License-Identifier: GPL-3.0-or-later
// Astronomical prayer time calculation (pure Kotlin, unit-tested against an established library).
package app.deenfirst.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.tan

enum class Prayer { FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA }

/** Published conventions. The user chooses; the app does not say which one is right. */
enum class CalculationMethod(val fajrAngle: Double, val ishaAngle: Double, val ishaMinutes: Int? = null) {
    KARACHI(18.0, 18.0),
    MWL(18.0, 17.0),
    EGYPT(19.5, 17.5),
    ISNA(15.0, 15.0),
    MAKKAH(18.5, 0.0, ishaMinutes = 90),
}

/** Length of an object's shadow at Asr, in multiples of the object (plus its noon shadow). */
enum class AsrRule(val shadow: Int) { STANDARD(1), HANAFI(2) }

data class PrayerSettings(
    val latitude: Double,
    val longitude: Double,
    val method: CalculationMethod,
    val asr: AsrRule,
)

object PrayerTimes {
    private const val HORIZON = 0.833 // sun's radius and refraction

    /** Times of one day, or null where the sun does not rise or set that day (near the poles). */
    fun on(date: LocalDate, s: PrayerSettings): Map<Prayer, Instant>? {
        val sunrise = refine(6.0) { crossing(date, s, HORIZON, it, morning = true) } ?: return null
        val sunset = refine(18.0) { crossing(date, s, HORIZON, it, morning = false) } ?: return null
        val noon = refine(12.0) { noon(date, s, it) } ?: return null
        val asr = refine(15.0) { t ->
            val decl = sun(date, s, t).first
            crossing(date, s, -deg(atan(1 / (s.asr.shadow + tan(rad(abs(s.latitude - decl)))))), t, morning = false)
        } ?: return null

        // Where twilight lasts very long, use the angle-based share of the night instead.
        val night = 24 - (sunset - sunrise)
        val earliestFajr = sunrise - night * s.method.fajrAngle / 60
        val fajr = refine(5.0) { crossing(date, s, s.method.fajrAngle, it, morning = true) }
            ?.coerceAtLeast(earliestFajr) ?: earliestFajr
        val isha = s.method.ishaMinutes?.let { sunset + it / 60.0 } ?: run {
            val latest = sunset + night * s.method.ishaAngle / 60
            refine(18.0) { crossing(date, s, s.method.ishaAngle, it, morning = false) }?.coerceAtMost(latest) ?: latest
        }

        val midnight = date.atStartOfDay().toInstant(ZoneOffset.UTC)
        return listOf(
            Prayer.FAJR to fajr, Prayer.SUNRISE to sunrise, Prayer.DHUHR to noon,
            Prayer.ASR to asr, Prayer.MAGHRIB to sunset, Prayer.ISHA to isha,
        ).associate { (p, solar) -> p to midnight.plusSeconds(((solar - s.longitude / 15) * 60).roundToLong() * 60) }
    }

    /** The sun moves during the day, so each estimate is repeated with the time just found. */
    private fun refine(start: Double, step: (Double) -> Double?): Double? {
        var t = start
        repeat(3) { t = step(t) ?: return null }
        return t
    }

    /** Solar noon in local mean solar hours. */
    private fun noon(date: LocalDate, s: PrayerSettings, hours: Double): Double = 12 - sun(date, s, hours).second

    /** When the sun is [angle] degrees below the horizon (negative: above it). */
    private fun crossing(date: LocalDate, s: PrayerSettings, angle: Double, hours: Double, morning: Boolean): Double? {
        val decl = rad(sun(date, s, hours).first)
        val lat = rad(s.latitude)
        val x = (-sin(rad(angle)) - sin(decl) * sin(lat)) / (cos(decl) * cos(lat))
        if (x.isNaN() || x < -1 || x > 1) return null
        val offset = deg(acos(x)) / 15
        return noon(date, s, hours) + if (morning) -offset else offset
    }

    /** Declination in degrees and equation of time in hours (US Naval Observatory approximation). */
    private fun sun(date: LocalDate, s: PrayerSettings, hours: Double): Pair<Double, Double> {
        val d = date.toEpochDay() - 10957 - 0.5 + (hours - s.longitude / 15) / 24 // days since J2000.0
        val g = rad(357.529 + 0.98560028 * d)
        val q = 280.459 + 0.98564736 * d
        val l = rad(q + 1.915 * sin(g) + 0.020 * sin(2 * g))
        val e = rad(23.439 - 0.00000036 * d)
        val rightAscension = deg(atan2(cos(e) * sin(l), cos(l))) / 15
        val eq = q / 15 - rightAscension
        return deg(asin(sin(e) * sin(l))) to eq - 24 * floor((eq + 12) / 24)
    }

    private fun rad(d: Double) = Math.toRadians(d)
    private fun deg(r: Double) = Math.toDegrees(r)
}
